package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.DisarmCooldowns;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.PiercingWeapon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A disarmed spear's jab does nothing at all. Lunge runs even when the jab hits nobody, so {@link DisarmedAttackMixin} can't stop it. */
@Mixin(PiercingWeapon.class)
public abstract class DisarmedJabMixin {
	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$disarmedJab(LivingEntity attacker, EquipmentSlot hand, CallbackInfo ci) {
		if (attacker instanceof Player player && DisarmCooldowns.isDisarmed(player, player.getItemBySlot(hand))) {
			ci.cancel();
		}
	}
}
