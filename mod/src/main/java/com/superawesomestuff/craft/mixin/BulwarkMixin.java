package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.combat.Shields;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The shield's parry, half-blocked melee hits and Bulwark (see {@link Shields}). Wraps what vanilla's shield would
 * block of a hit with damage (the second lookup in {@code applyItemBlocking}; the first is for hits doing no damage).
 * Kept under its old name (it used to give Bulwark's chance to disarm).
 */
@Mixin(LivingEntity.class)
public abstract class BulwarkMixin {
	@Redirect(method = "applyItemBlocking", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/item/component/BlocksAttacks;resolveBlockedDamage(Lnet/minecraft/world/damagesource/DamageSource;FD)Ljava/util/Optional;",
		ordinal = 1))
	private Optional<Float> superawesomecraft$parry(BlocksAttacks blocks, DamageSource source, float damage, double angle, ServerLevel level) {
		Optional<Float> vanilla = blocks.resolveBlockedDamage(source, damage, angle);
		LivingEntity self = (LivingEntity) (Object) this;
		ItemStack shield = self.getItemBlockingWith();
		return shield == null ? vanilla : Shields.blocked(level, self, shield, blocks, source, vanilla);
	}
}
