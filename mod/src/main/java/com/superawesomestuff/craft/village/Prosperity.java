package com.superawesomestuff.craft.village;

import org.jspecify.annotations.Nullable;

/**
 * What each Prosperity level needs (docs/season-1/villages/README.md#prosperity). The numbers live in
 * {@link VillageConfig}.
 */
public final class Prosperity {
	public static final int MAX_LEVEL = 5;

	/**
	 * The requirements to reach a level. {@code dimensionQuests} of the {@code quests} must come from {@code dimension}'s
	 * quests, which unlock at the level before, so the Nether and End levels need those dimensions. {@code maxWaves}
	 * caps the level-up raid, counting the bonus wave; {@link Integer#MAX_VALUE} means vanilla's raid.
	 */
	public record Requirement(int level, int villagers, int quests, int dimensionQuests, @Nullable String dimension, int raidOmen, int maxWaves) {
	}

	private Prosperity() {
	}

	/** What a Village at {@code level} needs to reach the next level, or null at the top. From {@link VillageConfig}. */
	public static @Nullable Requirement next(int level) {
		if (level < 1 || level >= MAX_LEVEL) {
			return null;
		}
		VillageConfig.Level l = VillageConfig.get().prosperity.levels.get(level - 1);
		return new Requirement(l.level, l.villagers, l.quests, l.dimensionQuests, l.dimension, l.raidOmen,
			l.maxWaves > 0 ? l.maxWaves : Integer.MAX_VALUE);
	}
}
