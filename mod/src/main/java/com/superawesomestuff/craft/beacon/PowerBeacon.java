package com.superawesomestuff.craft.beacon;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;

/** Added to the vanilla beacon block entity by {@code BeaconBlockEntityMixin}: its power, layers and setup. */
public interface PowerBeacon {
	/** The pyramid's power at the last check. */
	int superawesomecraft$power();

	/** Complete pyramid layers at the last check. */
	int superawesomecraft$layers();

	/** The setup: effect indices into {@link BeaconPower#EFFECTS}, in the order they were added. Live list. */
	List<Integer> superawesomecraft$steps();

	/** A player clicked an effect: add a level, or take one off. Returns whether anything changed. */
	boolean superawesomecraft$click(ServerPlayer player, int effect, boolean add);

	/** Sets the pyramid directly (tests). */
	void superawesomecraft$setPyramid(int layers, int power);
}
