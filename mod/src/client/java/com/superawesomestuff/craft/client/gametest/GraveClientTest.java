package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.grave.GraveBlockEntity;
import com.superawesomestuff.craft.grave.GraveCause;
import com.superawesomestuff.craft.grave.Graves;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/**
 * Graves in a real game (docs/season-1/graves/README.md), on a dedicated server, as the playtest runs. A real player falls
 * to their death, collects that grave with a real sneak-right-click and mines another with the real attack key. The pictures
 * show every kind of body. Those graves are made without dying: which cause gives which pose, and where a grave goes, are
 * server rules that {@code GraveTests} covers. Run with {@code ./gradlew runClientGametest}.
 */
public class GraveClientTest implements FabricClientGameTest {
	/** The test area: a stone floor at y 99, so the player stands at y 100. */
	private static final int Y = 100;
	private static final int HEAD = 39, CHEST = 38, LEGS = 37, FEET = 36, OFFHAND = 40;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
			TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			play(context, server, "server");
		}
	}

	private static void play(ClientGameTestContext context, TestServerContext server, String where) {
		server.runCommand("time set noon");
		server.runCommand("gamerule advance_time false");
		server.runCommand("gamerule advance_weather false");
		server.runCommand("weather clear");
		server.runCommand("gamerule immediate_respawn true");
		server.runCommand("gamerule respawn_radius 0");
		server.runCommand("gamemode survival @a");
		server.runCommand("setworldspawn 0 " + Y + " -6");
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			for (int x = -4; x <= 34; x++) {
				for (int z = -10; z <= 8; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.STONE.defaultBlockState());
					for (int y = Y; y < Y + 30; y++) {
						level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
					}
				}
			}
			// A ledge: the floor stops at z 4 for x 20 to 23, with a deep drop beyond.
			for (int x = 20; x <= 23; x++) {
				for (int z = 5; z <= 8; z++) {
					for (int y = Y - 6; y < Y; y++) {
						level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
					}
				}
			}
			// A bottom slab to lie on.
			level.setBlockAndUpdate(new BlockPos(16, Y, 0), Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
			// Two pools, two deep, sunk into the floor, with walls so they don't spill.
			for (int x = 25; x <= 33; x++) {
				for (int z = -2; z <= 2; z++) {
					for (int y = Y - 3; y < Y - 1; y++) {
						level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState());
					}
				}
			}
			// A lava pool.
			for (int x = 26; x <= 28; x++) {
				for (int z = -1; z <= 1; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 3, z), Blocks.STONE.defaultBlockState());
					level.setBlockAndUpdate(new BlockPos(x, Y - 2, z), Blocks.LAVA.defaultBlockState());
					level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.LAVA.defaultBlockState());
				}
			}
			// Stairs (going up to the north), and a 1x1 hole two blocks deep inside a stone block.
			level.setBlockAndUpdate(new BlockPos(27, Y, -9), Blocks.STONE_STAIRS.defaultBlockState());
			level.setBlockAndUpdate(new BlockPos(31, Y, -9), Blocks.STONE_STAIRS.defaultBlockState());
			for (int x = 28; x <= 30; x++) {
				for (int z = 5; z <= 7; z++) {
					for (int y = Y; y <= Y + 1; y++) {
						level.setBlockAndUpdate(new BlockPos(x, y, z), (x == 29 && z == 6) ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState());
					}
				}
			}
			// A water pool, two deep.
			for (int x = 30; x <= 32; x++) {
				for (int z = -1; z <= 1; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 3, z), Blocks.STONE.defaultBlockState());
					level.setBlockAndUpdate(new BlockPos(x, Y - 2, z), Blocks.WATER.defaultBlockState());
					level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.WATER.defaultBlockState());
				}
			}
		});
		context.waitTicks(10);

		// A real death: a fall from 30 blocks.
		realDeath(context, server, p -> {
			kit(p, true);
			p.connection.teleport(24.5, Y + 30, -6.5, 0, 0);
		});
		BlockPos fall = new BlockPos(24, Y, -7);
		check(grave(server, fall) != null && grave(server, fall).cause() == GraveCause.FALL && grave(server, fall).stackCount() == 10, where,
			"the fall should leave a grave with all 10 stacks where the player landed");
		context.takeScreenshot(where + "-graves-chat");

		onServer(server, p -> {
			Vec3 before = p.position();
			layGraves(p);
			p.snapTo(before.x, before.y, before.z, 0, 0);
			p.setArrowCount(0);
			p.getInventory().clearContent();
			return null;
		});
		context.waitTicks(5);

		check(clientCause(context, new BlockPos(4, Y, 0)) == GraveCause.ARROW && clientCause(context, new BlockPos(12, Y, 0)) == GraveCause.FREEZE,
			where, "the player's game should know what killed each body, to pose it");
		screenshots(context, server, where);
		collect(context, server, where);
		mine(context, server, where);
	}

	// Graves

	/** Every kind of body, in rows. */
	private static void layGraves(ServerPlayer p) {
		var sources = p.damageSources();
		lay(p, 0.5, Y, 0.5, 0, true, sources.genericKill());
		p.setArrowCount(6);
		lay(p, 4.5, Y, 0.5, 90, false, sources.source(DamageTypes.ARROW));
		p.setArrowCount(0);
		lay(p, 8.5, Y, 0.5, 180, true, sources.onFire());
		lay(p, 12.5, Y, 0.5, 45, false, sources.freeze());
		// On a bottom slab.
		lay(p, 16.5, Y, 0.5, 270, true, sources.wither());
		lay(p, 0.5, Y, 5.5, 0, false, sources.cactus());
		lay(p, 4.5, Y, 5.5, 0, false, sources.mobAttack(EntityTypes.SLIME.create(p.level(), EntitySpawnReason.COMMAND)));
		lay(p, 8.5, Y, 5.5, 0, false, sources.sting(null));
		lay(p, 12.5, Y, 5.5, 0, true, sources.stalagmite());
		// Facing north at the ledge's edge: the legs reach south over the drop.
		lay(p, 21.5, Y, 4.5, 180, false, sources.genericKill());
		// Face down on the bottom of the pool, and flat on top of the lava.
		lay(p, 31.5, Y - 1, 0.5, 0, false, sources.drown());
		lay(p, 27.5, Y - 2, 0.5, 0, false, sources.lava());
		// On the stairs' high step, facing down them, and at the bottom of the hole.
		lay(p, 27.5, Y + 1, -8.7, 0, true, sources.genericKill());
		lay(p, 29.5, Y, 6.5, 90, false, sources.genericKill());
		// Different things in the hands: each lands on the ground beside the body.
		Item[][] held = {
			{Items.IRON_PICKAXE, Items.TORCH}, {Items.DIAMOND_AXE, Items.TOTEM_OF_UNDYING}, {Items.BOW, Items.ARROW},
			{Items.CROSSBOW, Items.FIREWORK_ROCKET}, {Items.TRIDENT, Items.MAP}, {Items.MACE, Items.COBBLESTONE},
			{Items.FISHING_ROD, Items.BREAD}, {Items.IRON_SPEAR, Items.POTION}, {Items.SHIELD, Items.LANTERN},
			{Items.NETHERITE_HOE, Items.WATER_BUCKET}};
		for (int i = 0; i < held.length; i++) {
			p.getInventory().clearContent();
			p.getInventory().setItem(0, new ItemStack(held[i][0]));
			p.getInventory().setItem(OFFHAND, new ItemStack(held[i][1]));
			p.getInventory().setItem(CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
			p.snapTo(i % 5 * 4 + 0.5, Y, (i < 5 ? -3 : -9) + 0.5, i * 77 % 360, 0);
			Graves.onDeath(p, sources.genericKill());
		}
	}

	/** The grave the player would leave if this killed them here, without the death. */
	private static void lay(ServerPlayer player, double x, double y, double z, float yaw, boolean diamond, DamageSource source) {
		kit(player, diamond);
		player.snapTo(x, y, z, yaw, 0);
		Graves.onDeath(player, source);
	}

	/** Does {@code action} and waits for the player to die and respawn. */
	private static void realDeath(ClientGameTestContext context, TestServerContext server, java.util.function.Consumer<ServerPlayer> action) {
		int deathsBefore = onServer(server, p -> p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.DEATHS)));
		onServer(server, p -> {
			action.accept(p);
			return null;
		});
		server.waitFor(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
			return p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.DEATHS)) > deathsBefore && p.isAlive();
		}, 1200);
		context.waitFor(client -> client.player != null && client.player.isAlive() && client.gui.screen() == null, 200);
		context.waitTicks(5);
	}

	/** Armour, a sword and shield, tools and blocks in known slots. */
	private static void kit(ServerPlayer player, boolean diamond) {
		Inventory inventory = player.getInventory();
		inventory.clearContent();
		inventory.setItem(HEAD, new ItemStack(diamond ? Items.DIAMOND_HELMET : Items.IRON_HELMET));
		inventory.setItem(CHEST, new ItemStack(diamond ? Items.DIAMOND_CHESTPLATE : Items.IRON_CHESTPLATE));
		inventory.setItem(LEGS, new ItemStack(diamond ? Items.DIAMOND_LEGGINGS : Items.LEATHER_LEGGINGS));
		inventory.setItem(FEET, new ItemStack(Items.IRON_BOOTS));
		ItemStack sword = new ItemStack(diamond ? Items.DIAMOND_SWORD : Items.IRON_SWORD);
		sword.enchant(player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS), 2);
		inventory.setItem(0, sword);
		inventory.setSelectedSlot(0);
		inventory.setItem(OFFHAND, new ItemStack(Items.SHIELD));
		inventory.setItem(1, new ItemStack(Items.IRON_PICKAXE));
		inventory.setItem(5, new ItemStack(Items.COBBLESTONE, 48));
		inventory.setItem(12, new ItemStack(Items.TORCH, 20));
		inventory.setItem(30, new ItemStack(Items.BREAD, 9));
	}

	private static GraveBlockEntity grave(TestServerContext server, BlockPos pos) {
		return server.computeOnServer(s -> s.overworld().getBlockEntity(pos) instanceof GraveBlockEntity g ? g : null);
	}

	private static GraveCause clientCause(ClientGameTestContext context, BlockPos pos) {
		return context.computeOnClient(client -> client.level.getBlockEntity(pos) instanceof GraveBlockEntity grave ? grave.cause() : null);
	}

	// Looking

	private static void screenshots(ClientGameTestContext context, TestServerContext server, String where) {
		context.runOnClient(client -> {
			client.gui.toastManager().clear();
			if (!client.gui.hud.isHidden()) {
				client.gui.hud.toggle();
			}
		});
		view(context, server, new Vec3(8, Y + 9, -7), new Vec3(8, Y, 2.5));
		context.takeScreenshot(where + "-graves-row");
		view(context, server, new Vec3(0.5, Y + 3.2, -2.6), new Vec3(0.5, Y, 0.5));
		Pixels.shoot(context, where + "-graves-armour").shows("a body in diamond armour", 3000, Pixels.DIAMOND);
		view(context, server, new Vec3(4.5, Y + 3.2, -2.6), new Vec3(4.5, Y, 0.5));
		context.takeScreenshot(where + "-graves-arrows");
		view(context, server, new Vec3(10, Y + 3.2, -2.6), new Vec3(10, Y, 0.5));
		context.takeScreenshot(where + "-graves-fire-and-frost");
		view(context, server, new Vec3(6, Y + 3.2, 2.4), new Vec3(6, Y, 5.5));
		context.takeScreenshot(where + "-graves-cactus-slime-sting");
		view(context, server, new Vec3(4, Y + 3.5, -6), new Vec3(4, Y, -3));
		context.takeScreenshot(where + "-graves-items");
		view(context, server, new Vec3(12, Y + 3.5, -12.5), new Vec3(12, Y, -9));
		context.takeScreenshot(where + "-graves-items-2");
		view(context, server, new Vec3(25.0, Y + 2.8, -11.5), new Vec3(27.5, Y + 0.8, -8.5));
		context.takeScreenshot(where + "-graves-stairs");
		view(context, server, new Vec3(29.5, Y + 3.2, 6.45), new Vec3(29.5, Y, 6.5));
		context.takeScreenshot(where + "-graves-hole");
		view(context, server, new Vec3(15.5, Y + 2.6, -2.5), new Vec3(16.5, Y, 0.5));
		context.takeScreenshot(where + "-graves-slab");
		view(context, server, new Vec3(25.5, Y + 1.5, 6.5), new Vec3(21.5, Y - 0.6, 4.8));
		context.takeScreenshot(where + "-graves-ledge");
		view(context, server, new Vec3(29.5, Y + 3, -3.5), new Vec3(29.5, Y - 1, 0.5));
		context.takeScreenshot(where + "-graves-lava-and-water");
		// From 70 blocks off. Vanilla stops drawing block entities at 64.
		view(context, server, new Vec3(8, Y + 25, -65), new Vec3(8, Y, 2.5));
		Pixels.shoot(context, where + "-graves-far").shows("the bodies from 70 blocks away", 15, 440, 260, 840, 460, Pixels.DIAMOND);
		context.runOnClient(client -> {
			if (client.gui.hud.isHidden()) {
				client.gui.hud.toggle();
			}
		});
	}

	/** Puts the player at {@code eye}, looking at {@code target}, flying so they don't fall. */
	private static void view(ClientGameTestContext context, TestServerContext server, Vec3 eye, Vec3 target) {
		Vec3 d = target.subtract(eye);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
		onServer(server, p -> {
			p.getAbilities().mayfly = true;
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			p.connection.teleport(eye.x, eye.y - p.getEyeHeight(), eye.z, yaw, pitch);
			return null;
		});
		context.waitTicks(4);
	}

	// Collecting and mining, with real input

	/** Stands next to the fall grave, looks at it, and sneak-right-clicks it with the real keys. */
	private static void collect(ClientGameTestContext context, TestServerContext server, String where) {
		BlockPos pos = new BlockPos(24, Y, -7);
		stand(context, server, new Vec3(24.5, Y, -9.0));
		onServer(server, p -> {
			p.getInventory().clearContent();
			// Something already in slot 5 (where the cobblestone was): the cobblestone goes elsewhere.
			p.getInventory().setItem(5, new ItemStack(Items.DIRT, 3));
			return null;
		});
		context.waitTicks(3);
		lookAtGrave(context, pos);

		// A plain right-click only says how; the grave stays.
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
		check(grave(server, pos) != null, where, "a plain right-click shouldn't open the grave");

		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(3);
		lookAtGrave(context, pos);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(5);
		context.getInput().releaseKey(options -> options.keyShift);
		server.waitFor(s -> s.overworld().getBlockState(pos).isAir(), 60);
		check(onServer(server, p -> p.getInventory().getItem(0).is(Items.DIAMOND_SWORD)), where, "the sword should be back in slot 0");
		check(onServer(server, p -> p.getInventory().getItem(1).is(Items.IRON_PICKAXE)), where, "the pickaxe should be back in slot 1");
		check(onServer(server, p -> p.getInventory().getItem(12).is(Items.TORCH)), where, "the torches should be back in slot 12");
		check(onServer(server, p -> p.getInventory().getItem(HEAD).is(Items.DIAMOND_HELMET)), where, "the helmet should be back on");
		check(onServer(server, p -> p.getInventory().getItem(OFFHAND).is(Items.SHIELD)), where, "the shield should be back in the offhand");
		check(onServer(server, p -> p.getInventory().getItem(5).is(Items.DIRT)), where, "slot 5's dirt stays");
		check(onServer(server, p -> p.getInventory().countItem(Items.COBBLESTONE)) == 48, where, "the cobblestone found another slot");
		int xpBar = Pixels.shoot(context, where + "-graves-collected").count(400, 634, 880, 646, (r, g, b) -> r + g + b < 200);
		check(xpBar == 0, where, "there's no XP, so no XP bar above the hotbar: " + xpBar + " dark pixels there");
	}

	/** Mines the plain grave at the start of the row with the real attack key; everything spills out. */
	private static void mine(ClientGameTestContext context, TestServerContext server, String where) {
		BlockPos pos = new BlockPos(0, Y, 0);
		stand(context, server, new Vec3(0.5, Y, -2.0));
		onServer(server, p -> {
			p.getInventory().clearContent();
			return null;
		});
		lookAtGrave(context, pos);
		context.getInput().holdKeyFor(options -> options.keyAttack, 60);
		server.waitFor(s -> s.overworld().getBlockState(pos).isAir(), 100);
		// Everything spills out (the player, standing close, may already have picked some of it up).
		check(server.computeOnServer(s -> !s.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
			new net.minecraft.world.phys.AABB(pos).inflate(3), item -> item.getItem().is(Items.DIAMOND_CHESTPLATE)).isEmpty()
			|| s.getPlayerList().getPlayers().getFirst().getInventory().countItem(Items.DIAMOND_CHESTPLATE) == 1), where,
			"mining the grave spills the chestplate");
		check(onServer(server, p -> p.getInventory().countItem(Items.COBBLESTONE)) == 48 || server.computeOnServer(s -> !s.overworld()
			.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(3),
				item -> item.getItem().is(Items.COBBLESTONE)).isEmpty()), where, "mining the grave spills the cobblestone");
	}

	/** Turns the player to look at the torso of the grave at {@code pos}, which lies low in its block. */
	private static void lookAtGrave(ClientGameTestContext context, BlockPos pos) {
		Vec3 target = new Vec3(pos.getX() + 0.5, pos.getY() + 0.15, pos.getZ() + 0.5);
		context.runOnClient(client -> {
			Vec3 d = target.subtract(client.player.getEyePosition());
			client.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
			client.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))));
		});
		context.waitTicks(3);
		check(context.computeOnClient(client -> client.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
			&& hit.getBlockPos().equals(pos)), "client", "the player should be looking at the grave at " + pos);
	}

	private static void stand(ClientGameTestContext context, TestServerContext server, Vec3 at) {
		onServer(server, p -> {
			p.getAbilities().flying = false;
			p.getAbilities().mayfly = false;
			p.onUpdateAbilities();
			p.connection.teleport(at.x, at.y, at.z, 0, 30);
			return null;
		});
		context.waitTicks(10);
	}

	// Helpers

	private static <T> T onServer(TestServerContext server, Function<ServerPlayer, T> action) {
		return server.computeOnServer(s -> action.apply(s.getPlayerList().getPlayers().getFirst()));
	}

	private static void check(boolean ok, String where, String what) {
		if (!ok) {
			throw new AssertionError(where + ": " + what);
		}
	}
}
