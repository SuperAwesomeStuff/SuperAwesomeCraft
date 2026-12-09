package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.loot.PersonalLoot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A loot item frame (an End City's Elytra) gives each player who hits it their own copy of its item, once, and keeps it
 * for everyone else. Nothing else can knock it down. A sneaking creative player takes the frame apart as in vanilla.
 */
@Mixin(ItemFrame.class)
public abstract class PersonalLootFrameMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$ownCopy(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
		ItemFrame self = (ItemFrame) (Object) this;
		if (!PersonalLoot.isPersonalFrame(self) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return;
		}
		if (source.getEntity() instanceof ServerPlayer player) {
			if (player.getAbilities().instabuild && player.isShiftKeyDown()) {
				return;
			}
			cir.setReturnValue(PersonalLoot.takeFromFrame(player, self));
			return;
		}
		cir.setReturnValue(false);
	}
}
