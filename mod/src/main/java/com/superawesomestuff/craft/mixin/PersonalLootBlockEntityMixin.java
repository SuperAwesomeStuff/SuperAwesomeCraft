package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.superawesomestuff.craft.loot.PersonalLoot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Loot chests, barrels and shulker boxes are per player ({@link PersonalLoot}): opening one shows the player's own copy,
 * and nothing else (hoppers, comparators, breaking it) unpacks the shared loot table.
 */
@Mixin(RandomizableContainerBlockEntity.class)
public abstract class PersonalLootBlockEntityMixin {
	@Inject(method = "createMenu(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/inventory/AbstractContainerMenu;",
		at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$ownCopy(int containerId, Inventory inventory, Player player, CallbackInfoReturnable<AbstractContainerMenu> cir) {
		RandomizableContainerBlockEntity self = (RandomizableContainerBlockEntity) (Object) this;
		if (player instanceof ServerPlayer serverPlayer && PersonalLoot.isPersonal(self) && self.canOpen(player)) {
			cir.setReturnValue(PersonalLoot.blockMenu(containerId, inventory, serverPlayer, self));
		}
	}

	@WrapWithCondition(method = {"isEmpty", "getItem", "removeItem", "removeItemNoUpdate", "setItem"}, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/block/entity/RandomizableContainerBlockEntity;unpackLootTable(Lnet/minecraft/world/entity/player/Player;)V"))
	private boolean superawesomecraft$keepLootTable(RandomizableContainerBlockEntity self, Player player) {
		return !PersonalLoot.isPersonal(self);
	}
}
