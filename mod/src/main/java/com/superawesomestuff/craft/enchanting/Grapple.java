package com.superawesomestuff.craft.enchanting;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Grapple, on fishing rods (docs/season-1/getting-around/README.md#grapple-fishing-rod-enchantment): a rope. The hook
 * flies straight and fast and sticks to the first block it hits. The rope then holds the player at its length like a
 * pendulum: they swing, hold use to winch in slowly, hold sneak to let rope out, and jump to let go. In water it fishes
 * as normal. The hook's side is in {@code GrappleHookMixin}; the rope's physics run on the rider's client
 * ({@code GrappleRopeClient}), since the client moves its own player.
 */
public final class Grapple {
	/** How far the hook reaches and the longest the rope gets, by level, in blocks. */
	public static final double[] RANGE = {0, 24, 40};
	/** How fast the hook flies, by level, in blocks a tick. */
	public static final double[] HOOK_SPEED = {0, 2.0, 3.0};
	/** How fast the winch reels in or lets out, by level, in blocks a tick (4 and 6 blocks a second). */
	public static final double[] WINCH = {0, 0.2, 0.3};
	/** The shortest the rope gets. */
	public static final double MIN_LENGTH = 1.5;
	/** Where the rope holds the player: about their hands, above their feet. */
	public static final double HOLD_HEIGHT = 1.2;
	/** Swing push from the movement keys while hanging, on top of vanilla's air control. */
	public static final float PUMP = 0.03F;
	/** Air drag while swinging, in place of vanilla's 0.91, so a swing carries. */
	public static final double SWING_DRAG = 0.98;

	private Grapple() {
	}

	/** Sent by the rider's client when they jump to let go, so a quick tap is never missed between server ticks. */
	public record LetGo() implements CustomPacketPayload {
		public static final LetGo INSTANCE = new LetGo();
		public static final Type<LetGo> TYPE = new Type<>(SuperAwesomeCraft.id("grapple_let_go"));
		public static final StreamCodec<RegistryFriendlyByteBuf, LetGo> CODEC = StreamCodec.unit(INSTANCE);

		@Override
		public Type<LetGo> type() {
			return TYPE;
		}
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(LetGo.TYPE, LetGo.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(LetGo.TYPE, (payload, context) -> {
			FishingHook hook = context.player().fishing;
			if (GrappleRope.holding(hook) != null) {
				hook.discard();
			}
		});
	}

	/** The Grapple level of the rod the player is fishing with (main hand first, as vanilla), or 0. */
	public static int level(Player player) {
		ItemStack rod = player.getMainHandItem().is(Items.FISHING_ROD) ? player.getMainHandItem() : player.getOffhandItem();
		if (!rod.is(Items.FISHING_ROD)) {
			return 0;
		}
		return Math.min(ModEnchantments.level(player.level().registryAccess(), rod, ModEnchantments.GRAPPLE), RANGE.length - 1);
	}

	public static int clampLevel(int level) {
		return Math.max(1, Math.min(level, RANGE.length - 1));
	}

	/**
	 * One tick of the rope: if the hold point is further from the anchor than the rope is long, how far to move the
	 * player back in (toward the anchor), and their velocity with the outward part removed so they swing around it.
	 */
	public record Step(Vec3 correction, Vec3 velocity) {
	}

	public static Step rope(Vec3 hold, Vec3 velocity, Vec3 anchor, double length) {
		Vec3 out = hold.subtract(anchor);
		double distance = out.length();
		if (distance <= length || distance < 1e-6) {
			return new Step(Vec3.ZERO, velocity);
		}
		Vec3 dir = out.scale(1 / distance);
		Vec3 correction = dir.scale(length - distance);
		double outward = velocity.dot(dir);
		Vec3 swung = outward > 0 ? velocity.subtract(dir.scale(outward)) : velocity;
		return new Step(correction, swung);
	}
}
