package com.superawesomestuff.craft.village;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Who belongs to which Village (docs/season-1/villages/README.md#the-village-and-its-bell): Villagers whose claimed bed
 * or job site links to a marked bell, each within {@link #LINK} blocks of another. Where two Villages reach the same
 * Villager, the nearest marked bell wins. Only loaded Villagers count, which is fine: nobody is there to notice the rest.
 */
public final class VillageMembers {
	public static final int LINK = 32;
	/** How far from a bell to look for Villagers. Chains rarely stretch this far. */
	private static final int SEARCH = 160;

	/** A Village's reach: its members and the points (bell, beds, job sites) that extend it. */
	public record Reach(Set<Villager> members, List<BlockPos> points) {
		public boolean contains(BlockPos pos) {
			for (BlockPos point : this.points) {
				if (point.closerThan(pos, LINK)) {
					return true;
				}
			}
			return false;
		}
	}

	/** Counts for Prosperity: Villagers with a bed and a job, and how many different jobs they have. */
	public record Census(List<Villager> members, int withBedAndJob, int jobs) {
	}

	private VillageMembers() {
	}

	/** True if {@code village}'s marked bell is in place (and loaded) where its record says. */
	public static boolean bellInPlace(ServerLevel level, Village village) {
		if (!village.bell.dimension().equals(level.dimension()) || !level.isLoaded(village.bellPos())) {
			return false;
		}
		VillageMark mark = Villages.markAt(level, village.bellPos());
		return mark != null && mark.id().equals(village.id);
	}

	public static Reach reach(ServerLevel level, Village village) {
		if (!bellInPlace(level, village)) {
			return new Reach(Set.of(), List.of());
		}
		BlockPos bell = village.bellPos();
		List<Villager> candidates = level.getEntitiesOfClass(Villager.class, new AABB(bell).inflate(SEARCH, 96, SEARCH), Villager::isAlive);
		List<BlockPos> points = new ArrayList<>(List.of(bell));
		Set<Villager> members = new LinkedHashSet<>();
		Map<Villager, List<BlockPos>> pointsOf = new HashMap<>();
		for (Villager candidate : candidates) {
			pointsOf.put(candidate, points(level, candidate));
		}
		boolean grew = true;
		while (grew) {
			grew = false;
			for (Villager candidate : candidates) {
				if (members.contains(candidate)) {
					continue;
				}
				List<BlockPos> own = pointsOf.get(candidate);
				if (linked(own, points)) {
					members.add(candidate);
					points.addAll(own);
					grew = true;
				}
			}
		}
		return new Reach(members, points);
	}

	/** The members of {@code village}, after giving contested Villagers to the nearest marked bell. */
	public static Set<Villager> members(ServerLevel level, Village village) {
		Reach own = reach(level, village);
		if (own.members().isEmpty()) {
			return own.members();
		}
		List<Village> rivals = rivals(level, village);
		if (rivals.isEmpty()) {
			return own.members();
		}
		Map<Village, Reach> rivalReach = new HashMap<>();
		for (Village rival : rivals) {
			rivalReach.put(rival, reach(level, rival));
		}
		Set<Villager> result = new LinkedHashSet<>();
		for (Villager villager : own.members()) {
			BlockPos anchor = anchor(level, villager);
			double mine = anchor.distSqr(village.bellPos());
			boolean keep = true;
			for (Village rival : rivals) {
				if (rivalReach.get(rival).members().contains(villager) && anchor.distSqr(rival.bellPos()) < mine) {
					keep = false;
					break;
				}
			}
			if (keep) {
				result.add(villager);
			}
		}
		return result;
	}

	/** The Village {@code villager} belongs to, if any: of the Villages that reach them, the one with the nearest bell. */
	public static @Nullable Village villageOf(ServerLevel level, Villager villager) {
		Village best = null;
		double bestDistance = Double.MAX_VALUE;
		BlockPos anchor = anchor(level, villager);
		for (Village village : VillageData.get(level.getServer()).all()) {
			if (!village.bell.dimension().equals(level.dimension()) || !village.bellPos().closerThan(anchor, SEARCH)) {
				continue;
			}
			if (reach(level, village).members().contains(villager)) {
				double distance = anchor.distSqr(village.bellPos());
				if (distance < bestDistance) {
					best = village;
					bestDistance = distance;
				}
			}
		}
		return best;
	}

	/** How long (in ticks) a Villager's Village is remembered before it's worked out again. */
	private static final int CACHE_TICKS = 200;
	private record Cached(@Nullable UUID village, long tick) {
	}
	private static final Map<UUID, Cached> CACHE = new ConcurrentHashMap<>();

	/**
	 * {@link #villageOf}, remembered for a few seconds so frequent checks (every Villager's trades) stay cheap. A
	 * Village changing level shows up at most {@link #CACHE_TICKS} later.
	 */
	public static @Nullable Village cachedVillageOf(ServerLevel level, Villager villager) {
		long now = level.getGameTime();
		VillageData data = VillageData.get(level.getServer());
		Cached cached = CACHE.get(villager.getUUID());
		if (cached != null && now - cached.tick() < CACHE_TICKS && now >= cached.tick()) {
			return cached.village() == null ? null : data.get(cached.village());
		}
		Village village = villageOf(level, villager);
		CACHE.put(villager.getUUID(), new Cached(village == null ? null : village.id, now));
		return village;
	}

	/** Forgets every remembered Village, for example when the server stops or a Village changes. */
	public static void clearCache() {
		CACHE.clear();
	}

	/** A Village other than {@code except} whose reach covers {@code pos}, or null. */
	public static @Nullable Village villageCovering(ServerLevel level, BlockPos pos, @Nullable Village except) {
		for (Village village : VillageData.get(level.getServer()).all()) {
			if (village == except || !village.bell.dimension().equals(level.dimension()) || !village.bellPos().closerThan(pos, SEARCH * 2)) {
				continue;
			}
			if (reach(level, village).contains(pos)) {
				return village;
			}
		}
		return null;
	}

	public static Census census(ServerLevel level, Village village) {
		List<Villager> members = new ArrayList<>(members(level, village));
		int withBedAndJob = 0;
		Set<ResourceKey<VillagerProfession>> jobs = new HashSet<>();
		for (Villager villager : members) {
			if (hasBedAndJob(villager)) {
				withBedAndJob++;
				villager.getVillagerData().profession().unwrapKey().ifPresent(jobs::add);
			}
		}
		return new Census(members, withBedAndJob, jobs.size());
	}

	/** A Villager who has claimed a bed and a job site, as in vanilla. Nothing else is checked. */
	public static boolean hasBedAndJob(Villager villager) {
		Holder<VillagerProfession> profession = villager.getVillagerData().profession();
		return !villager.isBaby()
			&& !profession.is(VillagerProfession.NONE) && !profession.is(VillagerProfession.NITWIT)
			&& villager.getBrain().getMemory(MemoryModuleType.HOME).isPresent()
			&& villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).isPresent();
	}

	private static List<Village> rivals(ServerLevel level, Village village) {
		List<Village> rivals = new ArrayList<>();
		for (Village other : VillageData.get(level.getServer()).all()) {
			if (other != village && other.bell.dimension().equals(level.dimension()) && other.bellPos().closerThan(village.bellPos(), SEARCH * 2)) {
				rivals.add(other);
			}
		}
		return rivals;
	}

	private static List<BlockPos> points(ServerLevel level, Villager villager) {
		List<BlockPos> points = new ArrayList<>(2);
		add(points, level, villager.getBrain().getMemory(MemoryModuleType.HOME));
		add(points, level, villager.getBrain().getMemory(MemoryModuleType.JOB_SITE));
		return points;
	}

	private static void add(List<BlockPos> points, ServerLevel level, Optional<GlobalPos> memory) {
		memory.filter(pos -> pos.dimension().equals(level.dimension())).ifPresent(pos -> points.add(pos.pos()));
	}

	private static boolean linked(List<BlockPos> own, List<BlockPos> points) {
		for (BlockPos mine : own) {
			for (BlockPos point : points) {
				if (point.closerThan(mine, LINK)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Where a Villager "lives" for nearest-bell decisions: their job site, else their bed, else where they stand. */
	private static BlockPos anchor(ServerLevel level, Villager villager) {
		List<BlockPos> points = points(level, villager);
		return points.isEmpty() ? villager.blockPosition() : points.get(points.size() - 1);
	}
}
