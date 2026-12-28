package com.superawesomestuff.craft.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Run with {@code ./gradlew runGametest}. Covers casting a fishing rod
 * (docs/season-1/getting-around/README.md). The flights are high above the tests, in empty air.
 */
@SuppressWarnings("removal")
public class FishingRodTests {
	/** How long the use key is held for a full cast and for half of one. */
	private static final int FULL = 20;
	private static final int HALF = 10;
	private static final float EAST = -90;

	@GameTest(maxTicks = 400)
	public void aFullCastAtFortyFiveDegreesGoesTheReachOfItsGrappleLevel(GameTestHelper helper) {
		ServerPlayer player = survivor(helper, "cast-full", new Vec3(1.5, 60, 1.5));
		GameTestSequence test = helper.startSequence();
		distance(helper, test, player, 0, FULL, 12);
		finish(helper, test, player);
	}

	@GameTest(maxTicks = 400)
	public void halfTheChargeGoesHalfAsFar(GameTestHelper helper) {
		ServerPlayer player = survivor(helper, "cast-half", new Vec3(1.5, 75, 1.5));
		GameTestSequence test = helper.startSequence();
		distance(helper, test, player, 0, HALF, 6);
		// A tap is a short cast, not nothing.
		distance(helper, test, player, 0, 0, 3);
		finish(helper, test, player);
	}

	@GameTest(maxTicks = 400)
	public void aCastStraightUpRisesHalfTheReach(GameTestHelper helper) {
		ServerPlayer player = survivor(helper, "cast-up", new Vec3(1.5, 90, 1.5));
		GameTestSequence test = helper.startSequence();
		for (int level = 0; level <= 0; level++) {
			int grapple = level;
			double expected = new double[] {6}[level];
			Flight flight = new Flight();
			test.thenExecute(() -> flight.start(cast(helper, player, grapple, FULL, -90)))
				.thenWaitUntil(() -> helper.assertTrue(flight.falling(), "still rising"))
				.thenExecute(() -> {
					// Reel first, so a miss is the failure reported, not the next cast finding a hook still out.
					reel(helper, player);
					helper.assertTrue(Math.abs(flight.top - flight.from.y - expected) < 1,
						"level " + grapple + " straight up should rise " + expected + ", rose " + (flight.top - flight.from.y));
				});
		}
		finish(helper, test, player);
	}

	@GameTest(maxTicks = 400)
	public void theSameCastLandsInTheSamePlaceEvenOnTheMove(GameTestHelper helper) {
		ServerPlayer player = survivor(helper, "cast-same", new Vec3(1.5, 105, 1.5));
		GameTestSequence test = helper.startSequence();
		Flight first = new Flight();
		Flight second = new Flight();
		Flight moving = new Flight();
		for (Flight flight : new Flight[] {first, second, moving}) {
			test.thenExecute(() -> {
				player.setDeltaMovement(flight == moving ? new Vec3(0.4, 0.3, 0.5) : Vec3.ZERO);
				flight.start(cast(helper, player, 0, FULL, -45));
			}).thenWaitUntil(() -> helper.assertTrue(flight.cameDown(), "still flying"))
				.thenExecute(() -> reel(helper, player));
		}
		test.thenExecute(() -> {
			helper.assertTrue(first.landed.distanceTo(second.landed) < 1e-6, "two casts alike: " + first.landed + " and " + second.landed);
			helper.assertTrue(first.landed.distanceTo(moving.landed) < 1e-6, "cast on the move: " + moving.landed + ", not " + first.landed);
		});
		finish(helper, test, player);
	}

