package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hits wear the chestplate inside an armored Elytra (docs/season-1/getting-around/README.md#armored-elytra). Vanilla never
 * wears an Elytra from hits, so the chestplate takes the same wear it would take worn on its own, with its own Unbreaking.
 */
@Mixin(LivingEntity.class)
public abstract class ArmoredElytraMixin {
	@Inject(method = "doHurtEquipment", at = @At("TAIL"))
	private void superawesomecraft$wearChestplate(DamageSource source, float damage, EquipmentSlot[] slots, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (damage <= 0 || !(self.level() instanceof ServerLevel level)) {
			return;
		}
		for (EquipmentSlot slot : slots) {
			ItemStack worn = self.getItemBySlot(slot);
			if (!ArmoredElytra.isArmored(worn)) {
				continue;
			}
			ItemStack chest = ArmoredElytra.chestplate(worn).copy();
			if (!chest.isDamageableItem() || !chest.canBeHurtBy(source)) {
				continue;
			}
			chest.hurtAndBreak((int) Math.max(1.0F, damage / 4.0F), level, self instanceof ServerPlayer player ? player : null, item -> {
			});
			ArmoredElytra.setChestplate(worn, chest);
		}
	}
}
