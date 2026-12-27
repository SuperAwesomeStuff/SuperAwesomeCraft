package com.superawesomestuff.craft.fastgametest.mixin;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.superawesomestuff.craft.stronghold.Island")
class IslandMixin {
	@Unique
	private static final Map<Long, Object> DRAWN = new ConcurrentHashMap<>();

	/** The game has one arena, so it only remembers the last one it drew. The tests use several at once. Nothing changes one once it's drawn. */
	@Inject(method = "draw", at = @At("HEAD"), cancellable = true)
	private static void remembered(long seed, CallbackInfoReturnable<Object> info) {
		Object drawn = DRAWN.get(seed);
		if (drawn != null) {
			info.setReturnValue(drawn);
		}
	}

	@Inject(method = "draw", at = @At("RETURN"))
	private static void remember(long seed, CallbackInfoReturnable<Object> info) {
		DRAWN.put(seed, info.getReturnValue());
	}
}
