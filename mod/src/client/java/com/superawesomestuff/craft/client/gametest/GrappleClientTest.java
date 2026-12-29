package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.enchanting.GrappleRope;
import com.superawesomestuff.craft.enchanting.ModEnchantments;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Casting and Grapple in a real game (docs/season-1/getting-around/README.md), with real key presses. A player charges a
 * Grapple rod and casts at a four-block wall. The hook sticks and holds still, holding jump climbs, the rope holds past
 * the server's floating limit, sneak lowers, and a jump close to the hook hops them onto the top, still on the rope,
 * where jump is a plain jump. Using the rod lets go, and holding that click doesn't start the next cast. Then they swing
 * under a roof, wearing an Elytra that must stay shut, let go in mid air, which leaves them without a rod until they
 * land, and fish in a pond, with use held and toggled. Last, they hook a ceiling while gliding, teleport off the
 * rope, get off a horse with the hook still stuck, and climb past a wall to a hook behind it. At the end they cast onto
 * a clifftop, well back from its edge, where the line bends over the edge: holding jump gets them on top, and so does a
 * fresh jump after winching partway, and holding jump with the edge jutting out or the
 * cliff in two steps. Runs in singleplayer and on a dedicated server. Run with
 * {@code ./gradlew runClientGametest}.
 */
