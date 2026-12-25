package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.superawesomestuff.craft.stronghold.StrongholdItems;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.TntBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A soul flint and steel lights whatever only asks for an ordinary one: TNT, candle cakes, and a Sulfur Cube that holds TNT. */
@Mixin({TntBlock.class, CandleCakeBlock.class, SulfurCube.class})
public abstract class SoulLighterMixin {
	@WrapOperation(method = {"useItemOn", "mobInteract"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
	private boolean superawesomecraft$orSoulFlintAndSteel(ItemStack stack, Object item, Operation<Boolean> is) {
		return is.call(stack, item) || item == Items.FLINT_AND_STEEL && is.call(stack, StrongholdItems.SOUL_FLINT_AND_STEEL);
	}
}
