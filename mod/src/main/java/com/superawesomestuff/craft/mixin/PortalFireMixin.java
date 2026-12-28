package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.superawesomestuff.craft.stronghold.CryingFrame;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Ordinary fire no longer opens a Nether portal, and says so. A soul flint and steel opens them without going through here. */
@Mixin(BaseFireBlock.class)
public abstract class PortalFireMixin {
	@WrapOperation(method = "onPlace", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/portal/PortalShape;findEmptyPortalShape(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction$Axis;)Ljava/util/Optional;"))
	private Optional<PortalShape> superawesomecraft$needsASoulFlame(LevelAccessor level, BlockPos pos, Direction.Axis axis, Operation<Optional<PortalShape>> find) {
		if (level instanceof ServerLevel server && (find.call(level, pos, axis).isPresent() || CryingFrame.findLightable(server, pos, axis).isPresent())) {
			Player near = server.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 8, false);
			if (near != null) {
				near.sendOverlayMessage(Component.translatable("superawesomecraft.portal.needs_soul_flame"));
			}
		}
		return Optional.empty();
	}

	/** Fire can be tried anywhere in a crying obsidian frame, as in an ordinary one, or halfway up it would fail without saying why. */
	@ModifyReturnValue(method = "isPortal", at = @At("RETURN"))
	private static boolean superawesomecraft$orACryingFrame(boolean isPortal, Level level, BlockPos pos, Direction forward) {
		return isPortal || inPortalDimension(level) && CryingFrame.findLightable(level, pos, Direction.Axis.X).isPresent();
	}

	@Shadow
	private static boolean inPortalDimension(Level level) {
		throw new AssertionError();
	}
}
