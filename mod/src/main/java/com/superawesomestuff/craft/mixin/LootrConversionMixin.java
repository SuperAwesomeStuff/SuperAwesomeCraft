package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.loot.LootrConversion;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.chunk.storage.SimpleRegionStorage;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Turns Lootr's blocks and entities into vanilla ones as each chunk loads ({@link LootrConversion}). */
@Mixin(SimpleRegionStorage.class)
public abstract class LootrConversionMixin {
	@Shadow
	@Final
	private DataFixTypes dataFixType;

	@Inject(method = "upgradeChunkTag(Lnet/minecraft/nbt/CompoundTag;ILnet/minecraft/nbt/CompoundTag;I)Lnet/minecraft/nbt/CompoundTag;", at = @At("RETURN"))
	private void superawesomecraft$convertLootr(CompoundTag chunkTag, int defaultVersion, @Nullable CompoundTag dataFixContextTag, int targetVersion,
		CallbackInfoReturnable<CompoundTag> cir) {
		LootrConversion.convert(cir.getReturnValue(), this.dataFixType);
	}
}
