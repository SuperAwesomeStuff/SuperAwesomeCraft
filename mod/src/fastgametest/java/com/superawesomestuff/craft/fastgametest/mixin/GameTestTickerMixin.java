package com.superawesomestuff.craft.fastgametest.mixin;

import com.superawesomestuff.craft.fastgametest.TestTimer;
import java.util.Collection;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestTicker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameTestTicker.class)
class GameTestTickerMixin {
	@Shadow
	@Final
	private Collection<GameTestInfo> testInfos;
	@Unique
	private long lastTickEnded = System.nanoTime();

	@Inject(method = "tick", at = @At("HEAD"))
	private void chargeTheRestOfTheTick(CallbackInfo info) {
		long rest = System.nanoTime() - this.lastTickEnded;
		this.testInfos.forEach(test -> ((TestTimer) test).charge(rest / this.testInfos.size()));
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void endTick(CallbackInfo info) {
		this.lastTickEnded = System.nanoTime();
	}
}
