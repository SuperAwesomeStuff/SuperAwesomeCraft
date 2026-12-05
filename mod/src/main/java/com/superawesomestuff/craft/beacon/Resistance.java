package com.superawesomestuff.craft.beacon;

/** Multiplying Resistance (docs/season-1/beacons/README.md#effects): damage times 0.8 for each level. */
public final class Resistance {
	public static final double PER_LEVEL = 0.8;

	private Resistance() {
	}

	public static float damageAfter(float damage, int level) {
		return (float) Math.max(damage * Math.pow(PER_LEVEL, Math.max(0, level)), 0.0);
	}
}
