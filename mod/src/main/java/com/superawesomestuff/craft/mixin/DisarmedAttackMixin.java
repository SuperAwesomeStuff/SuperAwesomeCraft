package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.DisarmCooldowns;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player's attacks with a weapon that Bulwark disarmed do nothing. Vanilla cooldowns only stop right-click use. */
@Mixin(Player.class)
public abstract class DisarmedAttackMixin {
	@Shadow
	public abstract ItemCooldowns getCooldowns();

	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$disarmedAttack(Entity entity, CallbackInfo ci) {
		if (superawesomecraft$isDisarmed(((Player) (Object) this).getWeaponItem())) {
			ci.cancel();
		}
	}

	/** Spears: both the jab and the charge. */
	@Inject(method = "stabAttack", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$disarmedStab(EquipmentSlot slot, Entity target, float baseDamage, boolean dealsDamage, boolean dealsKnockback,
		boolean dismounts, CallbackInfoReturnable<Boolean> cir) {
		if (superawesomecraft$isDisarmed(((Player) (Object) this).getItemBySlot(slot))) {
			cir.setReturnValue(false);
		}
	}

	@Unique
	private boolean superawesomecraft$isDisarmed(ItemStack weapon) {
		return ((DisarmCooldowns) getCooldowns()).superawesomecraft$isDisarmed(weapon);
	}
}
