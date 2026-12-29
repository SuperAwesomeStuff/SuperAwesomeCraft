package com.superawesomestuff.craft.enchanting;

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

	/**
	 * Lets go of the rope. The server wears the rod by 1, and takes the hook back if the owner is grounded; if not, the
	 * hook comes loose and drops until they are. A client stops holding on at once, without waiting for the server.
	 */
	void superawesomecraft$letGo();

	/** Whether it was let go of in mid air: a plain falling bobber that never sticks again. */
	boolean superawesomecraft$loose();

	/** The hook's rope, if it has one and it's holding. */
	static @Nullable GrappleRope holding(@Nullable FishingHook hook) {
		return hook instanceof GrappleRope rope && !hook.isRemoved() && rope.superawesomecraft$anchored() && !rope.superawesomecraft$loose()
			? rope : null;
	}
}
