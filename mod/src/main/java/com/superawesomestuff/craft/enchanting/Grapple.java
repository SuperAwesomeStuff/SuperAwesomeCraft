package com.superawesomestuff.craft.enchanting;

import com.superawesomestuff.craft.playtest.PlaytestLog;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Grapple, on fishing rods (docs/season-1/getting-around/README.md#grapple-fishing-rod-enchantment): the hook flies
 * straight and fast, sticks to the first block it hits, and using the rod again pulls the player to it. In water it
 * fishes as normal. The hook's side lives in {@code GrappleHookMixin}.
 */
public final class Grapple {
	/** How far the hook reaches, by level, in blocks. */
	public static final double[] RANGE = {0, 24, 40};
	/** How fast the hook flies, by level, in blocks a tick. */
	public static final double[] HOOK_SPEED = {0, 2.0, 3.0};
	/** The fastest the pull may throw the player, by level, in blocks a tick. */
	public static final double[] MAX_PULL = {0, 2.4, 3.2};
	/** Players' air drag and gravity, per tick. */
	private static final double DRAG = 0.91, GRAVITY = 0.08;

	private Grapple() {
	}

	/** The Grapple level of the rod the player is fishing with (main hand first, as vanilla), or 0. */
	public static int level(Player player) {
		ItemStack rod = player.getMainHandItem().is(Items.FISHING_ROD) ? player.getMainHandItem() : player.getOffhandItem();
		if (!rod.is(Items.FISHING_ROD)) {
			return 0;
		}
		return Math.min(ModEnchantments.level(player.level().registryAccess(), rod, ModEnchantments.GRAPPLE), RANGE.length - 1);
	}

	/** Ground friction on the first tick of a pull from standing (vanilla's 0.6 block friction times 0.91). */
	private static final double GROUND = 0.546;

	/**
	 * The throw that carries the player from where they stand to just past and above {@code anchor}, so a hook on a
	 * wall's face lands them on top: enough upward speed to rise over it, and enough sideways speed to cover the gap
	 * while rising, allowing for air drag (and ground friction on the first tick when standing).
	 */
	public static Vec3 pull(Vec3 from, Vec3 anchor, int level, boolean onGround) {
		Vec3 flat = new Vec3(anchor.x - from.x, 0, anchor.z - from.z);
		Vec3 past = flat.lengthSqr() > 1e-6 ? flat.normalize().scale(0.8) : Vec3.ZERO;
		Vec3 gap = anchor.add(past).add(0, 0.6, 0).subtract(from);
		double rise = Math.max(gap.y, 0) + 1.6;
		double up = Math.sqrt(2 * GRAVITY * rise) * 1.08;
		// Ticks to the top of the arc, at least a few so short pulls don't snap.
		double ticks = Math.max(up / GRAVITY, 6);
		double reach = onGround ? 1 + GROUND * (1 - Math.pow(DRAG, ticks - 1)) / (1 - DRAG) : (1 - Math.pow(DRAG, ticks)) / (1 - DRAG);
		Vec3 sideways = new Vec3(gap.x, 0, gap.z).scale(1 / reach);
		Vec3 velocity = sideways.add(0, gap.y < -1 ? 0.25 : up, 0);
		double max = MAX_PULL[Math.min(level, MAX_PULL.length - 1)];
		return velocity.length() > max ? velocity.scale(max / velocity.length()) : velocity;
	}

	/** Pulls the player toward the stuck hook. */
	public static void pullPlayer(Player player, Vec3 anchor, int level) {
		player.setDeltaMovement(pull(player.position(), anchor, level, player.onGround()));
		player.syncVelocity = true;
		PlaytestLog.count(player, "grapple_pulls", 1);
	}
}
