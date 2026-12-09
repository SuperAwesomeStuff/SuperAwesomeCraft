package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Taking the chestplate out of the grindstone leaves the plain Elytra behind instead of using up the input. */
@Mixin(targets = "net/minecraft/world/inventory/GrindstoneMenu$4")
public abstract class ArmoredElytraGrindstoneSlotMixin extends Slot {
	@Shadow(aliases = "this$0")
	@Final
	GrindstoneMenu grindstoneMenu;

	private ArmoredElytraGrindstoneSlotMixin(Container container, int slot, int x, int y) {
		super(container, slot, x, y, Slot.Section.RESULT);
	}

	@Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$leaveElytra(Player player, ItemStack carried, CallbackInfo ci) {
		Container inputs = ((GrindstoneAccessor) this.grindstoneMenu).superawesomecraft$repairSlots();
		for (int slot = 0; slot < 2; slot++) {
			ItemStack armored = inputs.getItem(slot);
			if (ArmoredElytra.isArmored(armored)) {
				inputs.setItem(slot, ArmoredElytra.elytraHalf(armored));
				player.level().playSound(null, player.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
				com.google.gson.JsonObject data = new com.google.gson.JsonObject();
				data.add("chestplate", PlaytestLog.item(carried));
				PlaytestLog.event(player, "elytra_split", data);
				ci.cancel();
				return;
			}
		}
	}
}
