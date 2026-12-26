package com.superawesomestuff.craft.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.LevelEventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A broken Eye of Nether falls apart into its own pieces. Vanilla always shows an Eye of Ender's. {@code BrokenEyeMixin} sends the item. */
@Mixin(LevelEventHandler.class)
abstract class BrokenEyePiecesMixin {
	@ModifyExpressionValue(method = "levelEvent", at = @At(value = "FIELD", target = "Lnet/minecraft/world/item/Items;ENDER_EYE:Lnet/minecraft/world/item/Item;"))
	private Item superawesomecraft$whichEye(Item eye, int type, BlockPos pos, int data) {
		return data == 0 ? eye : Item.byId(data);
	}
}
