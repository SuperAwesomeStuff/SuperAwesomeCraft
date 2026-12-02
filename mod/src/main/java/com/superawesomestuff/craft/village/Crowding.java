package com.superawesomestuff.craft.village;

import com.mojang.serialization.Codec;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.Optional;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.entity.EntityTypeTest;

/**
 * Crowding (docs/season-1/villages/README.md#crowding): Villagers dislike sleeping packed together. A Villager's
 * crowding comes from where his bed is: the other beds within 6 blocks horizontally and 3 vertically of it. More than
 * the allowed number raises what he sells by a set percent per extra bed, up to {@link #max}% (all in {@link VillageConfig}). A Villager with no
 * bed counts as fully crowded; vanilla already makes a Villager give up a bed he can't reach, so shutting him away from
 * it doesn't dodge this.
 *
 * <p>It's worked out live from the beds, not from who happens to be asleep at some moment, so skipping the night by
 * sleeping can't catch Villagers on their way to bed, and moving beds apart lowers prices straight away. It only ever
 * raises what he sells, so it can't make a trade loop, and it never stops a Villager counting for Prosperity.
 */
public final class Crowding {
	private static VillageConfig.CrowdingSettings settings() {
		return VillageConfig.get().crowding;
	}

	/** The most surcharge, in percent: also what a Villager with no bed pays (config: 50). */
	public static int max() {
		return settings().max;
	}
	/**
	 * Retired: crowding was once measured at midnight and stored here. Still registered so old saves load quietly; never
	 * read.
	 */
	@Deprecated
	public static final AttachmentType<Integer> SURCHARGE = AttachmentRegistry.create(SuperAwesomeCraft.id("crowding"),
		builder -> builder.persistent(Codec.INT).copyOnDeath());

	private Crowding() {
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(Crowding::tick);
	}

	private static void tick(MinecraftServer server) {
		if (server.getTickCount() % 100 != 0) {
			return;
		}
		for (ServerLevel level : server.getAllLevels()) {
			grumble(level);
		}
	}

	/** The bed {@code villager} has claimed, if it's in his dimension. */
	public static Optional<BlockPos> bed(Villager villager) {
		return villager.getBrain().getMemory(MemoryModuleType.HOME)
			.filter(home -> home.dimension().equals(villager.level().dimension()))
			.map(GlobalPos::pos);
	}

	/** How many other beds are close enough to {@code bed} to crowd it. */
	public static int bedsAround(ServerLevel level, BlockPos bed) {
		int horizontal = settings().horizontal;
		int vertical = settings().vertical;
		int radius = (int) Math.ceil(Math.sqrt(2.0 * horizontal * horizontal + vertical * vertical));
		return (int) level.getPoiManager().getInSquare(p -> p.is(PoiTypes.HOME), bed, radius, PoiManager.Occupancy.ANY)
			.map(record -> record.getPos())
			.filter(pos -> !pos.equals(bed) && Math.abs(pos.getY() - bed.getY()) <= vertical
				&& Math.abs(pos.getX() - bed.getX()) <= horizontal && Math.abs(pos.getZ() - bed.getZ()) <= horizontal)
			.count();
	}

	/** {@code villager}'s surcharge right now, in percent. */
	public static int surcharge(ServerLevel level, Villager villager) {
		if (villager.isBaby()) {
			return 0;
		}
		Optional<BlockPos> bed = bed(villager);
		if (bed.isEmpty()) {
			return max();
		}
		return Math.min(max(), Math.max(0, bedsAround(level, bed.get()) - settings().allowed) * settings().perExtra);
	}

	public static int surchargeOf(Villager villager) {
		return villager.level() instanceof ServerLevel level ? surcharge(level, villager) : 0;
	}

	/**
	 * A crowded Villager complains when someone goes to trade with him: he shakes his head with vanilla's "no" sound and
	 * angry particles, and the player gets a line in chat saying why his prices are up. Nothing if he isn't crowded.
	 */
	public static void complain(ServerLevel level, Villager villager, net.minecraft.server.level.ServerPlayer player) {
		int surcharge = surcharge(level, villager);
		if (surcharge <= 0) {
			return;
		}
		villager.setUnhappyCounter(40);
		level.playSound(null, villager.getX(), villager.getY(), villager.getZ(), net.minecraft.sounds.SoundEvents.VILLAGER_NO,
			villager.getSoundSource(), 1.0F, 1.0F);
		level.sendParticles(ParticleTypes.ANGRY_VILLAGER, villager.getX(), villager.getEyeY() + 0.4, villager.getZ(), 4, 0.35, 0.2, 0.35, 0);
		player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
			bed(villager).isEmpty() ? "superawesomecraft.crowding.trade_no_bed" : "superawesomecraft.crowding.trade", surcharge));
	}

	/** Crowded Villagers grumble now and then, so it's visible. */
	private static void grumble(ServerLevel level) {
		for (Villager villager : level.getEntities(EntityTypeTest.forClass(Villager.class), v -> v.isAlive() && VillageTrades.trades(v))) {
			if (level.getRandom().nextInt(3) == 0 && surcharge(level, villager) > 0) {
				level.sendParticles(ParticleTypes.ANGRY_VILLAGER, villager.getX(), villager.getEyeY() + 0.5, villager.getZ(), 1, 0.2, 0.1, 0.2, 0);
			}
		}
	}
}
