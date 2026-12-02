package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.village.build.Blueprints;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/**
 * Sizing a custom blueprint's box (docs/season-1/villages/README.md#the-builder): with both corners set, sneak and scroll
 * to grow (scroll up) or shrink (scroll down) the side of the box you're facing, a block per notch. The box can reach
 * into the air, so no marker blocks are needed, and anything in it counts, natural blocks included.
 */
public final class BlueprintScroll {
	private BlueprintScroll() {
	}

	/** Handles a scroll of {@code wheel} notches; true if it sized a box (so the hotbar slot stays put). */
	public static boolean scrolled(int wheel) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null || wheel == 0 || !minecraft.options.keyShift.isDown()) {
			return false;
		}
		Blueprints.Data data = Blueprints.data(Blueprints.held(minecraft.player));
		if (!data.blank() || data.cornerA().isEmpty() || data.cornerB().isEmpty()) {
			return false;
		}
		ClientPlayNetworking.send(new Blueprints.Nudge(minecraft.player.getNearestViewDirection(), wheel > 0 ? 1 : -1));
		return true;
	}
}
