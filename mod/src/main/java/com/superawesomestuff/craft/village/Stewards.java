package com.superawesomestuff.craft.village;

import com.google.common.collect.ImmutableSet;
import com.google.gson.JsonObject;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.phys.AABB;

/**
 * The Steward (docs/season-1/villages/README.md#the-steward): a Villager whose job block is the bell, and players'
 * interface to the Village.
 *
 * <p>The bell is vanilla's meeting point, with 32 claims shared by every Villager that gossips there, so Stewards don't
 * come from vanilla's job claiming. Instead an unemployed adult near a bell with no Steward takes it, one Steward per
 * bell. From then on vanilla treats the bell as his job site: he works and strolls around it, and if the bell goes he
 * loses the job (Stewards stay level 1 so vanilla can fire them).
 */
public final class Stewards {
	public static final ResourceKey<VillagerProfession> KEY = ResourceKey.create(Registries.VILLAGER_PROFESSION, SuperAwesomeCraft.id("steward"));
	/** How far an unemployed Villager looks for a bell to take. */
	private static final int CLAIM_RANGE = 16;
	/** How often (in ticks) each unemployed Villager looks. */
	private static final int CLAIM_INTERVAL = 20;

	private Stewards() {
	}

	public static void init() {
		Registry.register(BuiltInRegistries.VILLAGER_PROFESSION, KEY, new VillagerProfession(
			Component.translatable("entity.superawesomecraft.villager.steward"),
			poi -> poi.is(PoiTypes.MEETING),
			poi -> false,
			ImmutableSet.of(),
			ImmutableSet.of(),
			null,
			new Int2ObjectOpenHashMap<>()
		));
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (entity instanceof Villager villager && isSteward(villager) && !villager.isBaby()) {
				if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
					StewardScreenSync.open(serverPlayer, serverLevel, villager);
				}
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}

	public static boolean isSteward(Villager villager) {
		return villager.getVillagerData().profession().is(KEY);
	}

	public static Optional<BlockPos> bellOf(Villager villager) {
		return villager.getBrain().getMemory(MemoryModuleType.JOB_SITE)
			.filter(pos -> pos.dimension().equals(villager.level().dimension()))
			.map(GlobalPos::pos);
	}

	/** Called every server tick for each Villager. */
	public static void tick(ServerLevel level, Villager villager) {
		if ((villager.tickCount + villager.getId()) % CLAIM_INTERVAL == 0) {
			tryTakeBell(level, villager);
		}
	}

	/**
	 * An unemployed adult near a bell with no Steward takes it. The bell comes first: a Villager who has only picked out a
	 * workstation (vanilla's potential job site, not yet his job) drops it for a bell whose Village has no Steward yet.
	 * Returns true if he became a Steward.
	 */
	public static boolean tryTakeBell(ServerLevel level, Villager villager) {
		if (!canTakeBell(villager)) {
			return false;
		}
		Optional<GlobalPos> workstation = villager.getBrain().getMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
		List<BlockPos> bells = level.getPoiManager()
			.findAll(poi -> poi.is(PoiTypes.MEETING), pos -> true, villager.blockPosition(), CLAIM_RANGE, PoiManager.Occupancy.ANY)
			.sorted(Comparator.comparingDouble(pos -> pos.distSqr(villager.blockPosition())))
			.toList();
		for (BlockPos bell : bells) {
			if (hasSteward(level, bell) || workstation.isPresent() && villageHasSteward(level, bell)) {
				continue;
			}
			Villages.Claim claim = Villages.claim(level, bell);
			if (claim == Villages.Claim.REFUSED) {
				// Shown to anyone nearby: the bell belongs to another Village and can't be used here.
				level.broadcastEntityEvent(villager, (byte) 13);
				refuseMessage(level, bell);
				continue;
			}
			workstation.ifPresent(site -> {
				// Let go of the workstation he'd picked, as vanilla does when a Villager gives up on one.
				ServerLevel siteLevel = level.getServer().getLevel(site.dimension());
				if (siteLevel != null) {
					siteLevel.getPoiManager().release(site.pos());
				}
				villager.getBrain().eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE);
			});
			become(level, villager, bell, claim);
			return true;
		}
		return false;
	}

	private static boolean canTakeBell(Villager villager) {
		return !villager.isBaby()
			&& villager.getVillagerData().profession().is(VillagerProfession.NONE)
			&& !villager.isSleeping()
			&& villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).isEmpty();
	}

	/** Whether the Village {@code bell} belongs to already has a Steward at any of its bells (or, unmarked, at this one). */
	public static boolean villageHasSteward(ServerLevel level, BlockPos bell) {
		VillageMark mark = Villages.markAt(level, bell);
		if (mark == null) {
			return hasSteward(level, bell);
		}
		return !level.getEntitiesOfClass(Villager.class, new AABB(bell).inflate(160, 96, 160), other -> {
			if (!other.isAlive() || !isSteward(other)) {
				return false;
			}
			Optional<BlockPos> theirs = bellOf(other);
			VillageMark theirMark = theirs.map(pos -> Villages.markAt(level, pos)).orElse(null);
			return theirMark != null && theirMark.id().equals(mark.id());
		}).isEmpty();
	}

	public static boolean hasSteward(ServerLevel level, BlockPos bell) {
		return !level.getEntitiesOfClass(Villager.class, new AABB(bell).inflate(48),
			other -> other.isAlive() && isSteward(other) && bellOf(other).filter(bell::equals).isPresent()).isEmpty();
	}

	private static void become(ServerLevel level, Villager villager, BlockPos bell, Villages.Claim claim) {
		Holder<VillagerProfession> steward = BuiltInRegistries.VILLAGER_PROFESSION.getOrThrow(KEY);
		// Take one of the bell's claims, as vanilla would for a job site, so releasing it later balances out.
		level.getPoiManager().take(poi -> poi.is(PoiTypes.MEETING), (poi, pos) -> pos.equals(bell), bell, 1);
		villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), bell));
		villager.setVillagerData(villager.getVillagerData().withProfession(steward).withLevel(1));
		villager.refreshBrain(level);
		level.broadcastEntityEvent(villager, (byte) 14);
		JsonObject data = new JsonObject();
		data.addProperty("claim", claim.name().toLowerCase());
		data.addProperty("x", bell.getX());
		data.addProperty("y", bell.getY());
		data.addProperty("z", bell.getZ());
		VillageMark mark = Villages.markAt(level, bell);
		if (mark != null) {
			data.addProperty("village", mark.id().toString());
		}
		PlaytestLog.worldEvent("steward_assigned", data);
	}

	private static void refuseMessage(ServerLevel level, BlockPos bell) {
		VillageMark mark = Villages.markAt(level, bell);
		Village covering = VillageMembers.villageCovering(level, bell, mark == null ? null : VillageData.get(level.getServer()).get(mark.id()));
		if (mark == null || covering == null) {
			return;
		}
		Component message = Component.translatable("superawesomecraft.village.bell_refused", mark.name(), covering.name);
		for (ServerPlayer player : level.getPlayers(p -> p.blockPosition().closerThan(bell, 16))) {
			player.sendSystemMessage(message);
		}
	}
}
