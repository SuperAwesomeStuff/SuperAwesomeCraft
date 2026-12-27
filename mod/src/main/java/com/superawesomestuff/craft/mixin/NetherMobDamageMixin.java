package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The Nether's mobs hit players harder (docs/season-1/nether.md#mobs-that-hit-harder). It goes by who the hit comes from, so
 * their projectiles count until a player knocks one back. Thorns and TNT they set off aren't hits of theirs. This comes after the difficulty's own
 * scaling, which makes it the same increase on all of them, and before shields and armour.
 */
@Mixin(Player.class)
public abstract class NetherMobDamageMixin {
	private static final TagKey<EntityType<?>> HITS_PLAYERS_HARDER = TagKey.create(Registries.ENTITY_TYPE, SuperAwesomeCraft.id("hits_players_harder"));
	private static final float HARDER = 1.5F;

	@ModifyArg(method = "hurtServer", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/Avatar;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
	private float superawesomecraft$hitHarder(ServerLevel level, DamageSource source, float damage) {
		Entity mob = source.getEntity(), with = source.getDirectEntity();
		boolean harder = mob != null && mob.is(HITS_PLAYERS_HARDER) && (with == mob || with instanceof Projectile) && !source.is(DamageTypes.THORNS);
		return harder ? damage * HARDER : damage;
	}
}
