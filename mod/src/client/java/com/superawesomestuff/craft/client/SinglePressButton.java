package com.superawesomestuff.craft.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** A button that holding a key down presses only once. */
class SinglePressButton extends Button.Plain {
	/** How long to keep one off after a press when a double-click would do something else. */
	static final int REST_TICKS = 10;

	SinglePressButton(int x, int y, int width, int height, Component message, OnPress onPress) {
		super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return !event.repeat() && super.keyPressed(event);
	}
}
