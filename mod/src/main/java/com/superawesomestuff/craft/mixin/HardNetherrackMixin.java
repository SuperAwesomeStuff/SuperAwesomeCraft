package com.superawesomestuff.craft.mixin;

import net.minecraft.world.level.block.NetherrackBlock;
import net.minecraft.world.level.block.NyliumBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Netherrack and nylium take as long to mine as stone, and blow up as easily as in vanilla (docs/season-1/nether.md#netherrack). */
@Mixin({NetherrackBlock.class, NyliumBlock.class})
public abstract class HardNetherrackMixin {
	@ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
	private static BlockBehaviour.Properties superawesomecraft$asHardAsStone(BlockBehaviour.Properties properties) {
		return properties.destroyTime(1.5F);
	}
}