public class GrappleClientTest implements FabricClientGameTest {
	private static final int Y = 100;
	/** The wall's near face is at x 10; its top is at Y + WALL. */
	private static final int WALL = 4;
	/** The roof's underside is at Y + ROOF. */
	private static final int ROOF = 7;
	/** The height of the clifftop. */
	private static final int CLIFF = 6;
	/** A second, high one, built for the glide. */
	private static final int CEILING = 30;
	/** Anything but the sky, which is all that is behind where a wound-back rod reaches. */
	private static final Pixels.Colour NOT_SKY = (r, g, b) -> b < 200 || r > 180;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			grapple(context, singleplayer.getServer(), "singleplayer");
		}
		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
			TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			grapple(context, server, "server");
		}
	}

	private static void grapple(ClientGameTestContext context, TestServerContext server, String where) {
		server.runCommand("time set noon");
		server.runCommand("gamerule advance_time false");
		server.runCommand("weather clear");
		server.runCommand("gamemode survival @a");
		server.runCommand("gamerule show_advancement_messages false");
		build(server);

		// The wall: charge from 2.5 blocks back, aimed near its top.
		stand(context, server, new Vec3(7.5, Y, 0.5), -90, -45);
		// Wound back, the rod reaches higher on the right than it does at rest.
		context.runOnClient(client -> client.gui.toastManager().clear());
		Pixels rest = Pixels.shoot(context, where + "-grapple-at-rest");
		check(rodPixelsUpRight(rest) < 100, where, "at rest the rod shouldn't reach that high: " + rodPixelsUpRight(rest));
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(25);
		check(context.computeOnClient(client -> client.player.isUsingItem() && client.player.fishing == null), where,
			"holding use should charge, with nothing cast yet");
		Pixels wound = Pixels.shoot(context, where + "-grapple-charging-first-person");
		check(rodPixelsUpRight(wound) > 600, where, "the rod should be wound back, up on the right: " + rodPixelsUpRight(wound));
		for (CameraType camera : new CameraType[] {CameraType.THIRD_PERSON_BACK, CameraType.THIRD_PERSON_FRONT}) {
			context.runOnClient(client -> client.options.setCameraType(camera));
			context.waitTicks(3);
			context.takeScreenshot(where + "-grapple-charging-" + (camera == CameraType.THIRD_PERSON_BACK ? "back" : "front"));
		}
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(20);
		Vec3 anchor = anchor(server);
		check(anchor != null, where, "the hook should stick to the wall");
		check(Math.abs(anchor.x - 10) < 0.2, where, "the hook should be on the wall, at " + anchor);
		// It holds still on the client too.
		double drift = 0;
		for (int i = 0; i < 20; i++) {
			context.waitTick();
			Vec3 seen = context.computeOnClient(client -> client.player.fishing == null ? Vec3.ZERO : client.player.fishing.position());
			drift = Math.max(drift, seen.distanceTo(anchor));
		}
		check(drift < 0.05, where, "the stuck hook should hold still, drifted " + drift);
		context.takeScreenshot(where + "-grapple-stuck");

		// Hold jump: the winch hauls the player up.
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(40);
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(10);
		double winched = playerY(server);
		double reeled = position(server).add(0, 1.2, 0).distanceTo(anchor);
		check(winched > Y + 0.8 && reeled < 2.2, where, "holding jump should winch the player up to the hook at " + anchor + ", got to " + winched);
		// The rope holds them there past the server's 80-tick floating limit, without a kick.
		context.waitTicks(100);
		double hanging = playerY(server);
		check(Math.abs(hanging - winched) < 0.5 && !onGround(server), where, "the rope should hold the player up, at " + hanging);
		check(rodWear(server) == 0, where, "a stuck hook shouldn't wear the rod yet");
		// Up against the wall, the line still shows between the rod and the hook.
		Pixels hangingUp = Pixels.shoot(context, where + "-grapple-hanging");
		int line = hangingUp.count(hangingUp.width() * 56 / 100, hangingUp.height() * 15 / 100, hangingUp.width() * 74 / 100, hangingUp.height() * 45 / 100,
			(r, g, b) -> r < 12 && g < 12 && b < 12);
		check(line > 100, where, "the line should show in front of the wall, dark pixels: " + line);

		// Hold sneak: down again.
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(20);
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(10);
		check(playerY(server) < hanging - 0.7 && onGround(server), where, "holding sneak should lower the player to the ground, at " + playerY(server));

		// Up once more, then a fresh jump close to the hook: hop over the edge and onto the wall.
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(40);
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(10);
		check(anchor(server) != null && !onGround(server), where, "climbing again should keep the rope, at " + position(server));
		// Jump stays held all the way over the edge, and the rope mustn't winch them for it.
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(30);
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(20);
		check(anchor(server) != null, where, "the hop should keep the rope");
		check(rodWear(server) == 0, where, "a hop shouldn't wear the rod, got " + rodWear(server));
		Vec3 landed = position(server);
		check(onTheWall(landed) && onGround(server), where, "the hop should land the player on top of the wall, at " + landed);
		context.takeScreenshot(where + "-grapple-hopped");

		// On top the hook is below them, so jump is a plain jump.
		context.getInput().holdKeyFor(options -> options.keyJump, 3);
		double highest = 0;
		for (int i = 0; i < 20; i++) {
			context.waitTick();
			highest = Math.max(highest, playerY(server));
		}
		check(highest > Y + WALL + 0.9, where, "jumping on top should be a whole jump, got to " + highest);
		check(onTheWall(position(server)) && onGround(server), where, "the rope shouldn't drag them off the top, at " + position(server));
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
		check(!hooked(server), where, "let go on the ground, the hook is back at once");
		check(rodWear(server) == 1, where, "letting go should wear the rod by 1, not " + rodWear(server));

		// Use lets go, and holding that click on doesn't charge the next cast.
		stand(context, server, new Vec3(7.5, Y, 0.5), -90, -30);
		cast(context);
		check(anchor(server) != null, where, "the hook should stick again");
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(30);
		check(!hooked(server), where, "using the rod should let go");
		check(!context.computeOnClient(client -> client.player.isUsingItem()), where, "the click that let go, held on, shouldn't charge");
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(5);
		check(!hooked(server), where, "nothing should be cast on releasing that click");
		check(rodWear(server) == 2, where, "each let go wears the rod by 1, got " + rodWear(server));

		// Under the roof: hook it ahead, winch off the ground, and swing under and past the hook.
		stand(context, server, new Vec3(24.5, Y, 0.5), -90, -60);
		cast(context);
		Vec3 roofHook = anchor(server);
		// The bobber is 0.25 tall, so its foot is that far under the roof when its top touches first.
		check(roofHook != null && Math.abs(roofHook.y - (Y + ROOF)) < 0.3, where, "the hook should stick to the roof, at " + roofHook);
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(8);
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(1);
		// A second press in mid air, too far from the hook to hop: the Elytra stays shut.
		check(!onGround(server), where, "winching should lift the player off the ground");
		context.getInput().holdKeyFor(options -> options.keyJump, 1);
		context.waitTicks(1);
		check(!context.computeOnClient(client -> client.player.isFallFlying())
			&& !server.computeOnServer(s -> player(s.getPlayerList()).isFallFlying()), where, "jump on the rope shouldn't open the Elytra");
		check(anchor(server) != null, where, "a jump far from the hook shouldn't let go");
		double furthest = 0;
		for (int i = 0; i < 40; i++) {
			context.waitTick();
			furthest = Math.max(furthest, position(server).x);
			if (i == 8) {
				context.takeScreenshot(where + "-grapple-swinging");
			}
		}
		check(furthest > roofHook.x + 0.3, where, "the player should swing past under the hook at x " + roofHook.x + ", got to " + furthest);
		// Higher, then let go in mid air: the hook is gone, and the rod is no use until they land.
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(30);
		context.getInput().releaseKey(options -> options.keyJump);
		check(!onGround(server), where, "the player should still be hanging, at " + position(server));
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(2);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(4);
		check(!onGround(server), where, "the player should still be falling, at " + position(server));
		check(!hooked(server) && context.computeOnClient(client -> client.player.fishing == null), where, "let go in mid air, the hook should be gone");
		check(!context.computeOnClient(client -> client.player.isUsingItem()), where, "use in mid air shouldn't charge");
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(40);
		check(onGround(server) && !hooked(server), where, "holding use through the landing shouldn't cast, at " + position(server));
		check(rodWear(server) == 3, where, "a hook taken back shouldn't wear the rod again, got " + rodWear(server));
		stand(context, server, new Vec3(24.5, Y, 0.5), -90, -60);
		cast(context);
		check(anchor(server) != null, where, "grounded again, the rod should cast");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(10);
		check(!hooked(server), where, "using the rod should let go of the roof");

		// Cast into water: it fishes like a normal rod, and reeling in with a held click doesn't recast.
		stand(context, server, new Vec3(-1.5, Y, 0.5), 90, 20);
		cast(context);
		context.waitTicks(20);
		boolean bobbing = server.computeOnServer(s -> {
			FishingHook h = player(s.getPlayerList()).fishing;
			return h != null && GrappleRope.holding(h) == null && h.level().getFluidState(h.blockPosition()).is(FluidTags.WATER);
		});
		check(bobbing, where, "cast into water, the hook should bob like a normal bobber");
		context.takeScreenshot(where + "-grapple-fishing");
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(30);
		check(!hooked(server) && !context.computeOnClient(client -> client.player.isUsingItem()), where,
			"reeling in with a held click shouldn't start a new cast");
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(5);
		check(!hooked(server), where, "nothing should be cast on releasing that click");

		// With Use Item on Toggle: one press charges, the next casts, the next reels in, and it all works again.
		context.runOnClient(client -> client.options.toggleUse().set(true));
		for (int i = 0; i < 2; i++) {
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(25);
			check(context.computeOnClient(client -> client.player.isUsingItem()), where, "a toggled use should charge, round " + i);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(20);
			check(hooked(server), where, "a second press should cast, round " + i);
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(10);
			check(!hooked(server) && !context.computeOnClient(client -> client.player.isUsingItem()), where, "a third should only reel in, round " + i);
		}
		context.runOnClient(client -> client.options.toggleUse().set(false));

		// Hook a ceiling while gliding: the glide ends and the rope swings them, no faster than they came.
		server.runOnServer(s -> {
			for (int x = -16; x <= 44; x++) {
				for (int z = -6; z <= 6; z++) {
					s.overworld().setBlockAndUpdate(new BlockPos(x, Y + CEILING, z), Blocks.NETHERRACK.defaultBlockState());
				}
			}
			player(s.getPlayerList()).connection.teleport(-14.5, Y + CEILING - 4, 0.5, -90, 10);
		});
		context.waitTicks(5);
		context.getInput().holdKeyFor(options -> options.keyJump, 1);
		context.waitTicks(3);
		check(context.computeOnClient(client -> client.player.isFallFlying()), where, "a jump in mid air should open the Elytra");
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(20);
		context.runOnClient(client -> client.player.setXRot(-60));
		// The server casts by the look it last heard of.
		context.waitTicks(2);
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(2);
		context.runOnClient(client -> client.player.setXRot(0));
		double fastest = 0;
		boolean glided = false;
		for (int i = 0; i < 50; i++) {
			context.waitTick();
			if (i >= 12) {
				fastest = Math.max(fastest, context.computeOnClient(client -> client.player.getDeltaMovement().horizontalDistance()));
				glided |= context.computeOnClient(client -> client.player.isFallFlying());
			}
		}
		check(anchor(server) != null && !onGround(server), where, "the hook should hold them under the ceiling, at " + position(server));
		check(!glided && fastest < 1.2, where, "the rope should end the glide, not speed it up: gliding " + glided + ", " + fastest + " blocks a tick");

		// Teleport off the rope, further than it is long: they stay where they were sent.
		server.runCommand("tp @a -1.5 " + Y + " 0.5");
		context.waitTicks(20);
		Vec3 sent = position(server);
		check(!hooked(server) && sent.distanceTo(new Vec3(-1.5, Y, 0.5)) < 0.5, where, "a teleport should let go of the rope, at " + sent);

		// Hook the wall from a horse, hold jump, and be carried off: getting off, they stay there, and jump climbs again.
		stand(context, server, new Vec3(7.5, Y, 0.5), -90, -10);
		server.runCommand("summon horse 7.5 " + Y + " 0.5 {NoAI:1b,Rotation:[-90f,0f],Tame:1b,Tags:[\"mount\"]}");
		server.runCommand("ride @p mount @n[tag=mount]");
		context.waitTicks(5);
		cast(context);
		check(anchor(server) != null && context.computeOnClient(client -> client.player.isPassenger()), where, "a rider should be able to hook the wall");
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(20);
		context.getInput().releaseKey(options -> options.keyJump);
		server.runOnServer(s -> player(s.getPlayerList()).getVehicle().setPos(-1.5, Y, 0.5));
		context.waitTicks(20);
		server.runCommand("ride @p dismount");
		context.waitTicks(20);
		Vec3 off = position(server);
		check(anchor(server) != null, where, "getting off should keep the rope");
		check(off.distanceTo(new Vec3(-1.5, Y, 0.5)) < 3, where, "getting off shouldn't pull them to the hook, at " + off);
		server.runCommand("kill @e[tag=mount]");
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(20);
		context.getInput().releaseKey(options -> options.keyJump);
		check(position(server).x > off.x + 2, where, "off the horse, jump should reel them in, at " + position(server));
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);

		// A hook on a cliff behind a wall, holding jump: over the wall or round its end, without being flung or put back.
		buildWallAndCliff(server, 4, 5, 22, -6);
		for (float pitch : new float[] {-40, -45, -50}) {
			climbPast(context, server, where, new Vec3(6.5, Y, 0.5), -90, pitch, false);
		}
		// Let go of jump partway up a taller wall, they hang there, and sneak lowers them. Nearer its top than this, a held
		// jump has already hopped.
		buildWallAndCliff(server, 6, 5, 22, -6);
		stand(context, server, new Vec3(8.5, Y, 0.5), -90, -75);
		cast(context);
		context.waitTicks(20);
		context.getInput().holdKey(options -> options.keyJump);
		for (int i = 0; i < 100 && playerY(server) < Y + 2; i++) {
			context.waitTick();
		}
		context.getInput().releaseKey(options -> options.keyJump);
		double released = playerY(server);
		check(released >= Y + 2, where, "holding jump should get them up the wall, at " + released);
		for (int i = 0; i < 100; i++) {
			context.waitTick();
			check(Math.abs(playerY(server) - released) < 0.5, where, "letting go of jump at " + released + " should leave them there, not at " + playerY(server));
		}
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(40);
		context.getInput().releaseKey(options -> options.keyShift);
		check(playerY(server) < released - 0.7, where, "holding sneak should lower them down the wall, at " + playerY(server));
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);

		// Hook a tall wall's own face from the side and hold a strafe key: they swing back and forth along it.
		buildWallAndCliff(server, 14, 5, 22, -6);
		stand(context, server, new Vec3(8.5, Y, -3.5), -20, -57);
		cast(context);
		Vec3 face = anchor(server);
		check(face != null && Math.abs(face.x - 10) < 0.2, where, "the hook should stick to the wall's face, at " + face);
		context.runOnClient(client -> {
			client.player.setYRot(-90);
			client.player.setXRot(0);
		});
		context.getInput().holdKeyFor(options -> options.keyJump, 8);
		context.getInput().holdKey(options -> options.keyRight);
		context.waitTicks(30);
		double nearest = Double.MAX_VALUE;
		double furthestOut = -Double.MAX_VALUE;
		for (int i = 0; i < 80; i++) {
			context.waitTick();
			double out = position(server).z - face.z;
			nearest = Math.min(nearest, out);
			furthestOut = Math.max(furthestOut, out);
		}
		context.getInput().releaseKey(options -> options.keyRight);
		check(furthestOut - nearest > 1.5, where, "they should swing along the wall, not hang between " + nearest + " and " + furthestOut + " beside the hook");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);

		buildWallAndCliff(server, 4, 5, 22, -1);
		climbPast(context, server, where, new Vec3(5.5, Y, 0.5), -93, -42, true);
		climbPast(context, server, where, new Vec3(5.5, Y, 0.5), -96, -42, true);
		// Through a cobweb on the way to the hook.
		buildWallAndCliff(server, 0, 1, 22, -6);
		server.runOnServer(s -> s.overworld().setBlockAndUpdate(new BlockPos(10, Y + 1, 0), Blocks.COBWEB.defaultBlockState()));
		climbPast(context, server, where, new Vec3(5.5, Y, 0.5), -90, -45, true);
		// And straight up through one, where a cobweb slows a move the most. Let go of jump in it, they hang there.
		server.runOnServer(s -> s.overworld().setBlockAndUpdate(new BlockPos(5, Y + 12, 0), Blocks.STONE.defaultBlockState()));
		stand(context, server, new Vec3(5.5, Y, 0.5), -90, -90);
		cast(context);
		check(anchor(server) != null, where, "the hook should stick overhead");
		// Not before the cast: it would catch the hook.
		server.runOnServer(s -> s.overworld().setBlockAndUpdate(new BlockPos(5, Y + 3, 0), Blocks.COBWEB.defaultBlockState()));
		context.getInput().holdKey(options -> options.keyJump);
		for (int i = 0; i < 40 && playerY(server) < Y + 2; i++) {
			context.waitTick();
		}
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(5);
		double caught = playerY(server);
		context.waitTicks(100);
		check(caught > Y + 1.9 && Math.abs(playerY(server) - caught) < 0.05, where, "the rope should hold them in the cobweb at " + caught + ", not at " + playerY(server));
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(20);
		context.getInput().releaseKey(options -> options.keyJump);
		check(playerY(server) > Y + 4, where, "holding jump should get them up through the cobweb, not to " + playerY(server));
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);

		clifftop(context, server, where);
	}

	/** A flat clifftop, with the hook well back from its edge. */
	private static void clifftop(ClientGameTestContext context, TestServerContext server, String where) {
		buildWallAndCliff(server, CLIFF, 35, 40, -6);
		double top = Y + CLIFF;

		// Holding jump gets them on top. The line bends over the edge, and the client's copy of the hook hears of it.
		castOntoCliff(context, server, where);
		check(context.computeOnClient(client -> client.player.fishing.getEntityData().getNonDefaultValues().stream()
			.anyMatch(value -> value.value() instanceof List<?> corners && corners.size() == 1)), where, "the client should hear where the line bends");
		context.takeScreenshot(where + "-grapple-cliff-line");
		context.getInput().holdKey(options -> options.keyJump);
		for (int i = 0; i < 100 && !(onGround(server) && playerY(server) > top - 0.01); i++) {
			context.waitTick();
		}
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(20);
		checkOnCliff(server, where, "holding jump");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);

		// Winching partway and letting go, then a fresh jump near the edge.
		castOntoCliff(context, server, where);
		context.getInput().holdKey(options -> options.keyJump);
		for (int i = 0; i < 100 && playerY(server) < top - 3.6; i++) {
			context.waitTick();
		}
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(20);
		check(playerY(server) < top - 2 && !onGround(server), where, "they should hang under the edge, not at " + position(server));
		checkLineDrawnOverEdge(context, server, where);
		// A tap, too short for the winch to take them near enough for a held jump's hop.
		context.getInput().holdKeyFor(options -> options.keyJump, 1);
		context.waitTicks(40);
		checkOnCliff(server, where, "a fresh jump");
		// Walking back off the edge, the line bends over it again with the slack it had, and catches them below it.
		context.runOnClient(client -> client.player.setYRot(-90));
		context.getInput().holdKey(options -> options.keyDown);
		for (int i = 0; i < 60 && position(server).x > 9.5; i++) {
			context.waitTick();
		}
		context.getInput().releaseKey(options -> options.keyDown);
		context.waitTicks(40);
		check(!onGround(server) && playerY(server) > Y + 0.5, where, "walking off the edge, the rope should catch them, not let them to " + position(server));
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);

		// With the top row jutting out, they're winched round its underside first, even while pushing in under it.
		server.runOnServer(s -> {
			for (int z = -6; z <= 6; z++) {
				s.overworld().setBlockAndUpdate(new BlockPos(9, Y + CLIFF - 1, z), Blocks.STONE_BRICKS.defaultBlockState());
			}
		});
		stand(context, server, new Vec3(5.5, Y, 0.5), -90, -60);
		cast(context);
		context.waitTicks(20);
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keyJump);
		for (int i = 0; i < 160 && !(onGround(server) && playerY(server) > top - 0.01); i++) {
			context.waitTick();
		}
		context.getInput().releaseKey(options -> options.keyJump);
		context.getInput().releaseKey(options -> options.keyUp);
		context.waitTicks(20);
		Vec3 up = position(server);
		check(up.x > 9 && Math.abs(up.y - top) < 0.01 && onGround(server), where, "holding jump should get them round the jut onto the top, not to " + up);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);

		// A cliff in two steps: the same press of jump takes them up both.
		server.runOnServer(s -> {
			for (BlockPos pos : BlockPos.betweenClosed(9, Y, -6, 12, Y + CLIFF - 1, 6)) {
				boolean step = pos.getX() >= 10 && pos.getY() < Y + CLIFF / 2;
				s.overworld().setBlockAndUpdate(pos, (step ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
			}
		});
		stand(context, server, new Vec3(5.5, Y, 0.5), -90, -60);
		cast(context);
		context.waitTicks(20);
		context.getInput().holdKey(options -> options.keyJump);
		for (int i = 0; i < 160 && !(onGround(server) && playerY(server) > top - 0.01); i++) {
			context.waitTick();
		}
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(20);
		check(Math.abs(playerY(server) - top) < 0.01 && onGround(server), where, "one press of jump should get them up both steps, not to " + position(server));
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
		buildWallAndCliff(server, CLIFF, 35, 40, -6);

		// A low clifftop, where they swing in at the edge from the side.
		buildWallAndCliff(server, 3, 35, 40, -6);
		holdJumpUp(context, server, where, "a low clifftop", new Vec3(7.5, Y, 0.5), -62, 3, 14);
		holdJumpUp(context, server, where, "a low clifftop, from further off", new Vec3(6.5, Y, 0.5), -62, 3, 14);

		// The ground rising one more block, right at the edge and further in: jump gets them up that as well.
		for (int in : new int[] {1, 3}) {
			buildWallAndCliff(server, 3, 35, 40, -6);
			server.runOnServer(s -> {
				for (BlockPos pos : BlockPos.betweenClosed(10 + in, Y + 3, -6, 44, Y + 3, 6)) {
					s.overworld().setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState());
				}
			});
			holdJumpUp(context, server, where, "a clifftop with a step " + in + " blocks in", new Vec3(7.5, Y, 0.5), -62, 4, 14);
		}

		// The top row jutting out two blocks. Swinging in under it, they mustn't hop until their head is clear.
		buildWallAndCliff(server, 5, 35, 40, -6);
		server.runOnServer(s -> {
			for (BlockPos pos : BlockPos.betweenClosed(8, Y + 4, -6, 9, Y + 4, 6)) {
				s.overworld().setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState());
			}
		});
		holdJumpUp(context, server, where, "a deep overhang", new Vec3(4, Y, 0.5), -54, 5, 14);

		// A thin wall with the hook on the ground close behind it. On top, a held jump mustn't hop them back off it.
		buildWallAndCliff(server, 5, 2, 40, -6);
		stand(context, server, new Vec3(6.5, Y, 0.5), -90, -80);
		context.getInput().holdKeyFor(options -> options.keyUse, 6);
		context.waitTicks(45);
		Vec3 behind = anchor(server);
		check(behind != null && behind.x > 12 && behind.y < Y + 4, where, "the hook should be down behind the thin wall, at " + behind);
		context.getInput().holdKey(options -> options.keyJump);
		for (int i = 0; i < 100 && !(onGround(server) && playerY(server) > Y + 4.99); i++) {
			context.waitTick();
		}
		check(playerY(server) > Y + 4.99, where, "holding jump should get them up the thin wall, not to " + position(server));
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(15);
		context.getInput().holdKey(options -> options.keyUp);
		for (int i = 0; i < 20 && position(server).x < 11; i++) {
			context.waitTick();
		}
		context.getInput().releaseKey(options -> options.keyUp);
		context.waitTicks(5);
		context.getInput().holdKey(options -> options.keyJump);
		for (int i = 0; i < 60; i++) {
			context.waitTick();
			Vec3 at = position(server);
			check(at.x > 10.5 && at.y > Y + 4.9, where, "holding jump near the far edge shouldn't throw them back off the thin wall, to " + at);
		}
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(15);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);

		// An opening two blocks high in a cliff's face, with the hook inside.
		buildWallAndCliff(server, 14, 35, 40, -6);
		server.runOnServer(s -> {
			for (BlockPos pos : BlockPos.betweenClosed(10, Y + 5, -2, 18, Y + 6, 2)) {
				s.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
			}
		});
		holdJumpUp(context, server, where, "an opening two blocks high", new Vec3(5.5, Y, 0.5), -46, 5, 10.1);
		buildWallAndCliff(server, CLIFF, 35, 40, -6);

		// A fence round the top is more than a hop clears. Held jump tries once, then leaves them hanging still.
		server.runOnServer(s -> {
			for (int z = -6; z <= 6; z++) {
				s.overworld().setBlockAndUpdate(new BlockPos(9, Y + CLIFF - 1, z), Blocks.AIR.defaultBlockState());
				s.overworld().setBlockAndUpdate(new BlockPos(10, Y + CLIFF - 1, z), Blocks.OAK_FENCE.defaultBlockState());
			}
		});
		stand(context, server, new Vec3(5.5, Y, 0.5), -90, -60);
		cast(context);
		context.waitTicks(20);
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(100);
		double low = playerY(server);
		double high = low;
		for (int i = 0; i < 60; i++) {
			context.waitTick();
			low = Math.min(low, playerY(server));
			high = Math.max(high, playerY(server));
		}
		context.getInput().releaseKey(options -> options.keyJump);
		check(high - low < 0.5, where, "held jump shouldn't leave them bobbing under a fence, between " + low + " and " + high);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
	}

	/** Casts, and holds one press of jump until the player stands {@code height} up, with the hook past {@code past}. */
	private static void holdJumpUp(ClientGameTestContext context, TestServerContext server, String where, String what, Vec3 from, float pitch, int height, double past) {
		stand(context, server, from, -90, pitch);
		cast(context);
		// The steeper casts are in the air for longer.
		for (int i = 0; i < 60 && anchor(server) == null; i++) {
			context.waitTick();
		}
		context.waitTicks(3);
		Vec3 hook = anchor(server);
		check(hook != null && hook.x > past && hook.y > Y + height, where, "the hook should stick past the edge of " + what + ", at " + hook);
		context.getInput().holdKey(options -> options.keyJump);
		for (int i = 0; i < 100 && !(onGround(server) && playerY(server) > Y + height - 0.01); i++) {
			context.waitTick();
		}
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(20);
		check(Math.abs(playerY(server) - Y - height) < 0.01 && onGround(server), where, "holding jump should get them up " + what + ", not to " + position(server));
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
	}

	/**
	 * Seen from the side, the line goes up to the edge and back along the top to the hook, against the sky. Drawn straight
	 * from hand to hook, it would be inside the cliff.
	 */
	private static void checkLineDrawnOverEdge(ClientGameTestContext context, TestServerContext server, String where) {
		server.runCommand("summon armor_stand 9.0 " + (Y + CLIFF + 0.15) + " -8.0 {Marker:1b,Invisible:1b,NoGravity:1b}");
		context.waitTicks(5);
		context.runOnClient(client -> {
			// Turned along the wall, so the rod's tip isn't inside it.
			client.player.setYRot(0);
			for (Entity entity : client.level.entitiesForRendering()) {
				if (entity instanceof ArmorStand) {
					client.setCameraEntity(entity);
				}
			}
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		});
		context.waitTicks(10);
		Pixels side = Pixels.shoot(context, where + "-grapple-cliff-line");
		Pixels.Colour black = (r, g, b) -> r < 60 && g < 60 && b < 60;
		int along = side.count(side.width() * 30 / 100, side.height() * 46 / 100, side.width() * 45 / 100, side.height() * 51 / 100, black);
		int down = side.count(side.width() * 46 / 100, side.height() * 54 / 100, side.width() * 50 / 100, side.height() * 60 / 100, black);
		context.runOnClient(client -> {
			client.setCameraEntity(client.player);
			client.options.setCameraType(CameraType.FIRST_PERSON);
		});
		server.runCommand("kill @e[type=armor_stand]");
		check(along > 100 && down > 40, where,
			"the line should be drawn up to the cliff's edge and along its top, dark pixels along it " + along + ", below it " + down);
	}

	private static void castOntoCliff(ClientGameTestContext context, TestServerContext server, String where) {
		stand(context, server, new Vec3(5.5, Y, 0.5), -90, -52);
		cast(context);
		context.waitTicks(20);
		Vec3 back = anchor(server);
		check(back != null && back.x > 18 && back.y > Y + CLIFF && back.y < Y + CLIFF + 0.3, where, "the hook should be well back on the cliff's top, at " + back);
	}

	private static void checkOnCliff(TestServerContext server, String where, String how) {
		Vec3 at = position(server);
		// Near the edge: the line coming off it mustn't drag them toward the hook.
		check(anchor(server) != null && at.x > 10 && at.x < 14 && Math.abs(at.y - (Y + CLIFF)) < 0.01 && onGround(server), where, how + " should put them on top of the cliff, not at " + at);
	}

	/** Casts at the cliff of {@link #buildWallAndCliff} and holds jump until the player is past the wall. */
	private static void climbPast(ClientGameTestContext context, TestServerContext server, String where, Vec3 from, float yaw, float pitch, boolean forward) {
		String cast = "cast from " + from + " at " + yaw + ", " + pitch;
		stand(context, server, from, yaw, pitch);
		cast(context);
		context.waitTicks(20);
		Vec3 behind = anchor(server);
		check(behind != null && behind.x > 16, where, "the hook should stick to something behind the wall, at " + behind + ", " + cast);
		context.getInput().holdKey(options -> options.keyJump);
		if (forward) {
			context.getInput().holdKey(options -> options.keyUp);
		}
		double jolt = 0;
		Vec3 last = context.computeOnClient(client -> client.player.position());
		for (int i = 0; i < 160 && last.x < 16; i++) {
			context.waitTick();
			Vec3 now = context.computeOnClient(client -> client.player.position());
			jolt = Math.max(jolt, now.distanceTo(last));
			last = now;
		}
		context.getInput().releaseKey(options -> options.keyJump);
		if (forward) {
			context.getInput().releaseKey(options -> options.keyUp);
		}
		context.waitTicks(2);
		check(jolt < 2, where, "the rope shouldn't fling them: " + jolt + " blocks in a tick, " + cast);
		check(position(server).x > 15, where, "holding jump should get them past the wall, not to " + position(server) + ", " + cast);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
	}

	/** The rod's pixels on the right, above where its tip is at rest. */
	private static int rodPixelsUpRight(Pixels shot) {
		return shot.count(shot.width() * 6 / 10, shot.height() * 36 / 100, shot.width(), shot.height() * 48 / 100, NOT_SKY);
	}

	private static boolean onTheWall(Vec3 feet) {
		return feet.y >= Y + WALL - 0.01 && feet.y < Y + WALL + 0.01 && feet.x > 10;
	}

	private static void build(TestServerContext server) {
		server.runOnServer(s -> {
			ServerLevel level = s.overworld();
			for (int x = -16; x <= 44; x++) {
				for (int z = -6; z <= 6; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.STONE.defaultBlockState());
					for (int y = Y; y < Y + 10; y++) {
						boolean wall = x >= 10 && x <= 16;
						level.setBlockAndUpdate(new BlockPos(x, y, z), wall && y < Y + WALL ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState());
					}
				}
			}
			// A roof to swing from, from x 22 on.
			for (int x = 22; x <= 44; x++) {
				for (int z = -6; z <= 6; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y + ROOF, z), Blocks.NETHERRACK.defaultBlockState());
				}
			}
			// A pond behind the player for the fishing check.
			for (int x = -14; x <= -3; x++) {
				for (int z = -4; z <= 4; z++) {
					level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.WATER.defaultBlockState());
					level.setBlockAndUpdate(new BlockPos(x, Y - 2, z), Blocks.WATER.defaultBlockState());
					level.setBlockAndUpdate(new BlockPos(x, Y - 3, z), Blocks.STONE.defaultBlockState());
				}
			}
			ServerPlayer player = player(s.getPlayerList());
			ItemStack rod = new ItemStack(Items.FISHING_ROD);
			rod.enchant(s.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.GRAPPLE), 1);
			player.getInventory().clearContent();
			player.getInventory().setItem(0, rod);
			player.getInventory().setSelectedSlot(0);
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
		});
	}

	/** Clears the arena for a wall at x 10 and a cliff {@code gap} blocks behind its face. The wall ends at {@code end}. */
	private static void buildWallAndCliff(TestServerContext server, int height, int thick, int gap, int end) {
		server.runOnServer(s -> {
			for (BlockPos pos : BlockPos.betweenClosed(0, Y, -6, 44, Y + CEILING, 6)) {
				boolean wall = pos.getX() >= 10 && pos.getX() < 10 + thick && pos.getY() < Y + height && pos.getZ() >= end;
				boolean cliff = pos.getX() >= 10 + gap && pos.getY() < Y + 20;
				s.overworld().setBlockAndUpdate(pos, (wall || cliff ? Blocks.STONE_BRICKS : Blocks.AIR).defaultBlockState());
			}
		});
	}

	/** A full charge: holds use, lets go, and waits for the hook to get there. */
	private static void cast(ClientGameTestContext context) {
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(25);
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(20);
	}

	/** Puts the player on the ground at {@code at}, facing {@code yaw}, looking {@code pitch}. */
	private static void stand(ClientGameTestContext context, TestServerContext server, Vec3 at, float yaw, float pitch) {
		server.runOnServer(s -> {
			ServerPlayer player = player(s.getPlayerList());
			player.setHealth(player.getMaxHealth());
			player.connection.teleport(at.x, at.y, at.z, yaw, pitch);
		});
		context.waitTicks(15);
		context.runOnClient(client -> {
			client.player.setYRot(yaw);
			client.player.setXRot(pitch);
		});
		context.waitTicks(3);
	}

	private static ServerPlayer player(net.minecraft.server.players.PlayerList players) {
		return players.getPlayers().getFirst();
	}

	/** Where the player's hook is stuck, or null if it isn't. */
	private static Vec3 anchor(TestServerContext server) {
		return server.computeOnServer(s -> {
			GrappleRope rope = GrappleRope.holding(player(s.getPlayerList()).fishing);
			return rope == null ? null : rope.superawesomecraft$anchor();
		});
	}

	private static boolean hooked(TestServerContext server) {
		return server.computeOnServer(s -> player(s.getPlayerList()).fishing != null);
	}

	private static int rodWear(TestServerContext server) {
		return server.computeOnServer(s -> player(s.getPlayerList()).getMainHandItem().getDamageValue());
	}

	private static Vec3 position(TestServerContext server) {
		return server.computeOnServer(s -> player(s.getPlayerList()).position());
	}

	private static double playerY(TestServerContext server) {
		return position(server).y;
	}

	private static boolean onGround(TestServerContext server) {
		return server.computeOnServer(s -> player(s.getPlayerList()).onGround());
	}

	private static void check(boolean condition, String where, String message) {
		if (!condition) {
			throw new AssertionError(where + ": " + message);
		}
	}
}
