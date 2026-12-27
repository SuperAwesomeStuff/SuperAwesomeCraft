package com.superawesomestuff.craft.fastgametest.mixin;

import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
class MinecraftServerMixin {
	@Shadow
	@Final
	private Map<ResourceKey<Level>, ServerLevel> levels;

	/**
	 * The next run starts with a new world, and saving this one as the server stops takes several seconds. Chunks that unload
	 * during a run are still saved, so a test that comes back to one finds what it left there.
	 */
	@Inject(method = "stopServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;getAllLevels()Ljava/lang/Iterable;", ordinal = 0))
	private void dropTheWorld(CallbackInfo info) {
		this.levels.clear();
	}
}
