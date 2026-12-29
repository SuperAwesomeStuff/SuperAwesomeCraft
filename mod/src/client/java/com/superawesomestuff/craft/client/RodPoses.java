package com.superawesomestuff.craft.client;

import org.jspecify.annotations.Nullable;

/** Carries a {@link RodWindUp}: every client player keeps one, and hands the pose to its render state. */
public final class RodPoses {
	private RodPoses() {
	}

	/** Implemented by every client player. */
	public interface Winder {
		RodWindUp superawesomecraft$windUp();
	}

	/** Implemented by every avatar's render state. */
	public interface Posed {
		RodWindUp.@Nullable Pose superawesomecraft$rodPose();

		void superawesomecraft$setRodPose(RodWindUp.@Nullable Pose pose);
	}
}
