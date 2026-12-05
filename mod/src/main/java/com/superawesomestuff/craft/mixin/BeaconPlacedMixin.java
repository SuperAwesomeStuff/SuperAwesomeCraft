package com.superawesomestuff.craft.mixin;

import com.google.gson.JsonObject;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Logs who places a beacon (docs/season-1/beacons/README.md#playtest-log), so the playtest can tell whose beacon others use. */
@Mixin(BlockItem.class)
public abstract class BeaconPlacedMixin {
	@WrapOperation(method = "place", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/block/Block;setPlacedBy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
	private void superawesomecraft$logBeacon(Block block, Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack, Operation<Void> original) {
		original.call(block, level, pos, state, by, stack);
		if (!level.isClientSide() && state.is(Blocks.BEACON) && by instanceof Player player) {
			JsonObject data = new JsonObject();
			data.addProperty("x", pos.getX());
			data.addProperty("y", pos.getY());
			data.addProperty("z", pos.getZ());
			data.addProperty("dimension", level.dimension().identifier().toString());
			PlaytestLog.event(player, "beacon_placed", data);
			if (level.getBlockEntity(pos) instanceof com.superawesomestuff.craft.beacon.PowerBeacon beacon) {
				beacon.superawesomecraft$setPlacer(player.getUUID());
			}
		}
	}
}
