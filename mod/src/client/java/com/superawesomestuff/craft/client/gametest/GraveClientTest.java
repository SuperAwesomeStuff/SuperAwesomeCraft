package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.grave.GraveBlockEntity;
import com.superawesomestuff.craft.grave.GraveCause;
import com.superawesomestuff.craft.grave.GraveIndex;
import com.superawesomestuff.craft.grave.Graves;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/**
 * Graves in a real game (docs/season-1/graves/README.md): a real player dies in many ways (a real fall, a real lava
 * lake, the End's real void, and arrows, fire, frost, wither, cactus, slime and drowning), screenshots show every body,
 * and then the player collects one grave with a real sneak-right-click and mines another with the real attack key. It
 * runs in singleplayer and again on a dedicated server, as the playtest does. Screenshots go to
 * build/clientgametest/screenshots. Run with {@code ./gradlew runClientGametest}.
 */
public class GraveClientTest implements FabricClientGameTest {
	/** The test area: a stone floor at y 99, so the player stands at y 100. */
	private static final int Y = 100;
	private static final int HEAD = 39, CHEST = 38, LEGS = 37, FEET = 36, OFFHAND = 40;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			play(context, singleplayer.getServer(), "singleplayer");
		}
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
			// Two 1x1 shafts, six high, for sand and gravel to fall down onto the player.
			for (int shaftZ : new int[] {2, 7}) {
				for (int x = -4; x <= -2; x++) {
					for (int z = shaftZ - 1; z <= shaftZ + 1; z++) {
						for (int y = Y; y <= Y + 5; y++) {
							if (x != -3 || z != shaftZ) {
								level.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState());
							}
						}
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

		// Deaths of every kind, one grave each, along a row.
		die(context, server, new BlockPos(0, Y, 0), 0, p -> kit(p, true), (p, l) -> l.damageSources().genericKill());
		die(context, server, new BlockPos(4, Y, 0), 90, p -> {
			kit(p, false);
			p.setArrowCount(6);
		}, (p, l) -> l.damageSources().source(net.minecraft.world.damagesource.DamageTypes.ARROW));
		die(context, server, new BlockPos(8, Y, 0), 180, p -> kit(p, true), (p, l) -> l.damageSources().onFire());
		die(context, server, new BlockPos(12, Y, 0), 45, p -> kit(p, false), (p, l) -> l.damageSources().freeze());
		die(context, server, new BlockPos(16, Y, 0), 270, p -> kit(p, true), (p, l) -> l.damageSources().wither());
		die(context, server, new BlockPos(0, Y, 5), 0, p -> kit(p, false), (p, l) -> l.damageSources().cactus());
		die(context, server, new BlockPos(4, Y, 5), 0, p -> kit(p, false), (p, l) -> {
			var slime = EntityTypes.SLIME.create(l, EntitySpawnReason.COMMAND);
			slime.setPos(p.getX() + 2, p.getY(), p.getZ());
			return l.damageSources().mobAttack(slime);
		});
		die(context, server, new BlockPos(8, Y, 5), 0, p -> kit(p, false), (p, l) -> l.damageSources().sting(null));
		die(context, server, new BlockPos(12, Y, 5), 0, p -> kit(p, true), (p, l) -> l.damageSources().fallingStalactite(p));
		// Facing north at the ledge's edge: the legs reach south over the drop.
		die(context, server, new BlockPos(21, Y, 4), 180, p -> kit(p, false), (p, l) -> l.damageSources().genericKill());
		// Drowned in the pool: face down on the bottom.
		die(context, server, new BlockPos(31, Y - 1, 0), 0, p -> kit(p, false), (p, l) -> l.damageSources().drown());

		// The same death ten times, each holding something different: the bodies should all lie a little differently,
		// and every kind of item should land on the ground beside them.
		Item[][] held = {
			{Items.IRON_PICKAXE, Items.TORCH}, {Items.DIAMOND_AXE, Items.TOTEM_OF_UNDYING}, {Items.BOW, Items.ARROW},
			{Items.CROSSBOW, Items.FIREWORK_ROCKET}, {Items.TRIDENT, Items.MAP}, {Items.MACE, Items.COBBLESTONE},
			{Items.FISHING_ROD, Items.BREAD}, {Items.IRON_SPEAR, Items.POTION}, {Items.SHIELD, Items.LANTERN},
			{Items.NETHERITE_HOE, Items.WATER_BUCKET}};
		for (int i = 0; i < held.length; i++) {
			Item main = held[i][0];
			Item off = held[i][1];
			die(context, server, new BlockPos((i % 5) * 4, Y, i < 5 ? -3 : -9), (i * 77) % 360, p -> {
				p.getInventory().clearContent();
				p.getInventory().setItem(0, new ItemStack(main));
				p.getInventory().setSelectedSlot(0);
				p.getInventory().setItem(OFFHAND, new ItemStack(off, off.getDefaultMaxStackSize() > 1 ? 5 : 1));
				p.getInventory().setItem(CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
			}, (p, l) -> l.damageSources().genericKill());
			BlockPos pos = new BlockPos((i % 5) * 4, Y, i < 5 ? -3 : -9);
			GraveBlockEntity grave = grave(server, pos);
			check(grave != null && grave.stackCount() == 3, where, "the grave holding " + main + " should hold 3 stacks");
			check(grave.worn(GraveBlockEntity.WORN_MAINHAND).is(main) && grave.worn(GraveBlockEntity.WORN_OFFHAND).is(off), where,
				"the grave at " + pos + " should show " + main + " and " + off);
		}

		// On the stairs' high step, facing down them; on the low step, facing up them; and at the bottom of the hole.
		dieAt(context, server, new Vec3(27.5, Y + 1, -8.7), 0, p -> kit(p, true), (p, l) -> l.damageSources().genericKill());
		dieAt(context, server, new Vec3(31.5, Y + 0.5, -8.25), 180, p -> kit(p, false), (p, l) -> l.damageSources().genericKill());
		dieAt(context, server, new Vec3(29.5, Y, 6.5), 90, p -> kit(p, false), (p, l) -> l.damageSources().genericKill());
		check(grave(server, new BlockPos(27, Y + 1, -9)) != null, where, "a grave above the stairs' high step");
		check(grave(server, new BlockPos(31, Y + 1, -9)) != null, where, "a grave above the low step (never replacing the stairs)");
		check(grave(server, new BlockPos(29, Y, 6)) != null, where, "a grave at the bottom of the hole");
		check(grave(server, new BlockPos(29, Y, 6)).droop(GraveBlockEntity.RIGHT_LEG) < -30, where, "in the hole the legs fold up the wall");

		// Buried by real falling sand and gravel: the grave goes on top of the pile.
		realDeath(context, server, p -> {
			kit(p, false);
			p.connection.teleport(-2.5, Y, 7.5, 0, 0);
			p.setDeltaMovement(Vec3.ZERO);
			for (int y = Y + 3; y <= Y + 5; y++) {
				p.level().setBlockAndUpdate(new BlockPos(-3, y, 7), Blocks.SAND.defaultBlockState());
			}
		});
		BlockPos sand = onServer(server, p -> newestGrave(p));
		check(sand.getX() == -3 && sand.getZ() == 7 && sand.getY() > Y && server.computeOnServer(s -> s.overworld().getBlockState(sand.below()).is(Blocks.SAND)), where,
			"the sand grave should sit on top of the sand, but it's at " + sand);
		check(grave(server, sand).cause() == GraveCause.NONE, where, "suffocating has the plain pose");
		realDeath(context, server, p -> {
			kit(p, true);
			p.connection.teleport(-2.5, Y, 2.5, 0, 0);
			p.setDeltaMovement(Vec3.ZERO);
			for (int y = Y + 3; y <= Y + 5; y++) {
				p.level().setBlockAndUpdate(new BlockPos(-3, y, 2), Blocks.GRAVEL.defaultBlockState());
			}
		});
		BlockPos gravel = onServer(server, p -> newestGrave(p));
		check(gravel.getX() == -3 && gravel.getZ() == 2 && server.computeOnServer(s -> s.overworld().getBlockState(gravel.below()).is(Blocks.GRAVEL)), where,
			"the gravel grave should sit on top of the gravel, but it's at " + gravel);
		// Standing on a real magma block until it kills you.
		server.runOnServer(s -> s.overworld().setBlockAndUpdate(new BlockPos(-3, Y - 1, -4), Blocks.MAGMA_BLOCK.defaultBlockState()));
		realDeath(context, server, p -> {
			kit(p, false);
			p.getInventory().setItem(FEET, ItemStack.EMPTY);
			p.connection.teleport(-2.5, Y, -3.5, 0, 0);
		});
		BlockPos magma = onServer(server, p -> newestGrave(p));
		check(magma.equals(new BlockPos(-3, Y, -4)), where, "the magma grave should lie on the magma block, but it's at " + magma);
		check(grave(server, magma).cause() == GraveCause.FIRE, where, "burnt by magma: charred");

		// A real fall from 30 blocks.
		realDeath(context, server, p -> {
			kit(p, true);
			p.connection.teleport(24.5, Y + 30, -6.5, 0, 0);
		});
		context.takeScreenshot(where + "-graves-chat");
		BlockPos fall = onServer(server, p -> newestGrave(p));
		check(fall.equals(new BlockPos(24, Y, -7)), where, "the fall grave should be where the player landed, but it's at " + fall);
		check(grave(server, fall).cause() == GraveCause.FALL, where, "a fall death should pose as a fall");

		// A real lava lake.
		realDeath(context, server, p -> {
			kit(p, false);
			p.connection.teleport(27.5, Y - 2, 0.5, 0, 0);
		});
		BlockPos lava = onServer(server, p -> newestGrave(p));
		check(lava.equals(new BlockPos(27, Y, 0)), where, "the lava grave should float on top of the lava, but it's at " + lava);
		check(grave(server, lava).floating(), where, "a grave on lava lies flat (floating)");

		// The End's real void.
		realDeath(context, server, p -> {
			kit(p, false);
			ServerLevel end = p.level().getServer().getLevel(Level.END);
			p.teleportTo(end, 0.5, -70, 200.5, java.util.Set.of(), 0, 0, false);
		});
		GraveIndex.Entry endGrave = onServer(server, p -> GraveIndex.get(p.level().getServer()).of(p.getUUID()).stream()
			.filter(e -> e.pos().dimension() == Level.END).findFirst().orElse(null));
		check(endGrave != null, where, "falling into the End's void should leave a grave in the End");
		check(endGrave.pos().pos().getY() == 0, where, "the End void grave should float at the bottom of the world (y 0), but it's at " + endGrave.pos().pos());
		check(server.computeOnServer(s -> {
			ServerLevel end = s.getLevel(Level.END);
			end.getChunk(endGrave.pos().pos());
			return end.getBlockEntity(endGrave.pos().pos()) instanceof GraveBlockEntity g && g.floating() && g.stackCount() > 0;
		}), where, "the End void grave holds the items and floats");
		context.waitTicks(20);

		checkStill(server, where);
		screenshots(context, server, where);
		collect(context, server, where);
		mine(context, server, where);
	}

	// Dying

	interface Killer {
		DamageSource source(ServerPlayer player, ServerLevel level);
	}

	/** Teleports the player, gives them their kit, and kills them with {@code killer}'s damage. */
	private static void die(ClientGameTestContext context, TestServerContext server, BlockPos at, float yaw,
		java.util.function.Consumer<ServerPlayer> kit, Killer killer) {
		onServer(server, p -> {
			p.connection.teleport(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, 0);
			return null;
		});
		context.waitTicks(3);
		realDeath(context, server, p -> {
			kit.accept(p);
			p.hurtServer(p.level(), killer.source(p, p.level()), Float.MAX_VALUE);
		});
	}

	private static void dieAt(ClientGameTestContext context, TestServerContext server, Vec3 at, float yaw,
		java.util.function.Consumer<ServerPlayer> kit, Killer killer) {
		onServer(server, p -> {
			p.connection.teleport(at.x, at.y, at.z, yaw, 0);
			return null;
		});
		context.waitTicks(3);
		realDeath(context, server, p -> {
			kit.accept(p);
			p.hurtServer(p.level(), killer.source(p, p.level()), Float.MAX_VALUE);
		});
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

	private static BlockPos newestGrave(ServerPlayer player) {
		List<GraveIndex.Entry> mine = GraveIndex.get(player.level().getServer()).of(player.getUUID());
		return mine.getLast().pos().pos();
	}

	private static GraveBlockEntity grave(TestServerContext server, BlockPos pos) {
		return server.computeOnServer(s -> s.overworld().getBlockEntity(pos) instanceof GraveBlockEntity g ? g : null);
	}

	/** Every death in the row left a grave with the whole kit in it. */
	private static void checkStill(TestServerContext server, String where) {
		Object[][] row = {
			{new BlockPos(0, Y, 0), GraveCause.NONE}, {new BlockPos(4, Y, 0), GraveCause.ARROW}, {new BlockPos(8, Y, 0), GraveCause.FIRE},
			{new BlockPos(12, Y, 0), GraveCause.FREEZE}, {new BlockPos(16, Y + 1, 0), GraveCause.WITHER}, {new BlockPos(0, Y, 5), GraveCause.CACTUS},
			{new BlockPos(4, Y, 5), GraveCause.SLIME}, {new BlockPos(8, Y, 5), GraveCause.STING}, {new BlockPos(12, Y, 5), GraveCause.DRIPSTONE},
			{new BlockPos(21, Y, 4), GraveCause.NONE}, {new BlockPos(31, Y - 2, 0), GraveCause.DROWN}};
		for (Object[] entry : row) {
			BlockPos pos = (BlockPos) entry[0];
			GraveBlockEntity grave = grave(server, pos);
			check(grave != null, where, "no grave at " + pos);
			check(grave.cause() == entry[1], where, "the grave at " + pos + " should pose as " + entry[1] + ", not " + grave.cause());
			check(grave.stackCount() == 10, where, "the grave at " + pos + " should hold all 10 stacks, but holds " + grave.stackCount());
		}
		GraveBlockEntity slab = grave(server, new BlockPos(16, Y + 1, 0));
		check(slab.lowered() == 0.5F, where, "the body on the slab should sit half a block down");
		GraveBlockEntity ledge = grave(server, new BlockPos(21, Y, 4));
		check(ledge.droop(GraveBlockEntity.LEFT_LEG) > 30, where, "the legs should hang over the ledge, droop " + ledge.droop(GraveBlockEntity.LEFT_LEG));
		check(server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(31, Y - 2, 0)).getValue(com.superawesomestuff.craft.grave.GraveBlock.WATERLOGGED)),
			where, "the drowned grave is waterlogged");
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
		view(context, server, new Vec3(2, Y + 3.2, -2.6), new Vec3(2, Y, 0.5));
		context.takeScreenshot(where + "-graves-armour-and-arrows");
		view(context, server, new Vec3(10, Y + 3.2, -2.6), new Vec3(10, Y, 0.5));
		context.takeScreenshot(where + "-graves-fire-and-frost");
		view(context, server, new Vec3(6, Y + 3.2, 2.4), new Vec3(6, Y, 5.5));
		context.takeScreenshot(where + "-graves-cactus-slime-sting");
		view(context, server, new Vec3(8, Y + 6.5, -15.5), new Vec3(8, Y, -6));
		context.takeScreenshot(where + "-graves-items");
		view(context, server, new Vec3(4, Y + 3.5, -6), new Vec3(4, Y, -3));
		context.takeScreenshot(where + "-graves-items-near");
		view(context, server, new Vec3(12, Y + 3.5, -12.5), new Vec3(12, Y, -9));
		context.takeScreenshot(where + "-graves-items-near-2");
		view(context, server, new Vec3(25.0, Y + 2.8, -11.5), new Vec3(27.5, Y + 0.8, -8.5));
		context.takeScreenshot(where + "-graves-stairs-high");
		view(context, server, new Vec3(34.0, Y + 2.8, -11.5), new Vec3(31.5, Y + 0.8, -8.5));
		context.takeScreenshot(where + "-graves-stairs-low");
		view(context, server, new Vec3(29.5, Y + 3.2, 6.45), new Vec3(29.5, Y, 6.5));
		context.takeScreenshot(where + "-graves-hole");
		view(context, server, new Vec3(-2.5, Y + 8.5, 2.45), new Vec3(-2.5, Y, 2.5));
		context.takeScreenshot(where + "-graves-gravel");
		view(context, server, new Vec3(-2.5, Y + 8.5, 7.45), new Vec3(-2.5, Y, 7.5));
		context.takeScreenshot(where + "-graves-sand");
		view(context, server, new Vec3(-0.5, Y + 2.8, -6.5), new Vec3(-2.5, Y, -3.5));
		context.takeScreenshot(where + "-graves-magma");
		view(context, server, new Vec3(15.5, Y + 2.6, -2.5), new Vec3(16.5, Y, 0.5));
		context.takeScreenshot(where + "-graves-slab");
		view(context, server, new Vec3(25.5, Y + 1.5, 6.5), new Vec3(21.5, Y - 0.6, 4.8));
		context.takeScreenshot(where + "-graves-ledge");
		view(context, server, new Vec3(29.5, Y + 3, -3.5), new Vec3(27.5, Y, 0.5));
		context.takeScreenshot(where + "-graves-lava");
		view(context, server, new Vec3(31.5, Y + 3, -3.5), new Vec3(31.5, Y - 2, 0.5));
		context.takeScreenshot(where + "-graves-drowned");
		view(context, server, new Vec3(24.5, Y + 3, -10), new Vec3(24.5, Y, -6.5));
		context.takeScreenshot(where + "-graves-fall");
		// From far off: the grave can still be seen from 100 blocks.
		int distance = context.computeOnClient(client -> client.options.renderDistance().get());
		context.runOnClient(client -> client.options.renderDistance().set(Math.max(distance, 10)));
		view(context, server, new Vec3(8, Y + 30, -95), new Vec3(8, Y, 2.5));
		context.waitTicks(200);
		context.takeScreenshot(where + "-graves-far");
		context.runOnClient(client -> client.options.renderDistance().set(distance));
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
		context.waitTicks(25);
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
		context.takeScreenshot(where + "-graves-collected");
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
