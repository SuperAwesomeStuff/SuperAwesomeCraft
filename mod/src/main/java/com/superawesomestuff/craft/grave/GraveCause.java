package com.superawesomestuff.craft.grave;

import com.mojang.serialization.Codec;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * How someone died, as the grave's look (docs/season-1/graves/README.md#what-it-looks-like). Worked out on the server
 * at death and saved with the grave, so the client never needs damage types and the mapping can change later.
 */
public enum GraveCause implements StringRepresentable {
	/** A default lying pose. */
	NONE("none"),
	ARROW("arrow"),
	STING("sting"),
	FREEZE("freeze"),
	WITHER("wither"),
	FIRE("fire"),
	DROWN("drown"),
	FALL("fall"),
	EXPLOSION("explosion"),
	CACTUS("cactus"),
	BERRY("berry"),
	DRIPSTONE("dripstone"),
	CRUSHED("crushed"),
	SLIME("slime"),
	MAGMA("magma"),
	/** Hit by a mob or a player: falls away from them. */
	ATTACK("attack");

	public static final Codec<GraveCause> CODEC = StringRepresentable.fromEnum(GraveCause::values);

	private final String name;

	GraveCause(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return this.name;
	}

	public static GraveCause of(Player player, DamageSource source) {
		Entity attacker = source.getEntity();
		if (attacker != null && attacker.getType() == EntityTypes.SLIME) {
			return SLIME;
		}
		if (attacker != null && attacker.getType() == EntityTypes.MAGMA_CUBE) {
			return MAGMA;
		}
		if (source.is(DamageTypes.STING)) {
			return STING;
		}
		if (source.is(DamageTypes.CACTUS)) {
			return CACTUS;
		}
		if (source.is(DamageTypes.SWEET_BERRY_BUSH)) {
			return BERRY;
		}
		if (source.is(DamageTypes.FALLING_STALACTITE) || source.is(DamageTypes.STALAGMITE)) {
			return DRIPSTONE;
		}
		if (source.is(DamageTypes.FALLING_ANVIL) || source.is(DamageTypes.FALLING_BLOCK)) {
			return CRUSHED;
		}
		if (source.is(DamageTypeTags.IS_FREEZING) || player.isFullyFrozen()) {
			return FREEZE;
		}
		if (source.is(DamageTypes.WITHER) || source.is(DamageTypes.WITHER_SKULL)) {
			return WITHER;
		}
		if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_LIGHTNING)) {
			return FIRE;
		}
		if (source.is(DamageTypeTags.IS_DROWNING)) {
			return DROWN;
		}
		if (source.is(DamageTypeTags.IS_EXPLOSION)) {
			return EXPLOSION;
		}
		if (source.is(DamageTypeTags.IS_PROJECTILE) || player.getArrowCount() > 0) {
			return ARROW;
		}
		if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.FLY_INTO_WALL) || source.is(DamageTypeTags.IS_MACE_SMASH)) {
			return FALL;
		}
		if (attacker != null) {
			return ATTACK;
		}
		if (player.hasEffect(MobEffects.WITHER)) {
			return WITHER;
		}
		return NONE;
	}
}
