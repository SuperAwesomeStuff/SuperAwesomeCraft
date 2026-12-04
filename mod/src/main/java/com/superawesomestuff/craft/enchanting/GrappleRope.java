package com.superawesomestuff.craft.enchanting;

import net.minecraft.world.entity.projectile.FishingHook;
import org.jspecify.annotations.Nullable;

/** What a fishing hook knows about its Grapple rope. Every {@link FishingHook} implements it (see GrappleHookMixin). */
public interface GrappleRope {
	/** The rod's Grapple level, 0 for a plain rod. */
	int superawesomecraft$grappleLevel();

	/** Whether the hook has stuck to a block, so the rope holds. Synced to clients. */
	boolean superawesomecraft$anchored();

	/** Where the hook stuck (synced), valid once {@link #superawesomecraft$anchored()}. */
	net.minecraft.world.phys.Vec3 superawesomecraft$anchor();

	/** The hook's rope, if it has one and it's holding. */
	static @Nullable GrappleRope holding(@Nullable FishingHook hook) {
		return hook instanceof GrappleRope rope && !hook.isRemoved() && rope.superawesomecraft$anchored() ? rope : null;
	}
}
