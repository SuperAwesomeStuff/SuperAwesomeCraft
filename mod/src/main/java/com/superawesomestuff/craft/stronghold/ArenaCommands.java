package com.superawesomestuff.craft.stronghold;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.superawesomestuff.craft.stronghold.Arenas.Arena;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;

/** {@code /arena}, for operators to try the fight (docs/season-1/nether-stronghold.md#commands). */
public final class ArenaCommands {
	private static final SimpleCommandExceptionType NO_FIGHT = new SimpleCommandExceptionType(
		Component.literal("There's no fight here. Use /arena go, or /arena spawn to start one where you stand"));
	private static final SimpleCommandExceptionType NOBODY = new SimpleCommandExceptionType(
		Component.literal("He ignores players in creative and spectator, and doesn't fight in peaceful"));
	private static final SimpleCommandExceptionType NO_NETHER = new SimpleCommandExceptionType(Component.literal("This server has no Nether"));

	/** More would only fill the island with piglins. */
	private static final int MOST_PLAYERS = 20;

	private enum Kit {
		IRON(List.of(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.IRON_SWORD, Items.IRON_AXE)),
		DIAMOND(List.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.DIAMOND_SWORD, Items.DIAMOND_AXE));

		private final List<Item> items;

		Kit(List<Item> items) {
			this.items = items;
		}
	}

	private ArenaCommands() {
	}

	public static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> {
			var kits = Commands.literal("kit");
			for (Kit kit : Kit.values()) {
				String name = kit.name().toLowerCase(Locale.ROOT);
				kits.then(Commands.literal(name).executes(context -> {
					equip(context.getSource().getPlayerOrException(), kit);
					return tell(context.getSource(), "You're in survival with " + name + " gear, in place of everything you had");
				}));
			}
			var waves = Commands.literal("wave");
			for (int i = 1; i <= HordeFight.WAVES; i++) {
				int wave = i;
				waves.then(Commands.literal(String.valueOf(wave)).executes(context -> skip(context.getSource(), (fight, level) -> fight.skipTo(level, wave), "Wave " + wave)));
			}
			var players = Commands.literal("players")
				.then(Commands.literal("off").executes(context -> actAs(context.getSource(), 0)))
				.then(Commands.argument("number", IntegerArgument.integer(1, MOST_PLAYERS)).executes(context -> actAs(context.getSource(), IntegerArgument.getInteger(context, "number"))));
			dispatcher.register(Commands.literal("arena").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(kits)
				.then(Commands.literal("go").executes(context -> go(context.getSource())))
				.then(Commands.literal("next").executes(context -> next(context.getSource())))
				.then(Commands.literal("spawn").executes(context -> spawn(context.getSource())))
				.then(waves)
				.then(players)
				.then(Commands.literal("finish").executes(context -> skip(context.getSource(), HordeFight::skipToLastHit, "He's alone and stunned, with one hit left")))
				.then(Commands.literal("reset").executes(context -> reset(context.getSource()))));
		});
	}

	private static int tell(CommandSourceStack source, String what) {
		source.sendSuccess(() -> Component.literal(what), true);
		return 1;
	}

	private static int go(CommandSourceStack source) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		ServerLevel nether = source.getServer().getLevel(Level.NETHER);
		if (nether == null) {
			throw NO_NETHER.create();
		}
		player.teleport(ArenaPortal.arrive(nether));
		return tell(source, Arenas.get(nether).at(player.position()).isPresent() ? "This is the arena" : "The Nether was already explored here, so it has no arena");
	}

	/** On to the next arena in a world with several, and you come back there when you die. */
	private static int next(CommandSourceStack source) throws CommandSyntaxException {
		ServerPlayer player = source.getPlayerOrException();
		ServerLevel level = source.getLevel();
		List<Arena> all = Arenas.get(level).all();
		Arena here = Arenas.get(level).at(player.position()).orElseThrow(NO_FIGHT::create);
		Vec3 at = all.get((all.indexOf(here) + 1) % all.size()).arrival();
		player.teleportTo(level, at.x, at.y, at.z, Set.of(), 0, 0, true);
		player.setRespawnPosition(new ServerPlayer.RespawnConfig(LevelData.RespawnData.of(level.dimension(), BlockPos.containing(at), 0, 0), true), false);
		return 1;
	}

	/** In an arena this is the same as {@code wave 1}. */
	private static int spawn(CommandSourceStack source) throws CommandSyntaxException {
		Arenas arenas = Arenas.get(source.getLevel());
		boolean started = arenas.fightAt(source.getPosition()).isEmpty();
		if (started) {
			arenas.startLoose(BlockPos.containing(source.getPosition()));
		}
		try {
			return skip(source, (fight, level) -> fight.skipTo(level, 1), "Here he is. /arena reset sends him away");
		} catch (CommandSyntaxException e) {
			if (started) {
				arenas.fightAt(source.getPosition()).ifPresent(arenas::startOver);
			}
			throw e;
		}
	}

	private static int skip(CommandSourceStack source, BiPredicate<HordeFight, ServerLevel> skip, String said) throws CommandSyntaxException {
		ServerLevel level = source.getLevel();
		HordeFight fight = Arenas.get(level).fightAt(source.getPosition()).orElseThrow(NO_FIGHT::create);
		if (level.getDifficulty() == Difficulty.PEACEFUL || !skip.test(fight, level)) {
			throw NOBODY.create();
		}
		darken(level, source.getPosition());
		return tell(source, said);
	}

	/** @param players 0 to count them again */
	private static int actAs(CommandSourceStack source, int players) throws CommandSyntaxException {
		Arenas arenas = Arenas.get(source.getLevel());
		arenas.fightAt(source.getPosition()).orElseThrow(NO_FIGHT::create).actAs(players);
		arenas.setDirty();
		return tell(source, players == 0 ? "The fight counts its players again. His health doesn't drop until the next try, /arena wave or reset"
			: "The fight acts as if there were " + players + (players == 1 ? " player" : " players") + ". Hexes and beams for anyone missing go to random spots");
	}

	private static int reset(CommandSourceStack source) throws CommandSyntaxException {
		ServerLevel level = source.getLevel();
		Arenas arenas = Arenas.get(level);
		if (arenas.startOver(arenas.fightAt(source.getPosition()).orElseThrow(NO_FIGHT::create))) {
			return tell(source, "He's gone");
		}
		darken(level, source.getPosition());
		return tell(source, "The fight is new again, and starts when someone goes down into the yard");
	}

	/** The way home opens again once he's beaten again. */
	private static void darken(ServerLevel level, Vec3 at) {
		Optional<Arena> arena = Arenas.get(level).at(at);
		arena.ifPresent(in -> {
			ArenaPortal.restore(level, in.middle(), in.seed(), false);
			Arenas.get(level).setDirty();
		});
	}

	private static void equip(ServerPlayer player, Kit kit) {
		player.getInventory().clearContent();
		List<EquipmentSlot> worn = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
		for (int i = 0; i < worn.size(); i++) {
			player.setItemSlot(worn.get(i), new ItemStack(kit.items.get(i)));
		}
		player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
		player.getInventory().setItem(0, new ItemStack(kit.items.get(4)));
		player.getInventory().setItem(1, new ItemStack(kit.items.get(5)));
		player.getInventory().setItem(2, new ItemStack(Items.BOW));
		player.getInventory().setItem(3, new ItemStack(Items.COOKED_BEEF, 32));
		player.getInventory().setItem(4, new ItemStack(Items.GOLDEN_APPLE, 4));
		player.getInventory().setItem(5, new ItemStack(Items.COBBLESTONE, 64));
		player.getInventory().setItem(9, new ItemStack(Items.ARROW, 64));
		player.setGameMode(GameType.SURVIVAL);
		player.removeAllEffects();
		player.setHealth(player.getMaxHealth());
		player.getFoodData().eat(20, 1);
	}
}
