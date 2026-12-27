package com.superawesomestuff.craft.fastgametest.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import java.lang.ref.SoftReference;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.superawesomestuff.craft.stronghold.Island")
class IslandMixin {
	@Unique
	private static final Map<Long, Object> DRAWN = new ConcurrentHashMap<>();
	@Unique
	private static final Set<Long> CHECKED = ConcurrentHashMap.newKeySet();
	@Shadow
	private static volatile SoftReference<?> drawn;

	/** The game has one arena, so it only remembers the last one it drew. The tests use several at once. Nothing changes one once it's drawn. */
	@Inject(method = "draw", at = @At("HEAD"), cancellable = true)
	private static void remembered(long seed, CallbackInfoReturnable<Object> info) {
		Object known = DRAWN.get(seed);
		if (known != null) {
			info.setReturnValue(known);
		}
	}

	@Inject(method = "draw", at = @At("RETURN"))
	private static void remember(long seed, CallbackInfoReturnable<Object> info) {
		DRAWN.put(seed, info.getReturnValue());
	}

	/** Tests compare an arena in the world with this. It has to be drawn again for that, to show that a seed always gives the same one. */
	@Inject(method = "blockAt", at = @At("HEAD"))
	private static void drawnAgain(CallbackInfoReturnable<Object> info, @Local(argsOnly = true) long seed) {
		if (CHECKED.add(seed)) {
			DRAWN.remove(seed);
			drawn = new SoftReference<>(null);
		}
	}
}
