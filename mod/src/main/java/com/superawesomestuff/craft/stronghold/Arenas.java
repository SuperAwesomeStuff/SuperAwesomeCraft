package com.superawesomestuff.craft.stronghold;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.google.gson.JsonObject;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

/** Every {@link Island} in a dimension, how far its fight got, and who still gets something for winning it. An ordinary world has one, at 0, 0 in the Nether. */
public final class Arenas extends SavedData {
	public record Arena(BlockPos middle, long seed, HordeFight fight) {
		private static final Codec<Arena> CODEC = RecordCodecBuilder.create(i -> i.group(
			BlockPos.CODEC.fieldOf("middle").forGetter(Arena::middle),
			Codec.LONG.fieldOf("seed").forGetter(Arena::seed),
			Codec.INT.fieldOf("wave").forGetter(a -> a.fight.wave()),
			Codec.FLOAT.fieldOf("health").forGetter(a -> a.fight.health()),
			Codec.BOOL.fieldOf("won").forGetter(a -> a.fight.isWon()),
			UUIDUtil.CODEC.listOf().optionalFieldOf("fought", List.of()).forGetter(a -> List.copyOf(a.fight.fought())),
			Codec.BOOL.optionalFieldOf("tested", false).forGetter(a -> a.fight.isTested()),
			Codec.BOOL.optionalFieldOf("beaten", false).forGetter(a -> a.fight.isBeaten()),
			HordeFight.Owed.CODEC.listOf().optionalFieldOf("owed", List.of()).forGetter(a -> a.fight.owed()),
			BlockPos.CODEC.listOf().optionalFieldOf("placed", List.of()).forGetter(a -> a.fight.placedBlocks())
		).apply(i, Arena::new));

		private Arena(BlockPos middle, long seed, int wave, float health, boolean won, List<UUID> fought, boolean tested, boolean beaten,
			List<HordeFight.Owed> owed, List<BlockPos> placed) {
			this(middle, seed, new HordeFight(middle, Island.GROUND, wave, health, won, fought, tested, beaten, owed, placed));
		}

		public Vec3 arrival() {
			return Vec3.atBottomCenterOf(this.middle.offset(Island.ARRIVAL));
		}
	}

	public static final Codec<Arenas> CODEC = Arena.CODEC.listOf().xmap(Arenas::new, arenas -> List.copyOf(arenas.all));
	// Fabric API allows a null data fix type for mod data.
	@SuppressWarnings("DataFlowIssue")
	public static final SavedDataType<Arenas> TYPE = new SavedDataType<>(SuperAwesomeCraft.id("arenas"), Arenas::new, CODEC, null);

	private final List<Arena> all = new ArrayList<>();
	/** Fights someone started out in the open, to try them. They're never saved. */
	private final List<HordeFight> loose = new ArrayList<>();

	public Arenas() {
	}

	private Arenas(List<Arena> all) {
		this.all.addAll(all);
	}

