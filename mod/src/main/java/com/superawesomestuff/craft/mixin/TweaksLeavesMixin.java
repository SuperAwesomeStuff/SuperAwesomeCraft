package com.superawesomestuff.craft.mixin;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fast leaf decay (docs/season-1/tweaks.md): when leaves find they're cut off from any log, they fall within a second or
 * so instead of waiting for random ticks. Vanilla rechecks leaves when a neighbour changes; once one is cut off it waits a
 * short random time, then decays, which in turn rechecks the leaves around it.
 */
@Mixin(LeavesBlock.class)
public abstract class TweaksLeavesMixin {
	@Unique
	private static final Map<ServerLevel, Set<BlockPos>> SUPERAWESOMECRAFT_DECAYING = new WeakHashMap<>();

	@Shadow
	protected abstract boolean decaying(BlockState state);

	@Inject(method = "tick", at = @At("TAIL"))
	private void superawesomecraft$fastDecay(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
		BlockState now = level.getBlockState(pos);
		Set<BlockPos> waiting = SUPERAWESOMECRAFT_DECAYING.computeIfAbsent(level, l -> new HashSet<>());
		if (now.getBlock() != (Object) this || !this.decaying(now)) {
			waiting.remove(pos);
			return;
		}
		if (waiting.remove(pos)) {
			Block.dropResources(now, level, pos);
			level.removeBlock(pos, false);
		} else {
			waiting.add(pos.immutable());
			level.scheduleTick(pos, now.getBlock(), 4 + random.nextInt(20));
		}
	}
}
