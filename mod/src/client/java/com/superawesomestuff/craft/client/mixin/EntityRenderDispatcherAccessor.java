package com.superawesomestuff.craft.client.mixin;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Graves draw the dead player's armour, which needs the game's equipment assets (block entity renderers aren't given them). */
@Mixin(EntityRenderDispatcher.class)
public interface EntityRenderDispatcherAccessor {
	@Accessor("equipmentAssets")
	EquipmentAssetManager superawesomecraft$equipmentAssets();
}
