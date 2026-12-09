package com.superawesomestuff.craft.combat;

import com.superawesomestuff.craft.enchanting.ModEnchantments;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;

/**
 * The shield (docs/season-1/shields.md). Arrows, other projectiles and explosions are blocked in full, as in vanilla.
 * A melee hit is only half blocked, unless it lands within {@link #PARRY_TICKS} of the shield coming up: that's a
 * parry, which blocks it in full and knocks the attacker back. Bulwark widens the window by {@link #BULWARK_TICKS} a
 * level, and a parry with Bulwark disarms the attacker for 5 seconds. Applied by {@code ShieldMixin}.
 */
public final class Shields {
	/** How long after the shield is up (vanilla's raise delay done) a melee hit counts as a parry: 0.35 seconds. */
	public static final int PARRY_TICKS = 7;
	/** Extra parry window per level of Bulwark: 0.15 seconds. */
	public static final int BULWARK_TICKS = 3;
	/** The share of an unparried melee hit the shield stops. */
	public static final float MELEE_BLOCK = 0.5F;
	/** How hard a parry throws the attacker back (a normal hit's knockback is 0.4). */
	public static final double PARRY_KNOCKBACK = 1.0;
	public static final int DISARM_TICKS = 100;

	private Shields() {
	}

	/** A melee hit: dealt by a living thing directly, and not a projectile or an explosion (a Creeper's is one). */
	public static boolean melee(DamageSource source) {
		return source.getDirectEntity() instanceof LivingEntity && source.getDirectEntity() == source.getEntity()
			&& !source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.IS_EXPLOSION);
	}

	/** Ticks the shield has been up (blocking), after vanilla's raise delay. */
	public static int ticksUp(LivingEntity defender, BlocksAttacks blocks) {
		return defender.getTicksUsingItem() - blocks.blockDelayTicks();
	}

	/** The parry window for {@code shield}, in ticks. */
	public static int parryWindow(ServerLevel level, ItemStack shield) {
		return PARRY_TICKS + BULWARK_TICKS * ModEnchantments.level(level.registryAccess(), shield, ModEnchantments.BULWARK);
	}

	/**
	 * What the shield stops of a hit, given what vanilla would ({@code vanilla}): all of it for a projectile, an explosion
	 * or a parried melee hit (which also throws the attacker back), half of it for any other melee hit.
	 */
	public static Optional<Float> blocked(ServerLevel level, LivingEntity defender, ItemStack shield, BlocksAttacks blocks, DamageSource source,
		Optional<Float> vanilla) {
		if (vanilla.isEmpty() || !melee(source) || !(source.getDirectEntity() instanceof LivingEntity attacker)) {
			return vanilla;
		}
		if (ticksUp(defender, blocks) <= parryWindow(level, shield)) {
			parry(level, defender, attacker, shield, source);
			return vanilla;
		}
		return Optional.of(vanilla.get() * MELEE_BLOCK);
	}

	private static void parry(ServerLevel level, LivingEntity defender, LivingEntity attacker, ItemStack shield, DamageSource source) {
		attacker.knockback(PARRY_KNOCKBACK, defender.getX() - attacker.getX(), defender.getZ() - attacker.getZ(), source, 0.0F);
		level.playSound(null, defender.getX(), defender.getY(), defender.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.3F, 1.8F);
		level.sendParticles(ParticleTypes.CRIT, attacker.getX(), attacker.getY() + attacker.getBbHeight() * 0.6, attacker.getZ(), 10, 0.3, 0.3, 0.3, 0.2);
		if (defender instanceof Player player) {
			PlaytestLog.count(player, "shield_parries", 1);
		}
		if (ModEnchantments.level(level.registryAccess(), shield, ModEnchantments.BULWARK) > 0) {
			disarm(level, defender, attacker);
		}
	}

	/** Bulwark: a player's weapon goes on cooldown; a mob gets Weakness strong enough that its hits do nothing. */
	private static void disarm(ServerLevel level, LivingEntity defender, LivingEntity attacker) {
		if (attacker instanceof Player player) {
			ItemStack weapon = player.getMainHandItem();
			if (!weapon.isEmpty()) {
				player.getCooldowns().addCooldown(weapon, DISARM_TICKS);
			}
		} else {
			attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DISARM_TICKS, 9));
		}
		if (defender instanceof Player player) {
			PlaytestLog.count(player, "bulwark_disarms", 1);
		}
		level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
		level.sendParticles(ParticleTypes.CRIT, attacker.getX(), attacker.getY() + attacker.getBbHeight() * 0.6, attacker.getZ(), 20, 0.3, 0.3, 0.3, 0.2);
	}
}
