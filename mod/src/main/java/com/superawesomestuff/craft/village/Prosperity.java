package com.superawesomestuff.craft.village;

import org.jspecify.annotations.Nullable;

/**
 * What each Prosperity level needs (docs/season-1/villages/README.md#prosperity). First-pass numbers to tune in the
 * playtest.
 */
public final class Prosperity {
	public static final int MAX_LEVEL = 5;

	/**
	 * The requirements to reach a level. {@code dimensionQuests} of the {@code quests} must come from {@code dimension}'s
	 * quests, which unlock at the level before, so the Nether and End levels need those dimensions.
	 */
	public record Requirement(int level, int villagers, int jobs, int quests, int dimensionQuests, @Nullable String dimension, int raidOmen) {
	}

	private static final Requirement[] LEVELS = {
		new Requirement(2, 5, 3, 5, 0, null, 1),
		new Requirement(3, 10, 5, 15, 0, null, 2),
		new Requirement(4, 16, 8, 30, 6, "nether", 3),
		new Requirement(5, 24, 11, 50, 8, "end", 4),
	};

	private Prosperity() {
	}

	/** What a Village at {@code level} needs to reach the next level, or null at the top. */
	public static @Nullable Requirement next(int level) {
		return level >= 1 && level < MAX_LEVEL ? LEVELS[level - 1] : null;
	}
}
