package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.enchanting.Grapple;
import com.superawesomestuff.craft.enchanting.GrappleLine;
import com.superawesomestuff.craft.enchanting.GrappleRope;
import com.superawesomestuff.craft.fishing.RodCast;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Grapple rope on the rider's own client, which moves its player (docs/season-1/getting-around/README.md). Once the
 * hook sticks, the rope holds the player at its length: they swing like a pendulum (the movement keys pump the swing),
 * hold jump to winch in and hold sneak to let rope out. A fresh jump while hanging within a couple of blocks of the hook
 * hops them up and over the edge, still on the rope. With the hook no longer above them, jump is a plain jump. Using the
 * rod lets go (FishingRodCastMixin).
 *
 * <p>The line bends round block corners ({@link GrappleLine}). The rope holds them from its last bend, or from the hook
 * without one: the pivot. Its length is the line's from there to their hands. A pivot on a top edge hops like the hook,
 * and jump held all the way up to it hops too, as it does at a step the rope can't lift them over ({@link GrappleHop}). If
 * that misses, it takes a new press to try again.
 */
public final class GrappleRopeClient {
	private static final double PULL_STEP = 0.5;

	/** The hook the rope belongs to, and its current length. */
	private static @Nullable FishingHook hook;
	private static double length;
	/** Where the rope held them from last tick. */
	private static Vec3 pivot = Vec3.ZERO;
	private static boolean jumpHeld;
	/**
	 * Whether they were off the ground last tick. The rope runs after the player's movement, so on the tick they press
	 * jump on the ground they have already left it.
	 */
	private static boolean hanging;
	/** Ticks left for a hop to land, 0 without one. Until then the rope neither winches nor pulls. */
	private static int hopTicks;
	/** The last hop over an edge or up a step. Null after one at the hook. */
	private static @Nullable GrappleHop hop;
	/** For a hop at the hook: the height to get their feet over, and the way in once they are. Null after that push. */
	private static double hookTop;
	private static @Nullable Vec3 hookIn;
	/** Whether this press of jump has hopped and not landed. Holding it on mustn't try again, or a miss would leave them bobbing. */
	private static boolean pressHopped;

	private GrappleRopeClient() {
	}

