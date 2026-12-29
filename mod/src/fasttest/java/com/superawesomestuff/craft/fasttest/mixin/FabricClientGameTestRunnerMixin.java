package com.superawesomestuff.craft.fasttest.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.superawesomestuff.craft.fasttest.FastTests;
import java.util.List;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.impl.client.gametest.FabricClientGameTestRunner;
import net.fabricmc.fabric.impl.client.gametest.util.ClientGameTestImpl;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FabricClientGameTestRunner.class)
class FabricClientGameTestRunnerMixin {
	@Unique
	private static long testStarted;

	@ModifyReturnValue(method = "getTestsToRun", at = @At("RETURN"))
	private static List<EntrypointContainer<FabricClientGameTest>> onlyThisGroup(List<EntrypointContainer<FabricClientGameTest>> tests) {
		return FastTests.group(tests);
	}

	@Inject(method = "setupInitialGameTestState", at = @At("HEAD"))
	private static void startTimer(CallbackInfo info) {
		testStarted = System.nanoTime();
	}

	/** tools/clienttest.sh reads this line. A test that fails, or leaves something open, never gets here. */
	@Inject(method = "setupAndCheckFinalGameTestState", at = @At("RETURN"))
	private static void logTime(CallbackInfo info) {
		ClientGameTestImpl.LOGGER.info("{} passed in {} s", FastTests.className(FabricClientGameTestRunner.currentlyRunningGameTest), TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - testStarted));
	}
}
