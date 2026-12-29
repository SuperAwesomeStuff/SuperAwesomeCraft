package com.superawesomestuff.craft.fastgametest.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.superawesomestuff.craft.fastgametest.TestTimer;
import java.util.concurrent.TimeUnit;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestRunner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GameTestInfo.class)
class GameTestInfoMixin implements TestTimer {
	@Unique
	private long charged;
	@Unique
	private long ownCodeStarted;

	@Override
	public void charge(long nanos) {
		this.charged += nanos;
	}

	@WrapMethod(method = "tick")
	private void timeOwnCode(GameTestRunner runner, Operation<Void> tick) {
		this.ownCodeStarted = System.nanoTime();
		tick.call(runner);
		this.charge(System.nanoTime() - this.ownCodeStarted);
		this.ownCodeStarted = 0;
	}

	/** The report asks for this from inside the test's last tick. */
	@WrapMethod(method = "getRunTime")
	private long chargedTime(Operation<Long> original) {
		return TimeUnit.NANOSECONDS.toMillis(this.charged + (this.ownCodeStarted == 0 ? 0 : System.nanoTime() - this.ownCodeStarted));
	}
}
