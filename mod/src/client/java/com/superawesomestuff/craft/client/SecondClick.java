package com.superawesomestuff.craft.client;

import org.jspecify.annotations.Nullable;

/** Makes a button that loses something ask for a second click. A double-click counts as one. */
final class SecondClick {
	private static final int DOUBLE_CLICK_TICKS = 5;
	private static final int WAIT_TICKS = 60;

	private @Nullable Object key;
	private int clickedAt;

	/** Clicks the button for {@code key}. Returns true on the click that goes through with it. */
	boolean click(Object key, int tick) {
		if (!this.isWaiting(key, tick)) {
			this.key = key;
			this.clickedAt = tick;
			return false;
		}
		if (tick - this.clickedAt < DOUBLE_CLICK_TICKS) {
			return false;
		}
		this.key = null;
		return true;
	}

	boolean isWaiting(Object key, int tick) {
		return key.equals(this.key) && tick - this.clickedAt < WAIT_TICKS;
	}

	void cancel() {
		this.key = null;
	}
}