	@GameTest(maxTicks = 200)
	public void aBobberInWaterStillBobs(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				boolean rim = x == 0 || x == 7 || z == 0 || z == 7;
				helper.setBlock(x, 1, z, Blocks.STONE);
				helper.setBlock(x, 2, z, rim ? Blocks.STONE : Blocks.WATER);
				helper.setBlock(x, 3, z, rim ? Blocks.STONE : Blocks.WATER);
			}
		}
		ServerPlayer player = survivor(helper, "cast-pond", new Vec3(1.5, 5, 3.5));
		double surface = helper.absolutePos(new BlockPos(0, 4, 0)).getY();
		cast(helper, player, 0, 0, 0);
		helper.startSequence().thenIdle(80).thenExecute(() -> {
			FishingHook hook = player.fishing;
			helper.assertTrue(hook != null && hook.isAlive(), "the hook should be out");
			helper.assertTrue(helper.getLevel().getFluidState(hook.blockPosition()).is(FluidTags.WATER) && Math.abs(hook.getY() - surface) < 0.6,
				"the bobber should float at the surface, " + surface + ", not at " + hook.getY());
			reel(helper, player);
			leave(helper, player);
		}).thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void aBobberStopsAtAWall(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = survivor(helper, "cast-wall", new Vec3(1.5, 2, 3.5));
		cast(helper, player, 0, FULL, -10);
		double face = helper.absolutePos(new BlockPos(6, 0, 0)).getX();
		double floor = helper.absolutePos(new BlockPos(0, 2, 0)).getY();
		helper.startSequence().thenIdle(60).thenExecute(() -> {
			FishingHook hook = player.fishing;
			helper.assertTrue(hook != null && hook.isAlive(), "the hook should be out");
			helper.assertTrue(hook.getX() < face && hook.getX() > face - 1.5 && Math.abs(hook.getY() - floor) < 0.1,
				"the bobber should drop to the floor under the wall, not be at " + hook.position());
			reel(helper, player);
			leave(helper, player);
		}).thenSucceed();
	}

	/** One cast at 45 degrees, checked where it comes back down to the height it left from. */
	private static void distance(GameTestHelper helper, GameTestSequence test, ServerPlayer player, int grapple, int charge, double expected) {
		Flight flight = new Flight();
		test.thenExecute(() -> flight.start(cast(helper, player, grapple, charge, -45)))
			.thenWaitUntil(() -> helper.assertTrue(flight.cameDown(), "still flying"))
			.thenExecute(() -> {
				double gone = flight.landed.x - player.getX();
				reel(helper, player);
				helper.assertTrue(Math.abs(gone - expected) < 1,
					"level " + grapple + " held " + charge + " ticks should land " + expected + " blocks away, landed " + gone);
			});
	}

	private static final class Flight {
		private FishingHook hook;
		private Vec3 from;
		private Vec3 last;
		private double top;
		private Vec3 landed;

		void start(FishingHook cast) {
			this.hook = cast;
			this.from = this.last = cast.position();
			this.top = this.from.y;
		}

		/** Whether it has come back down through the height it was cast from, setting {@link #landed}. */
		boolean cameDown() {
			// An earlier failed step leaves the rest of the sequence running, with this cast never made.
			if (this.hook == null) {
				return false;
			}
			Vec3 now = this.hook.position();
			if (this.landed == null && now.y < this.from.y && this.last.y >= this.from.y) {
				this.landed = this.last.lerp(now, (this.last.y - this.from.y) / (this.last.y - now.y));
			}
			this.last = now;
			return this.landed != null;
		}

		boolean falling() {
			if (this.hook == null) {
				return false;
			}
			double y = this.hook.getY();
			this.top = Math.max(this.top, y);
			return y < this.top - 0.2;
		}
	}

	/** A stone floor and a wall five blocks high across x = 6. */
	private static void wall(GameTestHelper helper) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				helper.setBlock(x, 1, z, Blocks.STONE);
				for (int y = 2; y < 7 && x >= 6; y++) {
					helper.setBlock(x, y, z, Blocks.STONE);
				}
			}
		}
	}

	/** Puts a rod in the player's hand, holds use for {@code charge} ticks and lets go, looking east at {@code pitch}. */
	private static FishingHook cast(GameTestHelper helper, ServerPlayer player, int grapple, int charge, float pitch) {
		ItemStack rod = new ItemStack(Items.FISHING_ROD);
		player.setItemInHand(InteractionHand.MAIN_HAND, rod);
		player.snapTo(player.getX(), player.getY(), player.getZ(), EAST, pitch);
		rod.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		helper.assertTrue(player.isUsingItem() && player.fishing == null, "use should start charging, not cast");
		rod.releaseUsing(helper.getLevel(), player, rod.getUseDuration(player) - charge);
		player.stopUsingItem();
		helper.assertTrue(player.fishing != null, "letting go should cast");
		return player.fishing;
	}

	private static void reel(GameTestHelper helper, ServerPlayer player) {
		player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		helper.assertTrue(player.fishing == null, "use should reel the hook in");
	}

	private static void finish(GameTestHelper helper, GameTestSequence test, ServerPlayer player) {
		test.thenExecute(() -> leave(helper, player)).thenSucceed();
	}

	private static void leave(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
	}

	/** A survival player (the helper's mock player is always in creative, so nothing wears). */
	private static ServerPlayer survivor(GameTestHelper helper, String name, Vec3 at) {
		var server = helper.getLevel().getServer();
		var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
			new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
		new io.netty.channel.embedded.EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		Vec3 spot = helper.absoluteVec(at);
		player.snapTo(spot.x, spot.y, spot.z, EAST, 0);
		return player;
	}
}
