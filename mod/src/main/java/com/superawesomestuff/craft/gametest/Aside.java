package com.superawesomestuff.craft.gametest;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;

/** Runs a check that doesn't touch the world on a thread of its own, while the server goes on with the other tests. */
final class Aside {
	/** Ticks without much to do go by faster than the check, so from here on the server waits for it. The test needs a higher {@code maxTicks}. */
	private static final int WAIT_FROM = 1000;

	private Aside() {
	}

	static void run(GameTestHelper helper, Runnable check) {
		CompletableFuture<Void> done = CompletableFuture.runAsync(check, task -> Thread.ofPlatform().daemon().name("Test aside").start(task));
		helper.onEachTick(() -> {
			if (done.isDone() || helper.getTick() >= WAIT_FROM) {
				try {
					done.join();
				} catch (CompletionException e) {
					throw e.getCause() instanceof GameTestAssertException failed ? failed : e;
				}
				helper.succeed();
			}
		});
	}
}