	/** After the player's own movement each tick. */
	public static void tick(LocalPlayer player) {
		FishingHook current = player.fishing;
		GrappleRope rope = GrappleRope.holding(current);
		if (rope == null) {
			hook = null;
			return;
		}
		// Before the check for a mount: the line follows them there too.
		GrappleLine line = rope.superawesomecraft$moveLine(hold(player));
		if (player.isPassenger()) {
			// A mount decides where its rider is, so the rope rests, and starts at the length it then has once they get off.
			hook = null;
			return;
		}
		boolean jump = player.input.keyPresses.jump();
		GrappleLine.Bend bend = line.last();
		Vec3 anchor = bend == null ? line.hook() : bend.pull();
		boolean lip = bend != null && bend.lip();
		// Round any other corner, the winch takes the body right up to it.
		double shortest = bend == null || lip ? Grapple.MIN_LENGTH : 0;
		if (hook != current) {
			hook = current;
			length = hold(player).distanceTo(anchor);
			jumpHeld = jump;
			hanging = !player.onGround();
			hopTicks = 0;
			pressHopped = false;
		} else if (!anchor.equals(pivot)) {
			// The line bent or came off a corner: the slack stays what it was.
			length = Math.max(shortest, length + hold(player).distanceTo(anchor) - hold(player).distanceTo(pivot));
		}
		pivot = anchor;
		if (!jump && jumpHeld) {
			// A winch held against a wall shortens the rope past where they could follow. Stop where they are.
			length = Math.max(length, hold(player).distanceTo(anchor));
		}
		boolean above = anchor.y >= player.getY() + Grapple.ABOVE_FEET;
		pressHopped &= jump && jumpHeld;
		if (player.onGround() && (hop == null ? player.getY() > hookTop - 0.05 : hop.landed(player))) {
			// It got them up, so the same press may take them over the next edge.
			pressHopped = false;
		}
		if (hopTicks > 0) {
			hopTicks = player.onGround() ? 0 : hopTicks - 1;
		} else if (jump && hanging && above && !player.onGround() && !pressHopped) {
			startHop(player, anchor, lip ? bend : null, !jumpHeld && bend == null);
		}
		if (hopTicks > 0) {
			hopOver(player);
		}
		jumpHeld = jump;
		boolean hopping = hopTicks > 0;
		int level = rope.superawesomecraft$grappleLevel();
		double winch = Grapple.WINCH[level];
		if (jump && above && !hopping) {
			// From where they are, so slack doesn't have to be reeled in before the rope lifts them.
			length = Math.max(shortest, Math.min(length, hold(player).distanceTo(anchor)) - winch);
		} else if (player.input.keyPresses.shift() && !hopping) {
			// A hook that stuck further away than the level's reach (cast downhill) keeps the length it has.
			length = Math.max(length, Math.min(RodCast.maxReach(level) - line.wrapped(), length + winch));
		}
		hanging = !player.onGround();
		Vec3 velocity = player.getDeltaMovement();
		if (!Grapple.grounded(player) && above && !hopping) {
			// Swing: less drag than vanilla's air, and the movement keys pump it. Water has a drag of its own.
			double keep = Grapple.SWING_DRAG / 0.91;
			player.setDeltaMovement(velocity.x * keep, velocity.y, velocity.z * keep);
			player.moveRelative(Grapple.PUMP, new Vec3(player.xxa, 0, player.zza));
			velocity = player.getDeltaMovement();
		}
		Grapple.Step step = Grapple.rope(hold(player), velocity, anchor, length);
		velocity = step.velocity();
		if (step.correction().lengthSqr() > 0) {
			if (inWeb(player, player.oldPosition()) || inWeb(player, player.position())) {
				// WEB_PULL slows them instead: a cobweb's own slowdown all but stops a move up or down.
				player.makeStuckInBlock(Blocks.COBWEB.defaultBlockState(), Vec3.ZERO);
			}
			pull(player, anchor, step.correction().length());
			velocity = heldByWall(player, anchor, velocity);
			boolean web = inWeb(player, player.oldPosition()) || inWeb(player, player.position());
			if (web) {
				Vec3 whole = player.position().subtract(player.oldPosition());
				player.setPos(player.oldPosition());
				player.move(MoverType.SELF, whole.length() > Grapple.WEB_PULL ? whole.normalize().scale(Grapple.WEB_PULL) : whole);
				velocity = Vec3.ZERO;
				length = Math.max(length, hold(player).distanceTo(anchor));
			} else {
				moveInOneGo(player);
			}
		} else if (player.horizontalCollision && !inWeb(player, player.oldPosition()) && !inWeb(player, player.position())) {
			moveInOneGo(player);
		}
		player.setDeltaMovement(velocity);
		player.resetFallDistance();
	}

	/**
	 * Moves the player in toward the hook by {@code excess}, in short steps so they slide along what's in the way. A
	 * winch held against a wall shortens the rope far past where the player can follow. When they come free, they're
	 * pulled only {@link Grapple#MAX_PULL}, and the rope is as long as that leaves it.
	 */
	private static void pull(LocalPlayer player, Vec3 anchor, double excess) {
		double moved = 0;
		for (double left = excess; left > 1e-6; left -= PULL_STEP) {
			Vec3 from = player.position();
			Vec3 in = anchor.subtract(hold(player)).normalize();
			player.move(MoverType.SELF, in.scale(Math.min(Math.min(left, PULL_STEP), Grapple.MAX_PULL - moved)));
			double gone = player.position().distanceTo(from);
			moved += gone;
			if (moved > Grapple.MAX_PULL - 1e-6) {
				length = Math.max(length, hold(player).distanceTo(anchor));
				return;
			}
			if (gone < 1e-6) {
				return;
			}
		}
	}

