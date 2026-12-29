package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.fishing.RodCast;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.FishingRodItem;
import org.jspecify.annotations.Nullable;

/**
 * One player's wind-up and cast of a fishing rod, as both views draw it: how far back the rod is, over time
 * (docs/season-1/getting-around/README.md). It winds back over the charge and, let go of, whips forward and settles.
 * Worked out from what every client already knows, so other players show it too.
 */
public final class RodWindUp {
	/** How far past rest the cast throws the rod forward, against 1 for fully wound back. */
	public static final float THROW = 0.6F;
	/** Ticks from letting go to the far end of the throw, and from there back to rest. */
	private static final float WHIP = 3;
	private static final float SETTLE = 7;

	/** The hand winding or casting, null when the rod is at rest. */
	private @Nullable InteractionHand hand;
	/** Ticks of charge while winding, ticks since letting go while casting. */
	private int ticks;
	private boolean casting;
	/** How far back the rod was when it was let go. */
	private float from;

	/**
	 * What to draw: {@code wound} is 1 fully wound back, 0 at rest and {@code -THROW} thrown furthest forward.
	 */
	public record Pose(HumanoidArm arm, float wound, boolean casting) {
	}

	/** Once a tick, after the player's own. */
	public void tick(AbstractClientPlayer player) {
		if (player.isUsingItem() && player.getUseItem().getItem() instanceof FishingRodItem) {
			hand = player.getUsedItemHand();
			ticks = player.getTicksUsingItem();
			casting = false;
		} else if (hand != null) {
			if (!(player.getItemInHand(hand).getItem() instanceof FishingRodItem)) {
				hand = null;
			} else if (!casting) {
				casting = true;
				from = winding(ticks);
				ticks = 0;
			} else if (++ticks >= WHIP + SETTLE) {
				hand = null;
			}
		}
	}

	public @Nullable Pose pose(AbstractClientPlayer player, float partialTicks) {
		if (hand == null) {
			return null;
		}
		float time = ticks + partialTicks;
		return new Pose(hand.asArm(player.getMainArm()), casting ? casting(time) : winding(time), casting);
	}

	/** Eased from rest to fully back over the charge, then held with a slight sway. */
	private static float winding(float time) {
		if (time <= RodCast.FULL_CHARGE) {
			return Mth.smoothstep(time / RodCast.FULL_CHARGE);
		}
		return 1 + 0.015F * Mth.sin((time - RodCast.FULL_CHARGE) * 0.3F);
	}

	private float casting(float time) {
		if (time < WHIP) {
			return Mth.lerp(Mth.smoothstep(time / WHIP), from, -THROW);
		}
		return Mth.lerp(Mth.smoothstep(Math.min(1, (time - WHIP) / SETTLE)), -THROW, 0);
	}
}
