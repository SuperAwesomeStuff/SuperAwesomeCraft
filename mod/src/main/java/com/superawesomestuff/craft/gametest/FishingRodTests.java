package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.enchanting.Grapple;
import com.superawesomestuff.craft.enchanting.GrappleLine;
import com.superawesomestuff.craft.enchanting.GrappleRope;
import com.superawesomestuff.craft.enchanting.ModEnchantments;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/**
 * Run with {@code ./gradlew runGametest}. Covers casting a fishing rod and the Grapple hook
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
		awaitOpenAir(helper, test, player);
		// The longer two are past vanilla's 32 blocks of line.
		distance(helper, test, player, 0, FULL, 24);
		distance(helper, test, player, 1, FULL, 32);
		distance(helper, test, player, 2, FULL, 40);
		finish(helper, test, player);
	}

	@GameTest(maxTicks = 400)
	public void halfTheChargeGoesHalfAsFar(GameTestHelper helper) {
		ServerPlayer player = survivor(helper, "cast-half", new Vec3(1.5, 75, 1.5));
		GameTestSequence test = helper.startSequence();
		awaitOpenAir(helper, test, player);
		distance(helper, test, player, 0, HALF, 18);
		distance(helper, test, player, 1, HALF, 22);
		distance(helper, test, player, 2, HALF, 26);
		// A tap casts the same short way with any rod.
		distance(helper, test, player, 0, 0, 12);
		distance(helper, test, player, 1, 0, 12);
		distance(helper, test, player, 2, 0, 12);
		finish(helper, test, player);
	}

	@GameTest(maxTicks = 400)
	public void aCastStraightUpRisesHalfTheReach(GameTestHelper helper) {
		ServerPlayer player = survivor(helper, "cast-up", new Vec3(1.5, 90, 1.5));
		GameTestSequence test = helper.startSequence();
		awaitOpenAir(helper, test, player);
		for (int level = 0; level <= 2; level++) {
			int grapple = level;
			double expected = new double[] {12, 16, 20}[level];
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
		awaitOpenAir(helper, test, player);
		Flight first = new Flight();
		Flight second = new Flight();
		Flight moving = new Flight();
		for (Flight flight : new Flight[] {first, second, moving}) {
			test.thenExecute(() -> {
				player.setDeltaMovement(flight == moving ? new Vec3(0.4, 0.3, 0.5) : Vec3.ZERO);
				flight.start(cast(helper, player, 0, FULL, -45));
			}).thenWaitUntil(() -> helper.assertTrue(flight.cameDown(), "still flying: " + flight.where()))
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
		// A Grapple rod too: water mustn't hold the hook.
		cast(helper, player, 1, 0, 80);
		helper.startSequence().thenIdle(80).thenExecute(() -> {
			FishingHook hook = player.fishing;
			helper.assertTrue(hook != null && GrappleRope.holding(hook) == null, "the hook should be out and not stuck");
			helper.assertTrue(helper.getLevel().getFluidState(hook.blockPosition()).is(FluidTags.WATER) && Math.abs(hook.getY() - surface) < 0.6,
				"the bobber should float at the surface, " + surface + ", not at " + hook.getY());
			reel(helper, player);
			leave(helper, player);
		}).thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void aPlainBobberStopsAtAWallAndDoesNotStick(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = survivor(helper, "cast-wall", new Vec3(1.5, 2, 3.5));
		cast(helper, player, 0, FULL, -10);
		double face = helper.absolutePos(new BlockPos(6, 0, 0)).getX();
		double floor = helper.absolutePos(new BlockPos(0, 2, 0)).getY();
		helper.startSequence().thenIdle(60).thenExecute(() -> {
			FishingHook hook = player.fishing;
			helper.assertTrue(hook != null && GrappleRope.holding(hook) == null, "a plain rod has no rope");
			helper.assertTrue(hook.getX() < face && hook.getX() > face - 1.5 && Math.abs(hook.getY() - floor) < 0.1,
				"the bobber should drop to the floor under the wall, not be at " + hook.position());
			reel(helper, player);
			leave(helper, player);
		}).thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void aGrappleHookSticksToAWallAndLettingGoWearsTheRod(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = survivor(helper, "cast-grapple", new Vec3(1.5, 2, 3.5));
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
		cast(helper, player, 2, FULL, -10);
		double face = helper.absolutePos(new BlockPos(6, 0, 0)).getX();
		Vec3[] stuck = new Vec3[1];
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(GrappleRope.holding(player.fishing) != null, "not stuck yet"))
			.thenExecute(() -> stuck[0] = player.fishing.position())
			.thenIdle(40)
			.thenExecute(() -> {
				helper.assertTrue(Math.abs(stuck[0].x - face) < 0.2, "stuck on the wall's face at x " + face + ", not " + stuck[0]);
				helper.assertTrue(player.fishing != null && player.fishing.position().distanceTo(stuck[0]) < 1e-6, "the hook should hold still");
				helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 0, "wear while stuck");
				player.setOnGround(false);
				helper.assertFalse(player.tryToStartFallFlying(), "no gliding off the rope");
				player.setOnGround(true);
				player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
				helper.assertTrue(player.fishing == null, "using the rod lets go");
				helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "wear from letting go");
				helper.assertFalse(player.isUsingItem(), "letting go doesn't start a charge");
				player.setOnGround(false);
				helper.assertTrue(player.tryToStartFallFlying(), "off the rope the Elytra opens");
				player.stopFallFlying();
				leave(helper, player);
			}).thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void aHookAHairAboveTheGroundSticksOnTopOfIt(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = survivor(helper, "cast-graze", new Vec3(1.5, 2, 3.5));
		FishingHook hook = cast(helper, player, 1, FULL, 0);
		Vec3 above = helper.absoluteVec(new Vec3(3.5, 2.0001, 3.5));
		hook.setPos(above);
		hook.setDeltaMovement(1, -0.3, 0);
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(GrappleRope.holding(hook) != null, "not stuck yet"))
			.thenExecute(() -> {
				helper.assertTrue(hook.position().distanceTo(above) < 0.1 && hook.getY() > Math.floor(above.y), "stuck at " + hook.position() + ", not on the ground under " + above);
				reel(helper, player);
				leave(helper, player);
			}).thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void aRopeLetGoOfInMidAirCannotBeChained(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = survivor(helper, "cast-chain", new Vec3(1.5, 2, 3.5));
		cast(helper, player, 2, FULL, -10);
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(GrappleRope.holding(player.fishing) != null, "not stuck yet"))
			.thenExecute(() -> {
				player.setOnGround(false);
				use(helper, player);
				helper.assertTrue(player.fishing == null, "let go in mid air, the hook is gone at once");
				helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "wear from letting go");
				// The helper's players aren't ticked by a client, so tick them here.
				player.doTick();
				use(helper, player);
				helper.assertFalse(player.isUsingItem(), "until they're grounded, use does nothing");
				hold(helper, player, 2);
				use(helper, player);
				helper.assertFalse(player.isUsingItem(), "a second Grapple rod shouldn't charge in mid air");
				hold(helper, player, 0);
				use(helper, player);
				helper.assertTrue(player.isUsingItem(), "a plain rod is never blocked");
				player.stopUsingItem();
				player.setOnGround(true);
				player.doTick();
				hold(helper, player, 2);
				use(helper, player);
				helper.assertTrue(player.isUsingItem(), "grounded again, a Grapple rod charges");
				player.stopUsingItem();
				leave(helper, player);
			}).thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void aRopeEndsAGlide(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = survivor(helper, "cast-glide", new Vec3(1.5, 2, 3.5));
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
		cast(helper, player, 1, FULL, -10);
		player.setOnGround(false);
		player.startFallFlying();
		player.doTick();
		helper.assertTrue(player.isFallFlying(), "a hook still in the air leaves them gliding");
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(GrappleRope.holding(player.fishing) != null, "not stuck yet"))
			.thenExecute(() -> {
				player.setOnGround(false);
				player.startFallFlying();
				player.doTick();
				helper.assertFalse(player.isFallFlying(), "gliding on the rope");
				leave(helper, player);
			}).thenSucceed();
	}

	@GameTest(maxTicks = 300)
	public void aTeleportLetsGoButGettingOffAMountDoesNot(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = survivor(helper, "cast-teleport", new Vec3(1.5, 2, 3.5));
		Vec3 start = player.position();
		cast(helper, player, 1, FULL, -10);
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(GrappleRope.holding(player.fishing) != null, "not stuck yet"))
			.thenExecute(() -> {
				player.dismountTo(start.x + 1, start.y, start.z);
				helper.assertTrue(GrappleRope.holding(player.fishing) != null, "getting off a mount should keep the rope");
				// How Chorus Fruit moves a player.
				player.teleportTo(start.x, start.y + 8, start.z);
				helper.assertTrue(player.fishing == null, "Chorus Fruit should let go");
				player.teleportTo(start.x, start.y, start.z);
				// Back on the ground, they can cast again.
				player.setOnGround(true);
				player.doTick();
				cast(helper, player, 1, FULL, -10);
			})
			.thenWaitUntil(() -> helper.assertTrue(GrappleRope.holding(player.fishing) != null, "not stuck again yet"))
			.thenExecute(() -> {
				// How Ender Pearls, portals and /tp do.
				player.teleportTo(helper.getLevel(), start.x, start.y + 8, start.z, java.util.Set.of(), 0, 0, true);
				helper.assertTrue(player.fishing == null, "a teleport should let go");
				leave(helper, player);
			}).thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void breakingTheHookedBlockLetsGo(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = survivor(helper, "cast-break", new Vec3(1.5, 2, 3.5));
		cast(helper, player, 1, FULL, -10);
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(GrappleRope.holding(player.fishing) != null, "not stuck yet"))
			.thenExecute(() -> {
				for (int z = 0; z < 8; z++) {
					for (int y = 2; y < 7; y++) {
						helper.setBlock(6, y, z, Blocks.AIR);
					}
				}
			})
			.thenIdle(2)
			.thenExecute(() -> {
				helper.assertTrue(player.fishing == null, "with the block gone, the rope should be too");
				leave(helper, player);
			}).thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void aGrappleHookCatchesAMobInFrontOfAWall(GameTestHelper helper) {
		wall(helper);
		ServerPlayer player = survivor(helper, "cast-mob", new Vec3(1.5, 2, 3.5));
		// Against the wall, so one tick's flight reaches both.
		var cow = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.COW, new Vec3(5.5, 2, 3.5));
		cast(helper, player, 2, FULL, 0);
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(player.fishing != null && player.fishing.getHookedIn() == cow, "the hook should catch the cow"))
			.thenExecute(() -> {
				helper.assertTrue(GrappleRope.holding(player.fishing) == null, "a mob is no anchor");
				reel(helper, player);
				leave(helper, player);
			}).thenSucceed();
	}

	@GameTest(maxTicks = 300)
	public void theLineBendsOverATopEdgeUntilTheHandsAreOverIt(GameTestHelper helper) {
		// A cliff whose face is at x 4 and whose top is at y + 4.
		int y = 130;
		fill(helper, 0, y, 0, 15, y, 7);
		fill(helper, 4, y + 1, 0, 15, y + 3, 7);
		// Right along the seam between two rows of blocks, which isn't a corner to bend at.
		ServerPlayer player = survivor(helper, "line-lip", new Vec3(1.5, y + 1, 4));
		Vec3 edge = helper.absoluteVec(new Vec3(4, y + 4, 4));
		GameTestSequence test = helper.startSequence();
		awaitOpenAir(helper, test, player);
		castAndBend(helper, test, player, -50, 1);
		test.thenExecute(() -> {
			Vec3 bend = corners(player).getFirst();
			helper.assertTrue(player.fishing.getY() > edge.y && player.fishing.getX() > edge.x + 3, "the hook should be well back on top, not at " + player.fishing.position());
			assertAt(helper, bend, edge.add(-0.05, 0.05, 0));
			// Hands over the edge, body still under it: the line is clear, and the bend stays for them to climb round.
			moveTo(helper, player, new Vec3(3.6, y + 3.3, 4));
		}).thenIdle(2).thenExecute(() -> {
			helper.assertValueEqual(corners(player).size(), 1, "bends with their hands just over the edge");
			// Their feet over it too.
			moveTo(helper, player, new Vec3(3.6, y + 4.1, 4));
		}).thenIdle(2).thenExecute(() -> {
			helper.assertValueEqual(corners(player).size(), 0, "bends with them over the edge");
			moveTo(helper, player, new Vec3(1.5, y + 1, 4));
		}).thenIdle(2).thenExecute(() -> {
			helper.assertValueEqual(corners(player).size(), 1, "bends back down");
			// High over the cliff, the line is clear again.
			moveTo(helper, player, new Vec3(1.5, y + 7, 4));
		}).thenIdle(2).thenExecute(() -> {
			helper.assertValueEqual(corners(player).size(), 0, "bends from high up");
			// A block put in the line bends nothing: it passes straight through until it's clear.
			Vec3 middle = player.position().add(0, 1.2, 0).lerp(player.fishing.position(), 0.5);
			helper.getLevel().setBlockAndUpdate(BlockPos.containing(middle), Blocks.STONE.defaultBlockState());
		}).thenIdle(2).thenExecute(() -> helper.assertValueEqual(corners(player).size(), 0, "bends round a block put in the line"));
		finish(helper, test, player);
	}

	@GameTest(maxTicks = 300)
	public void theLineFallsOntoWhatIsLeftWhenItsCornerIsMined(GameTestHelper helper) {
		// The cliff of the top edge test. Its front two rows of the top layer are mined, then all of the layer.
		int y = 190;
		fill(helper, 0, y, 0, 15, y, 7);
		fill(helper, 4, y + 1, 0, 15, y + 3, 7);
		ServerPlayer player = survivor(helper, "line-mined", new Vec3(1.5, y + 1, 3.5));
		GameTestSequence test = helper.startSequence();
		awaitOpenAir(helper, test, player);
		castAndBend(helper, test, player, -50, 1);
		test.thenExecute(() -> {
			assertAt(helper, corners(player).getFirst(), helper.absoluteVec(new Vec3(3.95, y + 4.05, 3.5)));
			fill(helper, 4, y + 2, 0, 5, y + 3, 7, Blocks.AIR);
		}).thenIdle(2).thenExecute(() -> {
			Vec3 edge = helper.absoluteVec(new Vec3(5.95, y + 4.05, 3.5));
			helper.assertTrue(corners(player).stream().anyMatch(bend -> bend.distanceTo(edge) < 0.05), "a bend should be at the new edge, " + edge + ", not at " + corners(player));
			double old = helper.absoluteVec(new Vec3(3.95, y + 4.05, 3.5)).y;
			double face = helper.absoluteVec(new Vec3(5, 0, 0)).x;
			helper.assertTrue(corners(player).stream().noneMatch(bend -> bend.x < face && bend.y > old - 0.1), "no bend should hang in the air: " + corners(player));
		});
		finish(helper, test, player);
	}

	@GameTest(maxTicks = 300)
	public void theLineBendsTwiceOverAThickWall(GameTestHelper helper) {
		// Three thick, from x 4 to 7, its top at y + 4. The hook lands behind it.
		int y = 145;
		fill(helper, 0, y, 0, 17, y, 7);
		fill(helper, 4, y + 1, 0, 6, y + 3, 7);
		ServerPlayer player = survivor(helper, "line-thick", new Vec3(1.5, y + 1, 3.5));
		GameTestSequence test = helper.startSequence();
		awaitOpenAir(helper, test, player);
		castAndBend(helper, test, player, -65, 2);
		test.thenExecute(() -> {
			helper.assertTrue(player.fishing.getY() < helper.absoluteVec(new Vec3(0, y + 2, 0)).y, "the hook should be down behind the wall, not at " + player.fishing.position());
			// From the hook's end.
			assertAt(helper, corners(player).get(0), helper.absoluteVec(new Vec3(7.05, y + 4.05, 3.5)));
			assertAt(helper, corners(player).get(1), helper.absoluteVec(new Vec3(3.95, y + 4.05, 3.5)));
			// Closer in, so the wall is still in the way without its top layer.
			moveTo(helper, player, new Vec3(2.7, y + 1, 3.5));
		}).thenIdle(2).thenExecute(() -> {
			// Mine the whole layer, and both bends fall to the one below.
			fill(helper, 4, y + 3, 0, 6, y + 3, 7, Blocks.AIR);
		}).thenIdle(2).thenExecute(() -> {
			helper.assertValueEqual(corners(player).size(), 2, "bends over what's left of the wall");
			assertAt(helper, corners(player).get(0), helper.absoluteVec(new Vec3(7.05, y + 3.05, 3.5)));
			assertAt(helper, corners(player).get(1), helper.absoluteVec(new Vec3(3.95, y + 3.05, 3.5)));
		});
		finish(helper, test, player);
	}

	@GameTest(maxTicks = 300)
	public void theLineBendsRoundAWallsEnd(GameTestHelper helper) {
		// Five high, its face at x 4, ending at z 4. The cast goes past the end.
		int y = 160;
		fill(helper, 0, y, 0, 17, y, 7);
		fill(helper, 4, y + 1, 0, 4, y + 5, 3);
		ServerPlayer player = survivor(helper, "line-end", new Vec3(1.5, y + 1, 4.6));
		GameTestSequence test = helper.startSequence();
		awaitOpenAir(helper, test, player);
		test.thenExecute(() -> cast(helper, player, 1, 0, -50))
			.thenWaitUntil(() -> helper.assertTrue(GrappleRope.holding(player.fishing) != null, "not stuck yet"))
			.thenIdle(2)
			.thenExecute(() -> {
				helper.assertValueEqual(corners(player).size(), 0, "bends with nothing in the way");
				moveTo(helper, player, new Vec3(1.5, y + 1, 1.5));
			}).thenIdle(2).thenExecute(() -> {
				helper.assertValueEqual(corners(player).size(), 1, "bends behind the wall");
				Vec3 bend = corners(player).getFirst();
				Vec3 end = helper.absoluteVec(new Vec3(3.95, y, 4.05));
				helper.assertTrue(Math.abs(bend.x - end.x) < 0.01 && Math.abs(bend.z - end.z) < 0.01, "the bend should be at the wall's end, " + end + ", not " + bend);
				moveTo(helper, player, new Vec3(1.5, y + 1, 4.6));
			}).thenIdle(2).thenExecute(() -> helper.assertValueEqual(corners(player).size(), 0, "bends back past the end"));
		finish(helper, test, player);
	}

	@GameTest(maxTicks = 300)
	public void theLineHoldsToAnOverhangUntilTheBodyIsOut(GameTestHelper helper) {
		// The cliff of the top edge test, its top row jutting a block out over the face, to x 3.
		int y = 175;
		fill(helper, 0, y, 0, 15, y, 7);
		fill(helper, 4, y + 1, 0, 15, y + 3, 7);
		fill(helper, 3, y + 3, 0, 3, y + 3, 7);
		ServerPlayer player = survivor(helper, "line-overhang", new Vec3(1.5, y + 1, 3.5));
		GameTestSequence test = helper.startSequence();
		awaitOpenAir(helper, test, player);
		// Steeper than the other casts, to clear the jut.
		test.thenExecute(() -> cast(helper, player, 1, 0, -58))
			.thenWaitUntil(() -> helper.assertTrue(GrappleRope.holding(player.fishing) != null, "not stuck yet"))
			.thenIdle(2)
			.thenExecute(() -> helper.assertValueEqual(corners(player).size(), 1, "bends, hooked at " + player.fishing.position()));
		// In under the jut, the line goes round both its edges.
		test.thenExecute(() -> moveTo(helper, player, new Vec3(3.4, y + 1, 3.5))).thenIdle(2).thenExecute(() -> {
			helper.assertValueEqual(corners(player).size(), 2, "bends from under the overhang");
			assertAt(helper, corners(player).get(1), helper.absoluteVec(new Vec3(2.95, y + 2.95, 3.5)));
			// Hands out past it, but not the body.
			moveTo(helper, player, new Vec3(2.85, y + 1, 3.5));
		}).thenIdle(2).thenExecute(() -> {
			helper.assertValueEqual(corners(player).size(), 2, "bends with only their hands out");
			moveTo(helper, player, new Vec3(2.65, y + 1, 3.5));
		}).thenIdle(2).thenExecute(() -> helper.assertValueEqual(corners(player).size(), 1, "bends with their body out"));
		finish(helper, test, player);
	}

	/** Lays the line over random bumpy cliffs, and pulls its end in toward the hook as the winch does. */
	@GameTest(maxTicks = 20)
	public void theLineStaysOutOfBumpyGround(GameTestHelper helper) {
		int y = 200;
		Vec3 origin = helper.absoluteVec(new Vec3(0, y, 0));
		Vec3 east = helper.absoluteVec(new Vec3(1, y, 0)).subtract(origin);
		Vec3 south = helper.absoluteVec(new Vec3(0, y, 1)).subtract(origin);
		int casts = 0;
		List<String> inRock = new ArrayList<>();
		// Four of these have an inside corner where it's easy to miss a bend.
		for (int hill = 119; hill < 169; hill++) {
			Random random = new Random(hill);
			// Its face at x 5, here and there set back a block.
			for (int x = 5; x < 22; x++) {
				for (int z = 0; z < 12; z++) {
					int top = x == 5 && random.nextInt(4) == 0 ? 0 : 5 + x / 7 + (random.nextInt(3) == 0 ? 1 : 0);
					fill(helper, x, y, z, x, y + top - 1, z);
					fill(helper, x, y + top, z, x, y + 9, z, Blocks.AIR);
				}
			}
			for (int i = 0; i < 40; i++) {
				Vec3 hold = origin.add(east.scale(1 + random.nextDouble() * 3.5)).add(0, Grapple.HOLD_HEIGHT, 0).add(south.scale(1 + random.nextDouble() * 6));
				double yaw = random.nextDouble() * 0.9 - 0.2;
				double pitch = Math.toRadians(50 + random.nextInt(25));
				Vec3 velocity = east.scale(Math.cos(yaw) * Math.cos(pitch)).add(south.scale(Math.sin(yaw) * Math.cos(pitch))).add(0, Math.sin(pitch), 0)
					.scale(1 + random.nextDouble() * 0.4);
				List<Vec3> flight = new ArrayList<>();
				Vec3 hook = fly(helper, hold, velocity, flight);
				if (hook == null || hook.y < origin.y + 2) {
					continue;
				}
				casts++;
				GrappleLine line = GrappleLine.along(helper.getLevel(), hook, flight, hold);
				double most = inRock(helper, line, hold);
				for (int tick = 0; tick < 60; tick++) {
					hold = pulledIn(helper, line, hold);
					line.moveTo(helper.getLevel(), hold);
					most = Math.max(most, inRock(helper, line, hold));
				}
				if (most > 0.5) {
					inRock.add("cast " + i + " over hill " + hill + ": " + most);
				}
			}
		}
		helper.assertTrue(casts > 500, "only " + casts + " casts stuck");
		helper.assertTrue(inRock.isEmpty(), "of " + casts + " lines, these went through rock for this many blocks: " + inRock);
		helper.succeed();
	}

	/** Where something thrown at {@code velocity} hits a block, or null. Adds where it was each tick to {@code flight}. */
	private static @Nullable Vec3 fly(GameTestHelper helper, Vec3 at, Vec3 velocity, List<Vec3> flight) {
		for (int tick = 0; tick < 80; tick++) {
			flight.add(at);
			BlockHitResult hit = helper.getLevel().clip(new ClipContext(at, at.add(velocity), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
			if (hit.getType() != HitResult.Type.MISS) {
				return hit.getLocation().add(hit.getDirection().getUnitVec3().scale(0.05));
			}
			at = at.add(velocity);
			velocity = velocity.add(0, -0.05, 0);
		}
		return null;
	}

	/** The hold point a tick further in along the line, or up if a player wouldn't fit there. */
	private static Vec3 pulledIn(GameTestHelper helper, GrappleLine line, Vec3 hold) {
		Vec3 in = (line.last() == null ? line.hook() : line.last().pull()).subtract(hold);
		Vec3 step = in.length() < Grapple.WINCH[1] ? in : in.normalize().scale(Grapple.WINCH[1]);
		for (Vec3 way : List.of(step, new Vec3(0, step.y, 0), new Vec3(step.x, step.y, 0), new Vec3(0, step.y, step.z), new Vec3(0, Grapple.WINCH[1], 0))) {
			Vec3 feet = hold.add(way).subtract(0, Grapple.HOLD_HEIGHT, 0);
			if (helper.getLevel().noCollision(EntityTypes.PLAYER.getDimensions().makeBoundingBox(feet))) {
				return hold.add(way);
			}
		}
		return hold;
	}

	/** How much of the line is inside blocks. */
	private static double inRock(GameTestHelper helper, GrappleLine line, Vec3 hold) {
		List<Vec3> points = new ArrayList<>(line.corners());
		points.addFirst(line.hook());
		points.add(hold);
		double inside = 0;
		for (int i = 1; i < points.size(); i++) {
			Vec3 from = points.get(i - 1);
			Vec3 along = points.get(i).subtract(from);
			int steps = (int) Math.ceil(along.length() / 0.1);
			for (int j = 0; j < steps; j++) {
				if (helper.getLevel().getBlockState(BlockPos.containing(from.add(along.scale((j + 0.5) / steps)))).isSolidRender()) {
					inside += along.length() / steps;
				}
			}
		}
		return inside;
	}

	/** A tap cast up and over to the east, then waits for the line to have {@code bends} bends. */
	private static void castAndBend(GameTestHelper helper, GameTestSequence test, ServerPlayer player, float pitch, int bends) {
		test.thenExecute(() -> cast(helper, player, 1, 0, pitch))
			.thenWaitUntil(() -> helper.assertTrue(GrappleRope.holding(player.fishing) != null, "not stuck yet"))
			.thenIdle(2)
			.thenExecute(() -> helper.assertValueEqual(corners(player).size(), bends, "bends, hooked at " + player.fishing.position()));
	}

	private static List<Vec3> corners(ServerPlayer player) {
		return ((GrappleRope) player.fishing).superawesomecraft$corners();
	}

	private static void assertAt(GameTestHelper helper, Vec3 bend, Vec3 edge) {
		helper.assertTrue(bend.distanceTo(edge) < 0.05, "a bend should be at " + edge + ", not " + bend);
	}

	private static void moveTo(GameTestHelper helper, ServerPlayer player, Vec3 relative) {
		Vec3 to = helper.absoluteVec(relative);
		player.snapTo(to.x, to.y, to.z, player.getYRot(), player.getXRot());
	}

	private static void fill(GameTestHelper helper, int x0, int y0, int z0, int x1, int y1, int z1) {
		fill(helper, x0, y0, z0, x1, y1, z1, Blocks.STONE);
	}

	private static void fill(GameTestHelper helper, int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
			helper.setBlock(pos, block);
		}
	}

	/**
	 * Waits until the chunks a long cast crosses, east of the player, tick entities: a hook that flies into one that
	 * doesn't yet just hangs there.
	 */
	private static void awaitOpenAir(GameTestHelper helper, GameTestSequence test, ServerPlayer player) {
		BlockPos from = player.blockPosition();
		for (int east = 0; east <= 48; east += 16) {
			BlockPos ahead = from.east(east);
			helper.getLevel().setChunkForced(ahead.getX() >> 4, ahead.getZ() >> 4, true);
			test.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().isPositionEntityTicking(ahead), "the chunk at " + ahead + " isn't ticking"));
		}
	}

	/** One cast at 45 degrees, checked where it comes back down to the height it left from. */
	private static void distance(GameTestHelper helper, GameTestSequence test, ServerPlayer player, int grapple, int charge, double expected) {
		Flight flight = new Flight();
		test.thenExecute(() -> flight.start(cast(helper, player, grapple, charge, -45)))
			.thenWaitUntil(() -> helper.assertTrue(flight.cameDown(), "still flying: " + flight.where()))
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

		String where() {
			return this.hook == null ? "never cast" : this.hook.position() + (this.hook.isRemoved() ? ", removed" : "") + " from " + this.from;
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
		ItemStack rod = hold(helper, player, grapple);
		player.snapTo(player.getX(), player.getY(), player.getZ(), EAST, pitch);
		rod.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		helper.assertTrue(player.isUsingItem() && player.fishing == null, "use should start charging, not cast");
		rod.releaseUsing(helper.getLevel(), player, rod.getUseDuration(player) - charge);
		player.stopUsingItem();
		helper.assertTrue(player.fishing != null, "letting go should cast");
		return player.fishing;
	}

	/** Puts a new rod with that Grapple level in the player's main hand. */
	private static ItemStack hold(GameTestHelper helper, ServerPlayer player, int grapple) {
		ItemStack rod = new ItemStack(Items.FISHING_ROD);
		if (grapple > 0) {
			rod.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.GRAPPLE), grapple);
		}
		player.setItemInHand(InteractionHand.MAIN_HAND, rod);
		return rod;
	}

	private static void use(GameTestHelper helper, ServerPlayer player) {
		player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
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
