package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.DisarmCooldowns;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player's attacks with a weapon that Bulwark disarmed do nothing. Vanilla cooldowns only stop right-click use. */
@Mixin(Player.class)
public abstract class DisarmedAttackMixin {
	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$disarmedAttack(Entity entity, CallbackInfo ci) {
		Player self = (Player) (Object) this;
		if (DisarmCooldowns.isDisarmed(self, self.getWeaponItem())) {
			ci.cancel();
		}
	}

	/** Spears: the charge, and the rest of a jab that gets disarmed partway. {@link DisarmedJabMixin} stops later jabs. */
	@Inject(method = "stabAttack", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$disarmedStab(EquipmentSlot slot, Entity target, float baseDamage, boolean dealsDamage, boolean dealsKnockback,
		boolean dismounts, CallbackInfoReturnable<Boolean> cir) {
		Player self = (Player) (Object) this;
		if (DisarmCooldowns.isDisarmed(self, self.getItemBySlot(slot))) {
			cir.setReturnValue(false);
		}
	}
}
