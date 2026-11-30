package com.superawesomestuff.craft.village;

import net.minecraft.util.RandomSource;

/** Names for new Villages, shown on the bell and at the Steward. */
public final class VillageNames {
	private static final String[] START = {
		"Oak", "Ash", "Elm", "Birch", "Willow", "Thorn", "Mill", "Brook", "Stone", "Moss", "Fern", "Hollow", "Bramble",
		"Clover", "Copper", "Amber", "Heather", "Marsh", "Barley", "Hazel", "Linden", "Rowan", "Sorrel", "Tansy"
	};
	private static final String[] END = {
		"ford", "field", "brook", "wick", "stead", "mere", "dale", "holm", "bury", "ton", "well", "haven", "moor", "combe",
		"by", "worth", "ridge", "fold"
	};

	private VillageNames() {
	}

	public static String generate(RandomSource random) {
		return START[random.nextInt(START.length)] + END[random.nextInt(END.length)];
	}
}
