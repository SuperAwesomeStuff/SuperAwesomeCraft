package com.superawesomestuff.craft.client.mixin;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An armored Elytra's icon is the Elytra with its chestplate in front, each nudged apart, as in the Armored Elytra mod (MIT):
 * the Elytra 2 pixels up and behind, the chestplate 2 pixels down and in front.
 */
@Mixin(ItemModelResolver.class)
public abstract class ArmoredElytraIconMixin {
	private static final float ELYTRA_Y = -2.0F / 16.0F;
	private static final float CHESTPLATE_Y = 2.0F / 16.0F;
	private static final float Z_SEPARATION = 0.5F / 16.0F;

	@Inject(method = "appendItemLayers", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$layers(ItemStackRenderState output, ItemStack item, ItemDisplayContext context, @Nullable Level level,
		@Nullable ItemOwner owner, int seed, CallbackInfo ci) {
		if (!ArmoredElytra.isArmored(item)) {
			return;
		}
		ItemModelResolver self = (ItemModelResolver) (Object) this;
		ItemStackRenderStateAccessor state = (ItemStackRenderStateAccessor) (Object) output;
		int elytraLayer = state.superawesomecraft$activeLayerCount();
		self.appendItemLayers(output, ArmoredElytra.elytraHalf(item), context, level, owner, seed);
		superawesomecraft$offset(state, elytraLayer, ELYTRA_Y, -Z_SEPARATION);
		int chestLayer = state.superawesomecraft$activeLayerCount();
		self.appendItemLayers(output, ArmoredElytra.chestplate(item), context, level, owner, seed);
		superawesomecraft$offset(state, chestLayer, CHESTPLATE_Y, Z_SEPARATION);
		ci.cancel();
	}

	private static void superawesomecraft$offset(ItemStackRenderStateAccessor state, int from, float y, float z) {
		ItemStackRenderState.LayerRenderState[] layers = state.superawesomecraft$layers();
		for (int i = from; i < state.superawesomecraft$activeLayerCount(); i++) {
			((LayerRenderStateAccessor) (Object) layers[i]).superawesomecraft$localTransform().setTranslation(0.0F, y, z);
		}
	}
}
