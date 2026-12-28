package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.enchanting.Grapple;
import com.superawesomestuff.craft.enchanting.GrappleRope;
import com.superawesomestuff.craft.fishing.RodCast;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Grapple rope on the rider's own client, which moves its player (docs/season-1/getting-around/README.md). Once the
 * hook sticks, the rope holds the player at its length: they swing like a pendulum (the movement keys pump the swing),
 * hold jump to winch in and hold sneak to let rope out. A fresh jump while hanging within a couple of blocks of the hook
 * hops them up and over the edge. Using the rod lets go (FishingRodCastMixin).
 */
public final class GrappleRopeClient {
	/** The hook the rope belongs to, and its current length. */
	private static @Nullable FishingHook hook;
	private static double length;
	private static boolean jumpHeld;
	/**
	 * Whether they were off the ground last tick. The rope runs after the player's movement, so on the tick they press
	 * jump on the ground they have already left it.
	 */
	private static boolean hanging;
	/** A hop over an edge in progress: the hook it's heading for, and how many ticks it has left to clear the edge. */
	private static @Nullable Vec3 hopTo;
	private static int hopTicks;

	private GrappleRopeClient() {
	}

	/** After the player's own movement each tick. */
	public static void tick(LocalPlayer player) {
		hopOver(player);
		FishingHook current = player.fishing;
		GrappleRope rope = GrappleRope.holding(current);
		if (rope == null) {
			hook = null;
			return;
		}
		boolean jump = player.input.keyPresses.jump();
		Vec3 anchor = rope.superawesomecraft$anchor();
		if (hook != current) {
			hook = current;
			length = hold(player).distanceTo(anchor);
			jumpHeld = jump;
			hanging = !player.onGround();
		}
		if (jump && !jumpHeld && hanging && hold(player).distanceTo(anchor) <= Grapple.HOP_REACH) {
			player.setDeltaMovement(Grapple.hop(player.position(), anchor, player.getDeltaMovement()));
			hopTo = anchor;
			hopTicks = 20;
			rope.superawesomecraft$letGo();
			ClientPlayNetworking.send(Grapple.LetGo.INSTANCE);
			hook = null;
			return;
		}
		jumpHeld = jump;
		int level = rope.superawesomecraft$grappleLevel();
		double winch = Grapple.WINCH[level];
		if (jump) {
			// From where they are, so slack doesn't have to be reeled in before the rope lifts them.
			length = Math.max(Grapple.MIN_LENGTH, Math.min(length, hold(player).distanceTo(anchor)) - winch);
		} else if (player.input.keyPresses.shift()) {
			// A hook that stuck further away than the level's reach (cast downhill) keeps the length it has.
			length = Math.max(length, Math.min(RodCast.maxReach(level), length + winch));
		}
		hanging = !player.onGround();
		Vec3 velocity = player.getDeltaMovement();
		if (hanging) {
			// Swing: less drag than vanilla's air, and the movement keys pump it.
			double keep = Grapple.SWING_DRAG / 0.91;
			player.setDeltaMovement(velocity.x * keep, velocity.y, velocity.z * keep);
			player.moveRelative(Grapple.PUMP, new Vec3(player.xxa, 0, player.zza));
			velocity = player.getDeltaMovement();
		}
		Grapple.Step step = Grapple.rope(hold(player), velocity, anchor, length);
		if (step.correction().lengthSqr() > 0) {
			player.move(MoverType.SELF, step.correction());
		}
		player.setDeltaMovement(step.velocity());
		player.resetFallDistance();
	}

	/**
	 * Once a hop has lifted the player's feet over the top of the hooked block, nudge them onto it. (Pushing toward the
	 * wall any earlier is lost: they're pressed against it, so the collision cancels it.)
	 */
	private static void hopOver(LocalPlayer player) {
		if (hopTo == null) {
			return;
		}
		if (--hopTicks < 0 || player.onGround()) {
			hopTo = null;
			return;
		}
		if (player.getY() >= Math.floor(hopTo.y) + 1 - 0.05) {
			Vec3 flat = new Vec3(hopTo.x - player.getX(), 0, hopTo.z - player.getZ());
			if (flat.lengthSqr() > 1e-6) {
				Vec3 push = flat.normalize().scale(Grapple.HOP_TOWARD);
				player.setDeltaMovement(push.x, player.getDeltaMovement().y, push.z);
			}
			hopTo = null;
		}
	}

	private static Vec3 hold(LocalPlayer player) {
		return player.position().add(0, Grapple.HOLD_HEIGHT, 0);
	}
}