	/**
	 * Their velocity without the part that the rope and a wall it presses them against block together: along the rope,
	 * less the way into the wall. With the hook behind the wall that is their fall, which the rope alone pulls too level
	 * to stop. With the hook in the wall's face it is the rope's own direction, so they still swing along the wall.
	 */
	private static Vec3 heldByWall(LocalPlayer player, Vec3 anchor, Vec3 velocity) {
		Vec3 in = anchor.subtract(hold(player));
		if (in.y < 0 && velocity.y > 0) {
			// A jump up a step, with the hook lower than their hands: that's no fall to stop.
			return velocity;
		}
		boolean wallX = blocked(player, Math.signum(in.x) * 0.01, 0);
		boolean wallZ = blocked(player, 0, Math.signum(in.z) * 0.01);
		if (!wallX && !wallZ) {
			return velocity;
		}
		Vec3 out = new Vec3(wallX ? 0 : -in.x, -in.y, wallZ ? 0 : -in.z).normalize();
		return velocity.subtract(out.scale(Math.max(0, velocity.dot(out))));
	}

	private static boolean blocked(LocalPlayer player, double x, double z) {
		return !player.level().noCollision(player, player.getBoundingBox().move(x, 0, z));
	}

	private static boolean inWeb(LocalPlayer player, Vec3 at) {
		return player.level().getBlockStates(player.getBoundingBox().move(at.subtract(player.position()))).anyMatch(state -> state.is(Blocks.COBWEB));
	}

	/**
	 * Makes this tick's whole movement again as one move. That is how the server replays it, and it puts back a player
	 * who slid along a wall and round its corner in one tick, which a single move can't do. A move that a wall cut short
	 * can still come out different the second time, because the longer way goes first. So it's made again until it doesn't.
	 */
	private static void moveInOneGo(LocalPlayer player) {
		Vec3 end = player.position();
		boolean onGround = player.onGround();
		boolean landed = false;
		Vec3 whole = end.subtract(player.oldPosition());
		for (int i = 0; i < 4; i++) {
			player.setPos(player.oldPosition());
			player.move(MoverType.SELF, whole);
			landed |= player.onGround();
			Vec3 made = player.position().subtract(player.oldPosition());
			if (made.distanceToSqr(whole) < 1e-10) {
				break;
			}
			whole = made;
		}
		player.setOnGround(landed || onGround && player.position().distanceToSqr(end) < 1e-10);
	}

	/** Starts a hop, if there's an edge to hop over: the {@code lip} they hang from, a step in the rope's way, or the hook's. */
	private static void startHop(LocalPlayer player, Vec3 anchor, GrappleLine.@Nullable Bend lip, boolean atHook) {
		double distance = hold(player).distanceTo(anchor);
		GrappleHop next = null;
		if (lip != null && distance <= (jumpHeld ? Grapple.MIN_LENGTH + 0.25 : Grapple.HOP_REACH)) {
			next = GrappleHop.over(player, lip);
			if (next == null && !jumpHeld) {
				next = GrappleHop.anyway(player, lip);
			}
		}
		if (next == null) {
			next = GrappleHop.up(player, anchor);
		}
		if (next == null) {
			if (!atHook || distance > Grapple.HOP_REACH) {
				return;
			}
			hookTop = Math.floor(anchor.y) + 1;
			hookIn = new Vec3(anchor.x - player.getX(), 0, anchor.z - player.getZ()).normalize();
			player.setDeltaMovement(Grapple.hop(player.position(), hookTop, player.getDeltaMovement()));
		}
		hop = next;
		hopTicks = GrappleHop.TICKS;
		pressHopped = true;
		length = Math.max(Math.max(length, Grapple.HOP_SLACK), distance + 0.5);
	}

	/** Steers a hop onto the edge. At the hook they hang against the wall already, so that one is only a push at the top. */
	private static void hopOver(LocalPlayer player) {
		if (hop != null) {
			if (hop.steer(player)) {
				hopTicks = GrappleHop.TICKS;
			}
		} else if (hookIn != null && player.getY() >= hookTop - 0.05) {
			if (hookIn.lengthSqr() > 0) {
				player.setDeltaMovement(hookIn.x * Grapple.HOP_TOWARD, player.getDeltaMovement().y, hookIn.z * Grapple.HOP_TOWARD);
			}
			hookIn = null;
		}
	}

	private static Vec3 hold(LocalPlayer player) {
		return player.position().add(0, Grapple.HOLD_HEIGHT, 0);
	}
}
