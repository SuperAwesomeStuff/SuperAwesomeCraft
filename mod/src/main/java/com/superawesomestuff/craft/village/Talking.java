package com.superawesomestuff.craft.village;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import org.jspecify.annotations.Nullable;

/**
 * Keeps a Steward or Builder with the player whose screen is open, the way a vanilla Villager stays with the player
 * he's trading with: he walks up, stops within 2 blocks and looks at them, using vanilla's own trading behaviour.
 *
 * <p>Vanilla drops a Villager's trading player every tick if he has no trades, which the Steward and Builder don't.
 * Their brain runs before that check, so putting the player back at the end of each tick ({@link #tick}) means the
 * brain always sees them. It ends when the screen closes, or when the player leaves, dies or gets more than
 * {@link #RANGE} blocks away; the screen closes itself at the same distance.
 */
public final class Talking {
	/** How far the player can get before the conversation ends. Matches the client screen. */
	public static final double RANGE = 8.0;
	private static final Map<Villager, ServerPlayer> TALKING = new WeakHashMap<>();

	private Talking() {
	}

	/** {@code player} opened {@code villager}'s screen. Someone else's conversation isn't interrupted. */
	public static void start(Villager villager, ServerPlayer player) {
		ServerPlayer current = TALKING.get(villager);
		if (current != null && current != player && stillTalking(villager, current)) {
			return;
		}
		TALKING.put(villager, player);
		villager.setTradingPlayer(player);
	}

	/** {@code player} closed {@code villager}'s screen. */
	public static void stop(Villager villager, ServerPlayer player) {
		if (TALKING.get(villager) == player) {
			TALKING.remove(villager);
			if (villager.getTradingPlayer() == player) {
				villager.setTradingPlayer(null);
			}
		}
	}

	public static @Nullable ServerPlayer with(Villager villager) {
		return TALKING.get(villager);
	}

	private static boolean stillTalking(Villager villager, ServerPlayer player) {
		return villager.isAlive() && !villager.isSleeping() && player.isAlive() && !player.isRemoved() && player.level() == villager.level()
			&& player.distanceToSqr(villager) <= RANGE * RANGE;
	}

	/** Called at the end of every Villager's server tick, after vanilla may have dropped his trading player. */
	public static void tick(ServerLevel level, Villager villager) {
		ServerPlayer player = TALKING.get(villager);
		if (player == null) {
			return;
		}
		if (!stillTalking(villager, player)) {
			stop(villager, player);
			return;
		}
		if (villager.getTradingPlayer() != player) {
			villager.setTradingPlayer(player);
		}
	}
}
