package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.enchanting.Grapple;
import com.superawesomestuff.craft.enchanting.GrappleRope;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Grapple rope on the rider's own client, which moves its player
 * (docs/season-1/getting-around/README.md#grapple-fishing-rod-enchantment). Once the hook sticks, the rope holds the
 * player at its length: they swing like a pendulum (the movement keys pump the swing), hold use to winch in, hold sneak
 * to let rope out, and jump to let go (the server drops the hook on the same jump).
 */
public final class GrappleRopeClient {
	/** The hook the rope belongs to, and its current length. */
	private static @Nullable FishingHook hook;
	private static double length;
	/** A hook let go of with a jump, so it isn't grabbed again before the server removes it. */
	private static @Nullable FishingHook released;
	private static boolean jumpHeld = true;

	private GrappleRopeClient() {
	}

	/** After the player's own movement each tick. */
	public static void tick(LocalPlayer player) {
		FishingHook current = player.fishing;
		GrappleRope rope = GrappleRope.holding(current);
		if (rope == null || current == released) {
			hook = null;
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		boolean jump = player.input.keyPresses.jump() || minecraft.options.keyJump.isDown();
		Vec3 anchor = current.position();
		if (hook != current) {
			hook = current;
			length = hold(player).distanceTo(anchor);
			jumpHeld = jump;
		}
		if (jump && !jumpHeld) {
			released = current;
			hook = null;
			ClientPlayNetworking.send(Grapple.LetGo.INSTANCE);
			return;
		}
		jumpHeld = jump;
		int level = Grapple.clampLevel(rope.superawesomecraft$grappleLevel());
		double winch = Grapple.WINCH[level];
		if (minecraft.options.keyUse.isDown()) {
			length = Math.max(Grapple.MIN_LENGTH, length - winch);
		} else if (minecraft.options.keyShift.isDown()) {
			length = Math.min(Grapple.RANGE[level], length + winch);
		}
		boolean hanging = !player.onGround();
		Vec3 velocity = player.getDeltaMovement();
		if (hanging) {
			// Swing: less drag than vanilla's air, and the movement keys pump it.
			double keep = Grapple.SWING_DRAG / 0.91;
			velocity = new Vec3(velocity.x * keep, velocity.y, velocity.z * keep);
			player.setDeltaMovement(velocity);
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

	private static Vec3 hold(LocalPlayer player) {
		return player.position().add(0, Grapple.HOLD_HEIGHT, 0);
	}
}
