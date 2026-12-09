package com.superawesomestuff.craft.mount;

import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Donkey;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Mule;

/**
 * Horse, donkey and mule stats (docs/season-1/getting-around/README.md#horses-donkeys-and-mules): a higher floor under
 * the vanilla ceiling, and a wider random spread for foals. Speed is the movement speed attribute (about 43.17 blocks a
 * second per unit), jump the jump strength attribute.
 */
public final class MountStats {
	/** The vanilla ceiling, unchanged: 14.57 blocks a second, a 5.92-block jump, 30 health. */
	public static final double MAX_SPEED = 0.3375, MAX_JUMP = 1.0, MAX_HEALTH = 30;
	/** Vanilla's lowest wild horse: 4.86 blocks a second, a 1.15-block jump, 15 health. */
	public static final double VANILLA_MIN_SPEED = 0.1125, VANILLA_MIN_JUMP = 0.4, MIN_HEALTH = 15;
	/** The floor: 7.55 blocks a second (sprinting is 5.6) and a 3.1-block jump. Donkeys and mules start here. */
	public static final double MIN_SPEED = 0.175, MIN_JUMP = 0.7;
	/**
	 * A foal's random spread either side of its better parent, as a share of the stat's range. Vanilla spreads 0.15
	 * around the parents' average; 0.9.0 centres on the better parent instead (0.4.0 to 0.8.0 used 0.25 around the
	 * average, and most foals came out worse than the good parent).
	 */
	public static final double BREEDING_SPREAD = 0.15;
	/** Movement speed attribute to blocks a second, as minecraft.wiki measures it. */
	public static final double BLOCKS_PER_SECOND = 43.17;

	private MountStats() {
	}

	/** Horses, donkeys and mules get the floor; skeleton and zombie horses, llamas and camels stay vanilla. */
	public static boolean applies(Entity entity) {
		return entity instanceof Horse || entity instanceof Donkey || entity instanceof Mule;
	}

	/** Squeezes a vanilla wild roll (between the vanilla minimum and the ceiling) into the range above the floor. */
	public static double squeeze(double vanilla, double vanillaMin, double floor, double max) {
		double t = Math.clamp((vanilla - vanillaMin) / (max - vanillaMin), 0, 1);
		return floor + t * (max - floor);
	}

	/** Wild horses: the vanilla roll, squeezed above the floor. */
	public static void squeezeWild(AbstractHorse horse) {
		set(horse, Attributes.MOVEMENT_SPEED, squeeze(base(horse, Attributes.MOVEMENT_SPEED), VANILLA_MIN_SPEED, MIN_SPEED, MAX_SPEED));
		set(horse, Attributes.JUMP_STRENGTH, squeeze(base(horse, Attributes.JUMP_STRENGTH), VANILLA_MIN_JUMP, MIN_JUMP, MAX_JUMP));
	}

	/** Lifts anything under the floor (donkeys at spawn, mounts saved before this change) up to it. */
	public static void lift(AbstractHorse horse) {
		if (base(horse, Attributes.MOVEMENT_SPEED) < MIN_SPEED) {
			set(horse, Attributes.MOVEMENT_SPEED, MIN_SPEED);
		}
		if (base(horse, Attributes.JUMP_STRENGTH) < MIN_JUMP) {
			set(horse, Attributes.JUMP_STRENGTH, MIN_JUMP);
		}
	}

	/** Sets a foal's stats from its parents' natural (base) stats, centred on the better parent. */
	public static void breed(AbstractHorse parent, Entity partner, AbstractHorse baby, RandomSource random) {
		if (!(partner instanceof AbstractHorse other)) {
			return;
		}
		set(baby, Attributes.MAX_HEALTH, offspring(base(parent, Attributes.MAX_HEALTH), base(other, Attributes.MAX_HEALTH), MIN_HEALTH, MAX_HEALTH, random));
		set(baby, Attributes.JUMP_STRENGTH, offspring(base(parent, Attributes.JUMP_STRENGTH), base(other, Attributes.JUMP_STRENGTH), MIN_JUMP, MAX_JUMP, random));
		set(baby, Attributes.MOVEMENT_SPEED, offspring(base(parent, Attributes.MOVEMENT_SPEED), base(other, Attributes.MOVEMENT_SPEED), MIN_SPEED, MAX_SPEED, random));
		baby.setHealth(baby.getMaxHealth());
	}

	/**
	 * A foal's stat: centred on the better parent, give or take {@link #BREEDING_SPREAD} of the range (most foals land
	 * near the middle), so about half of all foals beat their best parent and breeding climbs steadily. Vanilla centres on
	 * the parents' average (AbstractHorse.createOffspringAttribute), which drags a good horse down to its partner.
	 */
	public static double offspring(double a, double b, double min, double max, RandomSource random) {
		a = Math.clamp(a, min, max);
		b = Math.clamp(b, min, max);
		double range = BREEDING_SPREAD * (max - min) * 2;
		double quality = (random.nextDouble() + random.nextDouble() + random.nextDouble()) / 3 - 0.5;
		double value = Math.max(a, b) + range * quality;
		// Past an end, bounce back inside, as vanilla does.
		if (value > max) {
			value = max - (value - max);
		} else if (value < min) {
			value = min + (min - value);
		}
		return Math.clamp(value, min, max);
	}

	/** A mount's top speed in blocks a second, with any modifiers (what the rider sees). */
	public static double blocksPerSecond(AbstractHorse horse) {
		return horse.getAttributeValue(Attributes.MOVEMENT_SPEED) * BLOCKS_PER_SECOND;
	}

	private static double base(AbstractHorse horse, Holder<Attribute> attribute) {
		return horse.getAttributeBaseValue(attribute);
	}

	private static void set(AbstractHorse horse, Holder<Attribute> attribute, double value) {
		AttributeInstance instance = horse.getAttribute(attribute);
		if (instance != null) {
			instance.setBaseValue(value);
		}
	}

	/**
	 * A foal and its parents for the playtest log's {@code mount_bred} event: the kind, and each one's top speed in blocks a
	 * second, jump strength and health.
	 */
	public static com.google.gson.JsonObject describe(AbstractHorse foal, Entity parentA, Entity parentB) {
		com.google.gson.JsonObject data = new com.google.gson.JsonObject();
		data.addProperty("kind", net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(foal.getType()).toString());
		data.add("foal", stats(foal));
		com.google.gson.JsonArray parents = new com.google.gson.JsonArray();
		for (Entity parent : new Entity[] {parentA, parentB}) {
			if (parent instanceof AbstractHorse horse) {
				parents.add(stats(horse));
			}
		}
		data.add("parents", parents);
		return data;
	}

	private static com.google.gson.JsonObject stats(AbstractHorse horse) {
		com.google.gson.JsonObject stats = new com.google.gson.JsonObject();
		stats.addProperty("speed", Math.round(blocksPerSecond(horse) * 100) / 100.0);
		stats.addProperty("jump", Math.round(horse.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.JUMP_STRENGTH) * 1000) / 1000.0);
		stats.addProperty("health", horse.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH));
		return stats;
	}

	/**
	 * A saddled horse, donkey or mule nobody is riding stays where it was left: it doesn't wander off or bolt when hurt
	 * (docs/season-1/getting-around/README.md). It can still be pushed, led on a lead and tempted with food. Take the
	 * saddle off and it roams again.
	 */
	public static boolean staysPut(net.minecraft.world.entity.PathfinderMob mob) {
		return mob instanceof AbstractHorse horse && horse.isSaddled() && !horse.isVehicle() && !horse.isLeashed();
	}
}