	public static Arenas get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(TYPE);
	}

	/** Lets the fight start in an arena that has been built here. {@code seed} is the one it was built with. */
	public void add(BlockPos middle, long seed) {
		this.add(new Arena(middle, seed, new HordeFight(middle, Island.GROUND)));
	}

	/** In place of whatever was at its middle. */
	public void add(Arena arena) {
		this.all.removeIf(old -> old.middle.equals(arena.middle));
		this.all.add(arena);
		this.setDirty();
	}

	/** Adds the arena that the world generated here, unless it's known already. */
	void found(BlockPos middle, long seed) {
		if (this.all.stream().noneMatch(arena -> arena.middle.equals(middle))) {
			this.add(middle, seed);
		}
	}

	/** Starts a fight round someone, wherever they are. It has no arena, so he breaks nothing and winning gives nothing. */
	HordeFight startLoose(BlockPos middle) {
		HordeFight fight = new HordeFight(middle, Ground.ANYWHERE);
		this.loose.add(fight);
		return fight;
	}

	/** The one going on round here, in an arena or not. */
	Optional<HordeFight> fightAt(Vec3 pos) {
		return this.at(pos).map(Arena::fight).or(() -> this.loose.stream().filter(fight -> fight.contains(pos)).findFirst());
	}

	/** Starts a fight over, and ends it if it's out in the open. False if it's in an arena. */
	boolean startOver(HordeFight fight) {
		fight.startOver();
		return this.loose.remove(fight);
	}

	public List<Arena> all() {
		return List.copyOf(this.all);
	}

	/** The one this is in. */
	public Optional<Arena> at(Vec3 pos) {
		return this.all.stream().filter(arena -> arena.fight.contains(pos)).findFirst();
	}

	/** Whether this is in or around an arena, where only the horde may appear. */
	public static boolean isQuiet(ServerLevel level, BlockPos pos) {
		Arenas arenas = level.getDataStorage().get(TYPE);
		return arenas != null && arenas.at(Vec3.atCenterOf(pos)).isPresent();
	}

	/** Whether a portal in here would fill the way home of an arena where he hasn't been beaten. Only winning lights that one. */
	static boolean isShut(ServerLevel level, BoundingBox inside) {
		Arenas arenas = level.getDataStorage().get(TYPE);
		return arenas != null && arenas.all.stream().anyMatch(arena -> !arena.fight.isBeaten() && ArenaPortal.OPENING.moved(arena.middle.getX(), arena.middle.getY(), arena.middle.getZ()).intersects(inside));
	}

	/** A player put a block here. If it's in an arena while he's around, he can break it. */
	public static void placed(ServerLevel level, BlockPos pos) {
		Arenas arenas = level.getDataStorage().get(TYPE);
		if (arenas != null) {
			arenas.at(Vec3.atCenterOf(pos)).ifPresent(arena -> {
				if (arena.fight.placed(pos)) {
					arenas.setDirty();
				}
			});
		}
	}

	private void tick(ServerLevel level) {
		for (Arena arena : this.all) {
			HordeFight.Phase before = arena.fight.phase();
			boolean there = arena.fight.boss() != null;
			arena.fight.tick(level);
			if (before != arena.fight.phase() || there || arena.fight.boss() != null) {
				this.setDirty();
			}
			if (level.getGameTime() % 20 == 0) {
				this.afterwards(level, arena);
			}
		}
		this.loose.forEach(fight -> fight.tick(level));
		this.loose.removeIf(HordeFight::isOver);
	}

	/** Keeps the way home lit once he's been beaten, and gives everyone who fought what they won. Whoever is dead or away gets it once they're back. */
	private void afterwards(ServerLevel level, Arena arena) {
		if (arena.fight.isBeaten() && level.players().stream().anyMatch(player -> arena.fight.contains(player.position())) && !ArenaPortal.isLit(level, arena.middle)) {
			ArenaPortal.light(level, arena.middle, arena.seed);
		}
		for (HordeFight.Owed owed : arena.fight.owed()) {
			ServerPlayer player = level.getServer().getPlayerList().getPlayer(owed.player());
			if (player != null && player.isAlive()) {
				arena.fight.paid(owed.player());
				this.setDirty();
				for (ItemStack prize : List.of(new ItemStack(StrongholdItems.HEAD_ITEM), new ItemStack(StrongholdItems.SOUL_FLINT_AND_STEEL))) {
					player.getInventory().placeItemBackInInventory(prize, Prediction.SERVER_ONLY);
				}
				player.sendSystemMessage(Component.translatable("superawesomecraft.horde.won"));
				JsonObject data = new JsonObject();
				if (owed.test()) {
					data.addProperty("test", true);
				}
				if (owed.again()) {
					data.addProperty("again", true);
				}
				PlaytestLog.event(player, "necromancer_beaten", data);
			}
		}
	}

	public static void init() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			// Most dimensions have none, and don't need a file that says so.
			Arenas arenas = level.getDataStorage().get(TYPE);
			if (arenas != null) {
				arenas.tick(level);
			}
		});
	}
}
