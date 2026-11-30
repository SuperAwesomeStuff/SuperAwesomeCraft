package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.VillageComponents;
import com.superawesomestuff.craft.village.Villages;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clearing a bell deletes its Village once the result is actually taken from the grid (or a Crafter makes it). */
@Mixin(ItemStack.class)
public abstract class ClearedBellMixin {
	@Inject(method = "onCraftedBy", at = @At("HEAD"))
	private void superawesomecraft$clearVillage(Player player, int craftCount, CallbackInfo ci) {
		ItemStack stack = (ItemStack) (Object) this;
		UUID id = stack.remove(VillageComponents.CLEARS_VILLAGE);
		if (id != null && player.level() instanceof ServerLevel level) {
			Villages.clear(level, id, player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
		}
	}

	@Inject(method = "onCraftedBySystem", at = @At("HEAD"))
	private void superawesomecraft$clearVillageBySystem(Level level, CallbackInfo ci) {
		ItemStack stack = (ItemStack) (Object) this;
		UUID id = stack.remove(VillageComponents.CLEARS_VILLAGE);
		if (id != null && level instanceof ServerLevel serverLevel) {
			Villages.clear(serverLevel, id, null);
		}
	}
}
