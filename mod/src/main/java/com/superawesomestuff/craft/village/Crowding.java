package com.superawesomestuff.craft.village;

import com.mojang.serialization.Codec;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Crowding (docs/season-1/villages/README.md#crowding): Villagers dislike sleeping packed together. Once a night, at
 * midnight, each Villager counts the others asleep within 6 blocks horizontally and 3 vertically. More than
 * {@link #ALLOWED} makes him crowded until the next night: +10% on what he sells per extra sleeper, up to +50%. A
 * Villager who isn't asleep at midnight (no bed, or he can't reach it) counts as fully crowded. Nights with a raid on
 * his Village don't count. It only ever raises what he sells, so it can't make a trade loop, and it never stops a
 * Villager counting for Prosperity.
 */
public final class Crowding {
	public static final int ALLOWED = 3;
	public static final int PER_EXTRA = 10;
	public static final int MAX = 50;
	private static final int HORIZONTAL = 6;
	private static final int VERTICAL = 3;
	/** Midnight. */
	private static final long CHECK_TIME = 18000;
	/** Each Villager's surcharge until the next check, in percent. */
	public static final AttachmentType<Integer> SURCHARGE = AttachmentRegistry.create(SuperAwesomeCraft.id("crowding"),
		builder -> builder.persistent(Codec.INT).copyOnDeath());
	private static final Map<ResourceKey<Level>, Long> LAST_CHECKED_DAY = new HashMap<>();

	private Crowding() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(Crowding::tick);
	}

	private static void tick(MinecraftServer server) {
		for (ServerLevel level : server.getAllLevels()) {
			long time = level.getOverworldClockTime();
			long day = Math.floorDiv(time, 24000L);
			long timeOfDay = Math.floorMod(time, 24000L);
			if (timeOfDay >= CHECK_TIME && timeOfDay < CHECK_TIME + 4000 && LAST_CHECKED_DAY.getOrDefault(level.dimension(), -1L) != day) {
				LAST_CHECKED_DAY.put(level.dimension(), day);
				checkAll(level);
			}
			if (server.getTickCount() % 100 == 0) {
				grumble(level);
			}
		}
	}

	/** Runs the night's check for every loaded Villager in {@code level}. */
	public static void checkAll(ServerLevel level) {
		for (Villager villager : level.getEntities(EntityTypeTest.forClass(Villager.class), Villager::isAlive)) {
			check(level, villager);
		}
	}

	public static void check(ServerLevel level, Villager villager) {
		if (villager.isBaby() || level.getRaidAt(villager.blockPosition()) != null) {
			return;
		}
		villager.setAttached(SURCHARGE, surcharge(level, villager));
	}

	/** The surcharge {@code villager} would get from tonight's check. */
	public static int surcharge(ServerLevel level, Villager villager) {
		if (!villager.isSleeping()) {
			return MAX;
		}
		List<Villager> neighbours = level.getEntitiesOfClass(Villager.class,
			new AABB(villager.blockPosition()).inflate(HORIZONTAL, VERTICAL, HORIZONTAL),
			other -> other != villager && other.isAlive() && other.isSleeping());
		return Math.min(MAX, Math.max(0, neighbours.size() - ALLOWED) * PER_EXTRA);
	}

	public static int surchargeOf(Villager villager) {
		return villager.getAttachedOrElse(SURCHARGE, 0);
	}

	/** How many Emeralds crowding adds to an offer: only what the Villager sells for Emeralds. */
	public static int extra(MerchantOffer offer, int percent) {
		if (percent <= 0 || !offer.getBaseCostA().is(Items.EMERALD)) {
			return 0;
		}
		return Math.round(offer.getBaseCostA().getCount() * percent / 100.0F);
	}

	/** Crowded Villagers grumble now and then, so it's visible. */
	private static void grumble(ServerLevel level) {
		for (Villager villager : level.getEntities(EntityTypeTest.forClass(Villager.class), v -> v.isAlive() && surchargeOf(v) > 0 && VillageTrades.trades(v))) {
			if (level.getRandom().nextInt(3) == 0) {
				level.sendParticles(ParticleTypes.ANGRY_VILLAGER, villager.getX(), villager.getEyeY() + 0.5, villager.getZ(), 1, 0.2, 0.1, 0.2, 0);
			}
		}
	}
}
