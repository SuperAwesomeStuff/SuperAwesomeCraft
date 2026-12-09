package com.superawesomestuff.craft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.superawesomestuff.craft.loot.PersonalLoot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An End City ship's Elytra frame is per player: each player can take one Elytra from it ({@link PersonalLoot}). */
@Mixin(EndCityPieces.EndCityPiece.class)
public abstract class PersonalLootEndCityMixin {
	@WrapOperation(method = "handleDataMarker", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/ServerLevelAccessor;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
	private boolean superawesomecraft$markFrame(ServerLevelAccessor level, Entity entity, Operation<Boolean> original) {
		if (entity instanceof ItemFrame) {
			entity.addTag(PersonalLoot.FRAME_TAG);
		}
		return original.call(level, entity);
	}
}
