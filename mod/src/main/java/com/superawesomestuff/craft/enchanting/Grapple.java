package com.superawesomestuff.craft.enchanting;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.fishing.RodCast;
import java.util.List;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Grapple, on fishing rods (docs/season-1/getting-around/README.md): a rope. The hook sticks to the first block it
 * touches, and the rope then holds the player at its length like a pendulum: they swing, hold jump to winch in, hold
 * sneak to let rope out, and use the rod to let go (close to the hook, a fresh jump while hanging hops up over the edge,
 * still on the rope). Once a rope has held them, the next has to wait until they're grounded, so ropes can't be chained.
 * In water it fishes as normal. The line bends round block corners ({@link GrappleLine}), and the rope pulls toward the
 * last one. The hook's side is in {@code GrappleHookMixin}; the rope's physics run on the rider's
 * client ({@code GrappleRopeClient}), since the client moves its own player.
 */
public final class Grapple {
	/** How fast the winch reels in or lets out, by level, in blocks a tick (4 and 6 blocks a second). */
	public static final double[] WINCH = {0, 0.2, 0.3};
	/** The shortest the rope gets. */
	public static final double MIN_LENGTH = 1.5;
	/** Where the rope holds the player: about their hands, above their feet. */
	public static final double HOLD_HEIGHT = 1.2;
	/** Swing push from the movement keys while hanging, on top of vanilla's air control. */
	public static final float PUMP = 0.03F;
	/** Air drag while swinging, in place of vanilla's 0.91, so a swing carries. */
	public static final double SWING_DRAG = 0.98;
	/** Within this far of the hook, or of a top edge the line bends over, a jump while hanging is a hop up and over. */
	public static final double HOP_REACH = 2.5;
	/** The hop's push toward the hook, in blocks a tick. */
	public static final double HOP_TOWARD = 0.25;
	/** The rope's length from a hop on: room to land on top and jump there, and where a missed hop is caught. */
	public static final double HOP_SLACK = 3.75;
	/** The furthest the rope moves a player in one tick. The server refuses moves past about 10 blocks. */
	public static final double MAX_PULL = 1;
	/** The same in a cobweb. The server slows a move there to a quarter, and refuses one that differs too much. */
	public static final double WEB_PULL = 0.2;
	/** The winch and the swing need the hook at least this far above the player's feet. */
	public static final double ABOVE_FEET = 0.5;

	/** The line's corners, as entity data on the hook. */
	public static final EntityDataSerializer<List<Vec3>> CORNERS = EntityDataSerializer.forValueType(Vec3.STREAM_CODEC.apply(ByteBufCodecs.list()));

	private Grapple() {
	}

	public static void init() {
		FabricEntityDataRegistry.register(SuperAwesomeCraft.id("grapple_corners"), CORNERS);
	}

	/**
	 * Whether they're standing on something, or as good as: what lets them cast a Grapple rod again
	 * after a rope has held them. Gliding isn't.
	 */
	public static boolean grounded(Player player) {
		return player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger() || player.getAbilities().flying;
	}

	/** The Grapple level of a rod, or 0. */
	public static int level(HolderLookup.Provider registries, ItemStack rod) {
		return Math.min(ModEnchantments.level(registries, rod, ModEnchantments.GRAPPLE), RodCast.maxLevel());
	}

	/**
	 * The hop over an edge: a jump while hanging close to it. Just enough upward speed to lift the player's feet over
	 * {@code top}; the client nudges them onto it once they're above it.
	 */
	public static Vec3 hop(Vec3 feet, double top, Vec3 velocity) {
		double rise = Math.max(top + 0.15 - feet.y, 0.5);
		double up = Math.sqrt(2 * 0.08 * rise) * 1.12;
		return new Vec3(velocity.x * 0.3, up, velocity.z * 0.3);
	}

	/**
	 * One tick of the rope: if the hold point is further from the anchor than the rope is long, how far to move the
	 * player back in (toward the anchor), and their velocity with the outward part removed so they swing around it.
	 */
	public record Step(Vec3 correction, Vec3 velocity) {
	}

	public static Step rope(Vec3 hold, Vec3 velocity, Vec3 anchor, double length) {
		Vec3 out = hold.subtract(anchor);
		double distance = out.length();
		if (distance <= length || distance < 1e-6) {
			return new Step(Vec3.ZERO, velocity);
		}
		Vec3 dir = out.scale(1 / distance);
		Vec3 correction = dir.scale(length - distance);
		double outward = velocity.dot(dir);
		Vec3 swung = outward > 0 ? velocity.subtract(dir.scale(outward)) : velocity;
		return new Step(correction, swung);
	}
}
