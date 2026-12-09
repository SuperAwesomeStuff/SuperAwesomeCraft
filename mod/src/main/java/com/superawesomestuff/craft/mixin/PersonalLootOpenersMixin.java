package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.loot.PersonalLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player looking into their copy of a loot chest counts as having it open, so its lid stays up. */
@Mixin(Player.class)
public abstract class PersonalLootOpenersMixin {
	@Inject(method = "hasContainerOpen(Lnet/minecraft/world/level/block/entity/ContainerOpenersCounter;Lnet/minecraft/core/BlockPos;)Z", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$ownCopyOpen(ContainerOpenersCounter container, BlockPos blockPos, CallbackInfoReturnable<Boolean> cir) {
		if (PersonalLoot.hasOpen((ContainerUser) this, blockPos)) {
			cir.setReturnValue(true);
		}
	}
}
