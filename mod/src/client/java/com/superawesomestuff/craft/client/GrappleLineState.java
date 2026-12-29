package com.superawesomestuff.craft.client;

import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Implemented by the fishing hook's render state: the Grapple line to draw for a stuck hook. */
public interface GrappleLineState {
	/** The line's points from the bobber to the hand, from the hook's position, or null for vanilla's line. */
	@Nullable List<Vec3> superawesomecraft$line();

	void superawesomecraft$setLine(@Nullable List<Vec3> line);
}
