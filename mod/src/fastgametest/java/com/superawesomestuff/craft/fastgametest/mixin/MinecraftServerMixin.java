package com.superawesomestuff.craft.fastgametest.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.PlayerList;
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

	/** Without this, a world with structures would wait forever for chunks that {@link ChunkStepBuilderMixin} doesn't load. */
	@Inject(method = "createLevels", at = @At("HEAD"))
	private void noStructures(CallbackInfo info) {
		if (((MinecraftServer) (Object) this).getWorldGenSettings().options().generateStructures()) {
			throw new IllegalStateException("The test worlds have structures now, so remove ChunkStepBuilderMixin and ChunkGeneratorMixin from src/fastgametest");
		}
	}

	/** The tests leave about 80 players behind, and saving each one's advancements takes a while. */
	@WrapWithCondition(method = "stopServer", at = {@At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;saveAll()V"),
		@At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;removeAllForShutdown()V")})
	private boolean dropThePlayers(PlayerList players) {
		return false;
	}

	/**
	 * The next run starts with a new world, and saving this one as the server stops takes several seconds. Chunks that unload
	 * during a run are still saved, so a test that comes back to one finds what it left there.
	 */
	@Inject(method = "stopServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;getAllLevels()Ljava/lang/Iterable;", ordinal = 0))
	private void dropTheWorld(CallbackInfo info) {
		this.levels.clear();
	}
}
