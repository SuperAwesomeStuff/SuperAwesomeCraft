package com.superawesomestuff.craft.enchanting;

import java.util.List;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What a fishing hook knows about its Grapple rope. Every {@link FishingHook} implements it (see GrappleHookMixin). */
public interface GrappleRope {
	/** The Grapple level of the rod that cast it, 0 for a plain rod. Synced to clients. */
	int superawesomecraft$grappleLevel();

	/** Set by the rod as it casts, before the hook joins the level. */
	void superawesomecraft$setGrappleLevel(int level);

	/** Whether the hook has stuck to a block, so the rope holds. Synced to clients. */
	boolean superawesomecraft$anchored();

	/** Where the hook stuck (synced), valid once {@link #superawesomecraft$anchored()}. */
	Vec3 superawesomecraft$anchor();

	/** Where the line bends on its way to the player, from the hook's end. Synced to clients. */
	List<Vec3> superawesomecraft$corners();

	/**
	 * Moves the line's end to {@code hold}, shaping the line first if this side hasn't. Valid once
	 * {@link #superawesomecraft$anchored()}. The server moves it for everyone to see, and the rider's client for its
	 * physics, each once a tick.
	 */
	GrappleLine superawesomecraft$moveLine(Vec3 hold);

	/**
	 * Lets go of the rope. The server takes the hook back and wears the rod by 1. A client stops holding on at once,
	 * without waiting to hear the hook is gone.
	 */
	void superawesomecraft$letGo();

	/** Whether this side has let go. */
	boolean superawesomecraft$released();

	/** The hook's rope, if it has one and it's holding. */
	static @Nullable GrappleRope holding(@Nullable FishingHook hook) {
		return hook instanceof GrappleRope rope && !hook.isRemoved() && rope.superawesomecraft$anchored() && !rope.superawesomecraft$released()
			? rope : null;
	}
}
