package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.stronghold.NetherStronghold;
import com.superawesomestuff.craft.stronghold.StrongholdLayout;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Barrier;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Passage;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Room;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Stair;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Style;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Spread;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Wing;
import com.superawesomestuff.craft.stronghold.StrongholdPiece;
import com.superawesomestuff.craft.stronghold.StrongholdRings;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;

/** Run with {@code ./gradlew runGametest}. Covers the Nether Stronghold's Overworld side (docs/design-map.md). */
public class StrongholdTests {
	/** Rolling hills, 60 to 100 high. */
	private static int hills(int x, int z) {
		return 80 + (int) (Mth.sin(x / 30F) * 10 + Mth.cos(z / 23F) * 10);
	}

	@GameTest(maxTicks = 1200)
	public void everyLayoutFitsTogether(GameTestHelper helper) {
		Aside.run(helper, () -> everyLayoutFitsTogetherAside(helper));
	}

	private static void everyLayoutFitsTogetherAside(GameTestHelper helper) {
		List<Integer> rooms = new ArrayList<>(), passages = new ArrayList<>(), kinds = new ArrayList<>(), across = new ArrayList<>(), depth = new ArrayList<>(), stretches = new ArrayList<>(), steps = new ArrayList<>();
		Map<Style, List<Integer>> styles = new TreeMap<>();
		for (int seed = 0; seed < 300; seed++) {
			StrongholdLayout layout = StrongholdLayout.create(8, 8, -64, RandomSource.create(seed), StrongholdTests::hills);
			String name = "seed " + seed;
			for (Kind kind : List.of(Kind.ENTRANCE, Kind.WARNING_HALL, Kind.LAST_STAND)) {
				helper.assertValueEqual((int) layout.rooms().stream().filter(r -> r.kind() == kind).count(), 1, name + ": " + kind);
			}
			Room portal = portal(layout);
			helper.assertValueEqual(portal.doors(), Set.of(portal.inward().getOpposite()), name + ": the portal's doors");
			helper.assertTrue(layout.passages().stream().filter(p -> p.barrier() != Barrier.NONE).count() >= 4, name + ": too few barriers");
			BoundingBox all = null;
			List<StructurePiece> pieces = StrongholdPiece.of(layout, seed);
			List<StrongholdPiece> inRooms = pieces.stream().map(p -> (StrongholdPiece) p).filter(p -> p.room().isPresent()).toList();
			for (int a = 0; a < inRooms.size(); a++) {
				for (int b = a + 1; b < inRooms.size(); b++) {
					Room one = inRooms.get(a).room().orElseThrow(), other = inRooms.get(b).room().orElseThrow();
					boolean stacked = one.center().getX() == other.center().getX() && one.center().getZ() == other.center().getZ();
					// Floors may share the layer between them, so leave out the top one.
					BoundingBox lower = trimmed(inRooms.get(a).getBoundingBox()), upper = trimmed(inRooms.get(b).getBoundingBox());
					helper.assertTrue(stacked || !lower.intersects(upper), name + ": " + one + " overlaps " + other);
				}
			}
			for (StructurePiece piece : withoutPillars(pieces.subList(1, pieces.size()))) {
				all = all == null ? piece.getBoundingBox() : BoundingBox.encapsulating(all, piece.getBoundingBox());
			}
			// Structures only reach 8 chunks from the chunk they start in.
			helper.assertTrue(all.minX() >= -128 && all.minZ() >= -128 && all.maxX() < 144 && all.maxZ() < 144 && all.minY() > -64, name + ": out of reach, " + all);
			for (StrongholdPiece piece : inRooms) {
				BoundingBox box = piece.getBoundingBox();
				helper.assertTrue(box.maxY() < hills(box.minX(), box.minZ()) - 3, name + ": " + piece.room() + " is underground");
			}
			rooms.add(layout.rooms().size());
			passages.add(layout.passages().size());
			kinds.add((int) layout.rooms().stream().map(Room::kind).distinct().count());
			across.add(Math.max(all.getXSpan(), all.getZSpan()));
			depth.add(hills(8, 8) - portal.center().getY());
			int longest = layout.passages().stream().mapToInt(Passage::count).max().orElseThrow();
			helper.assertTrue(longest <= 9, name + ": a hallway of " + longest * 5 + " blocks");
			stretches.add(longest);
			for (Style style : Style.values()) {
				styles.computeIfAbsent(style, s -> new ArrayList<>()).add((int) layout.passages().stream().filter(p -> p.style() == style && p.count() > 0 && p.index() == 0).count());
			}
			for (Style style : List.of(Style.BAFFLES, Style.CULVERT)) {
				helper.assertTrue(styles.get(style).getLast() <= 2, name + ": too many hallways of " + style);
			}
			steps.add((int) layout.passages().stream().filter(p -> p.climb() != 0).count());
			helper.assertTrue(steps.getLast() >= 5, name + ": the floors are too flat");
			helper.assertValueEqual((int) layout.rooms().stream().filter(r -> r.kind().spans() && !r.doors().isEmpty() && !r.upper().isEmpty()).count(), 2, name + ": rooms with two floors");
		}
		SuperAwesomeCraft.LOGGER.info("Rooms {}, kinds {}, passages {}, blocks across {}, portal depth {}, longest stretch {}, stretches with steps {}", spread(rooms), spread(kinds), spread(passages), spread(across), spread(depth), spread(stretches), spread(steps));
		styles.forEach((style, made) -> SuperAwesomeCraft.LOGGER.info("Hallways of {}: {}", style, spread(made)));
	}

	private static BoundingBox trimmed(BoundingBox box) {
		return new BoundingBox(box.minX(), box.minY() + 1, box.minZ(), box.maxX(), box.maxY() - 2, box.maxZ());
	}

	private static String spread(List<Integer> values) {
		values.sort(null);
		return values.get(values.size() / 2) + " (" + values.getFirst() + " to " + values.getLast() + ")";
	}

	private static Room portal(StrongholdLayout layout) {
		return layout.rooms().stream().filter(r -> r.kind() == Kind.PORTAL_ROOM).findFirst().orElseThrow();
	}

	@GameTest(maxTicks = 1200)
	public void ringsSitBetweenVanillasInRealWorlds(GameTestHelper helper) {
		Aside.run(helper, () -> ringsSitBetweenVanillasInRealWorldsAside(helper));
	}

	private static void ringsSitBetweenVanillasInRealWorldsAside(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		var overworld = (NoiseBasedChunkGenerator) registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.NORMAL)
			.value().createWorldDimensions().overworld();
		var sets = registries.lookupOrThrow(Registries.STRUCTURE_SET);
		var ours = (StrongholdRings) sets.getOrThrow(NetherStronghold.SET).value().placement();
		var vanilla = (ConcentricRingsStructurePlacement) sets.getOrThrow(BuiltinStructureSets.STRONGHOLDS).value().placement();
		for (long seed = 1; seed <= 12; seed++) {
			var random = RandomState.createForTesting(registries.lookupOrThrow(Registries.NOISE), seed, overworld.generatorSettings().value());
			var state = overworld.createState(sets, random, seed);
			List<ChunkPos> nether = state.getRingPositionsFor(ours);
			List<ChunkPos> end = state.getRingPositionsFor(vanilla);
			helper.assertValueEqual(nether.size(), 4, "Nether Strongholds");
			helper.assertValueEqual(end.size(), 128, "vanilla's Strongholds");
			// A biome search can move one by up to 112 blocks each way.
			for (ChunkPos pos : nether) {
				var biome = overworld.getBiomeSource().findBiomeHorizontal(pos.getMiddleBlockX(), 0, pos.getMiddleBlockZ(), 16, ours.preferredBiomes()::contains, RandomSource.create(0), random);
				helper.assertTrue(biome != null, "seed " + seed + ": a fort at " + pos + " isn't on good land");
			}
			helper.assertTrue(distance(nether.getFirst()) <= 500 + 170, "seed " + seed + ": the first is " + distance(nether.getFirst()) + " blocks out");
			for (ChunkPos pos : nether.subList(1, 4)) {
				helper.assertTrue(distance(pos) >= 2000 - 170 && distance(pos) <= 3500 + 170, "seed " + seed + ": the second ring is " + distance(pos) + " out");
				for (ChunkPos other : end) {
					helper.assertTrue(Math.hypot(pos.x() - other.x(), pos.z() - other.z()) * 16 > 1000, "seed " + seed + ": too close to one of vanilla's");
				}
			}
		}
	}

	private static double distance(ChunkPos pos) {
		return Math.hypot(pos.getMiddleBlockX(), pos.getMiddleBlockZ());
	}

	@GameTest(maxTicks = 1200)
	public void fortIsWholeAndLeadsToThePortal(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		int x = 6008, z = 6008;
		StrongholdLayout layout = StrongholdLayout.create(x, z, level.getMinY(), RandomSource.create(7), (gx, gz) -> 100);
		List<StructurePiece> pieces = StrongholdPiece.of(layout, 7);
		BoundingBox all = pieces.getFirst().getBoundingBox();
		for (StructurePiece piece : withoutPillars(pieces)) {
			all = BoundingBox.encapsulating(all, piece.getBoundingBox());
		}
		List<ChunkPos> chunks = ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(all.minX(), 0, all.minZ())),
			ChunkPos.containing(new BlockPos(all.maxX(), 0, all.maxZ()))).toList();
		ArenaGallery.preload(level, chunks);
		chunks.forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), true));

		// Solid ground, so that anything a piece forgets to draw or dig out shows up, whatever an earlier run left here.
		for (BlockPos pos : BlockPos.betweenClosed(all.minX(), all.minY(), all.minZ(), all.maxX(), 100, all.maxZ())) {
			level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}

		// Chunk by chunk, as a world generates it.
		for (ChunkPos chunk : chunks) {
			draw(level, pieces, new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxY(), chunk.getMaxBlockZ()));
		}
		// By BlockPos.asLong(): the hash codes of a million neighbouring BlockPos collide, which takes seconds.
		Long2ObjectMap<Block> byChunk = new Long2ObjectOpenHashMap<>();
		BlockPos.betweenClosed(all.minX(), all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ())
			.forEach(pos -> byChunk.put(pos.asLong(), level.getBlockState(pos).getBlock()));
		int piglins = level.getEntitiesOfClass(ZombifiedPiglin.class, AABB.of(all)).size();
		helper.assertTrue(piglins >= 4 && piglins <= 14, "zombified piglins wander the fort, got " + piglins);
		helper.assertTrue(level.getEntitiesOfClass(ZombifiedPiglin.class, AABB.of(all)).stream().allMatch(p -> p.isPersistenceRequired() && !p.isAngry()),
			"they stay, and leave players alone");

		// All at once has to give the same blocks, or parts would be cut off at chunk borders.
		draw(level, pieces, all.inflatedBy(16));
		byChunk.forEach((at, block) -> {
			BlockPos pos = BlockPos.of(at);
			if (!level.getBlockState(pos).is(block)) {
				helper.fail("drawn differently at a chunk border: " + block + " or " + level.getBlockState(pos).getBlock() + " at " + pos);
			}
		});

		Set<Block> used = Set.copyOf(byChunk.values());
		for (Block block : List.of(Blocks.SOUL_SOIL, Blocks.SOUL_SAND, Blocks.SOUL_CAMPFIRE, Blocks.NETHER_WART, Blocks.GLOWSTONE, Blocks.QUARTZ_BLOCK, Blocks.NETHER_PORTAL, Blocks.BEDROCK)) {
			helper.assertFalse(used.contains(block), "the fort gives away " + block);
		}
		int barrels = (int) byChunk.values().stream().filter(b -> b == Blocks.BARREL).count();
		helper.assertTrue(barrels <= 8, "too many barrels: " + barrels);
		long chests = byChunk.long2ObjectEntrySet().stream().filter(e -> e.getValue() == Blocks.CHEST)
			.filter(e -> level.getBlockEntity(BlockPos.of(e.getLongKey())) instanceof ChestBlockEntity chest && chest.getLootTable() != null).count();
		helper.assertTrue(chests >= 2 && chests <= 20, "chests with loot: " + chests);
		for (var entry : byChunk.long2ObjectEntrySet()) {
			if (entry.getValue() instanceof EntityBlock && level.getBlockEntity(BlockPos.of(entry.getLongKey())) instanceof ChestBlockEntity chest && chest.getLootTable() != null) {
				helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(chest.getLootTable()) != LootTable.EMPTY, "no loot table called " + chest.getLootTable());
			}
		}

		for (StructurePiece piece : pieces) {
			((StrongholdPiece) piece).room().ifPresent(room -> {
				StructureLook look = StructureLook.measure(level, piece.getBoundingBox());
				SuperAwesomeCraft.LOGGER.info("{}: {}", room.kind(), look);
				// Five is one bay: a niche and its pier. The treasury is only seven wide.
				helper.assertTrue(look.flatRun() <= (room.kind() == Kind.TREASURY ? 7 : 5), room.kind() + " has long flat walls: " + look);
				helper.assertTrue(look.sameNext() >= 0.5, room.kind() + " mixes blocks at random: " + look);
			});
		}

		int gates = 0;
		for (Passage passage : layout.passages()) {
			if (passage.barrier() == Barrier.GATE) {
				gates++;
				BlockPos middle = passage.center().relative(passage.ahead(), -2);
				for (BlockPos pos : BlockPos.betweenClosed(middle.relative(passage.ahead().getClockWise(), -1), middle.relative(passage.ahead().getClockWise()).above(3))) {
					helper.assertTrue(level.getBlockState(pos).is(Blocks.IRON_BARS), "a gap in the gate at " + pos + ", " + level.getBlockState(pos));
				}
			}
		}
		helper.assertTrue(gates > 0, "no gates");

		Map<BlockPos, Integer> light = light(level, all);
		int dark = 0, spots = 0;
		for (StructurePiece piece : withoutPillars(pieces.subList(1, pieces.size()))) {
			int darkHere = 0, here = 0;
			BoundingBox box = piece.getBoundingBox();
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir() && blocks(level, pos.below())) {
					here++;
					darkHere += light.containsKey(pos) ? 0 : 1;
				}
			}
			dark += darkHere;
			spots += here;
			String share = here == 0 ? "" : darkHere * 100 / here + "% dark";
			((StrongholdPiece) piece).room().ifPresent(room -> SuperAwesomeCraft.LOGGER.info("{}: {}", room.kind(), share));
		}
		SuperAwesomeCraft.LOGGER.info("Fort: {}% of the floor is dark enough for monsters", dark * 100 / spots);
		helper.assertTrue(dark * 100 / spots >= 60, "the fort is too well lit: only " + dark * 100 / spots + "% is dark");

		Map<BlockPos, Integer> digs = digsNeeded(level, layout, layout.rooms().getFirst().center().offset(7, 0, 0));
		for (Room room : layout.rooms()) {
			int dug = digs(digs, room.center(), room, room.doors());
			if (room.kind().spans()) {
				int up = digs(digs, room.center().above(FLOOR), room, room.upper());
				helper.assertTrue(up <= 40, up + " blocks to dig to reach the upper floor of " + room);
				int inside = digs(digsNeeded(level, new StrongholdLayout(layout.entrance(), List.of(room), List.of(), List.of(), List.of(), layout.spread()),
					room.center().relative(room.doors().iterator().next(), room.reach(room.doors().iterator().next()) - 1)), room.center().above(FLOOR), room, room.upper());
				helper.assertTrue(inside <= 4, inside + " blocks to dig to climb " + room);
			}
			SuperAwesomeCraft.LOGGER.info("{}: {} blocks to dig", room.kind(), dug);
			helper.assertTrue(dug <= 40, dug + " blocks to dig to reach " + room);
			helper.assertTrue(room.kind() != Kind.PORTAL_ROOM || dug >= 4, "barriers slow players down: " + dug + " blocks to dig");
		}

		level.getEntitiesOfClass(ZombifiedPiglin.class, AABB.of(all)).forEach(ZombifiedPiglin::discard);
		chunks.forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), false));
		helper.succeed();
	}

	/** Everything is drawn in mid-air, as if the whole fort were in one great cave. */
	@GameTest(maxTicks = 1200)
	public void cavesLeaveTheFloors(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		StrongholdLayout layout = StrongholdLayout.create(7008, 6008, level.getMinY(), RandomSource.create(11), (gx, gz) -> 100);
		int whole = 0, floor = 0;
		for (StructurePiece piece : StrongholdPiece.of(layout, 11)) {
			var part = (StrongholdPiece) piece;
			if (part.room().isEmpty() && part.passage().isEmpty()) {
				continue;
			}
			BoundingBox box = piece.getBoundingBox();
			BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
				.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
			draw(level, List.of(piece), box);
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				if (level.getBlockState(pos).is(Blocks.IRON_CHAIN)) {
					helper.assertFalse(level.getBlockState(pos.above()).isAir(), "a chain hangs from nothing at " + pos + " in " + part.room() + part.passage());
				} else if (level.getBlockState(pos).is(Blocks.IRON_BARS)) {
					helper.assertTrue(Direction.stream().anyMatch(side -> !level.getBlockState(pos.relative(side)).isAir()), "bars float at " + pos + " in " + part.room() + part.passage());
				}
			}
			for (BlockPos foot : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.minY(), box.maxZ())) {
				// Where a patch of floor is gone, the ceiling is the lowest thing left.
				IntStream.rangeClosed(0, 4).mapToObj(foot::above).filter(pos -> !level.getBlockState(pos).isAir()).findFirst().ifPresent(pos ->
					helper.assertFalse(level.getBlockState(pos).ignitedByLava(), "wood shows from under " + part.room() + part.passage() + " at " + pos));
			}
			if (part.passage().isPresent()) {
				Passage passage = part.passage().get();
				BlockPos middle = passage.center();
				for (Direction side : passage.open()) {
					for (int out = 0; out <= 2 && passage.climb() == 0 && passage.style() != Style.CULVERT; out++) {
						helper.assertTrue(blocks(level, middle.relative(side, out).below()), "a hole in the way through " + passage);
					}
				}
			} else {
				Room room = part.room().orElseThrow();
				if (room.kind() == Kind.CHASM) {
					continue;
				}
				int x = room.reach(Direction.EAST) - 1, z = room.reach(Direction.SOUTH) - 1;
				for (BlockPos pos : BlockPos.betweenClosed(room.center().offset(-x, 0, -z), room.center().offset(x, 0, z))) {
					floor++;
					whole += IntStream.rangeClosed(-3, 3).anyMatch(up -> !level.getBlockState(pos.above(up)).isAir()) ? 1 : 0;
				}
			}
		}
		SuperAwesomeCraft.LOGGER.info("In caves {}% of the floors is whole", whole * 100 / floor);
		helper.assertTrue(whole * 100 / floor >= 90, "caves take too much of the floors: " + whole * 100 / floor + "% is left");
		helper.succeed();
	}

	/** From the first room to right under the slab, whatever the height of the shaft. */
	@GameTest
	public void theWayInCanBeClimbed(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int extra = 0; extra < 3; extra++) {
			Room room = new Room(Kind.ENTRANCE, new BlockPos(8008 + extra * 48, 20, 6008), Direction.SOUTH, Set.of(Direction.NORTH), Set.of(), Wing.DEFENCES);
			BlockPos c = room.center();
			StrongholdLayout layout = new StrongholdLayout(c.above(40 + extra), List.of(room), List.of(), List.of(), List.of(), new Spread(new BlockPos(0, 0, 0), 1));
			for (BlockPos pos : BlockPos.betweenClosed(c.offset(-12, -4, -12), c.offset(12, 44, 12))) {
				level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
			List<StructurePiece> pieces = withoutPillars(StrongholdPiece.of(layout, 3));
			draw(level, pieces.subList(1, pieces.size()), new BoundingBox(c.getX() - 12, c.getY() - 4, c.getZ() - 12, c.getX() + 12, c.getY() + 44, c.getZ() + 12));
			Set<BlockPos> inside = new HashSet<>();
			fill(inside, c.offset(-7, 0, -7), c.offset(7, 6, 7));
			fill(inside, c.offset(-3, 0, -3), c.offset(3, 44, 3));
			Map<BlockPos, Integer> digs = digsNeeded(level, inside, c.offset(7, 0, 0));
			int top = digs.keySet().stream().filter(pos -> digs.get(pos) == 0).mapToInt(BlockPos::getY).max().orElseThrow();
			long landing = digs.keySet().stream().filter(pos -> digs.get(pos) == 0 && pos.getY() == top).count();
			int slab = c.getY() + 40 + extra;
			helper.assertTrue(slab - top <= 6, "the stairs stop " + (slab - top) + " blocks under the slab, with a shaft " + (40 + extra) + " high");
			helper.assertTrue(landing >= 12, "only " + landing + " blocks to stand on under the slab");
		}
		helper.succeed();
	}

	/** One over a cave 20 deep, and one in solid rock. */
	@GameTest
	public void pillarsReachTheCaveFloor(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Room room = new Room(Kind.TREASURY, new BlockPos(7508, 40, 6008), Direction.SOUTH, Set.of(Direction.NORTH), Set.of(), Wing.WORKS);
		StrongholdLayout layout = new StrongholdLayout(room.center().above(40), List.of(room), List.of(), List.of(), List.of(), new Spread(new BlockPos(0, 0, 0), 1));
		BlockPos under = room.center().below(3);
		for (BlockPos pos : BlockPos.betweenClosed(under.offset(-8, -30, -8), under.offset(8, 12, 8))) {
			boolean cave = pos.getX() < under.getX() && pos.getY() > under.getY() - 20;
			level.setBlock(pos, (cave ? Blocks.AIR : Blocks.STONE).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		List<StructurePiece> pieces = StrongholdPiece.of(layout, 3);
		draw(level, pieces.subList(1, pieces.size() - 1), new BoundingBox(under.getX() - 8, under.getY() - 30, under.getZ() - 8, under.getX() + 8, under.getY() + 12, under.getZ() + 8));
		for (int down = 0; down < 20; down++) {
			helper.assertFalse(level.getBlockState(under.offset(-2, -down, -2)).isAir(), "the pillar stops " + down + " blocks down");
			helper.assertTrue(level.getBlockState(under.offset(3, -down, 3)).is(Blocks.STONE), "rock stays as it was");
		}
		helper.assertTrue(level.getBlockState(under.offset(-6, -10, 0)).isAir(), "the rest of the cave stays open");
		helper.succeed();
	}

	/** The middle of this room is sunken, so parts of its floor are lower than others. Caves took some of the floor as well. */
	@GameTest
	public void pillarsMeetTheFloorAbove(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int seed = 0; seed < 4; seed++) {
			Room room = new Room(Kind.LIBRARY, new BlockPos(8508 + seed * 48, 40, 6008), Direction.SOUTH, Set.of(Direction.NORTH), Set.of(), Wing.QUARTERS);
			BlockPos c = room.center();
			StrongholdLayout layout = new StrongholdLayout(c.above(40), List.of(room), List.of(), List.of(), List.of(), new Spread(new BlockPos(0, 0, 0), 1));
			for (BlockPos pos : BlockPos.betweenClosed(c.offset(-20, -20, -20), c.offset(20, 20, 20))) {
				level.setBlock(pos, (pos.getY() < c.getY() - 15 ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
			List<StructurePiece> pieces = StrongholdPiece.of(layout, seed);
			draw(level, pieces.subList(1, pieces.size() - 1), new BoundingBox(c.getX() - 20, c.getY() - 20, c.getZ() - 20, c.getX() + 20, c.getY() + 20, c.getZ() + 20));
			List<BlockPos> tops = pieces.stream().flatMap(piece -> ((StrongholdPiece) piece).pillarTop().stream()).toList();
			helper.assertTrue(tops.size() >= 5, "only " + tops.size() + " pillars");
			for (BlockPos top : tops) {
				helper.assertFalse(level.getBlockState(top).isAir(), "no pillar at " + top);
				for (BlockPos pos : BlockPos.betweenClosed(top.offset(-2, 1, -2), top.offset(2, 1, 2))) {
					helper.assertFalse(level.getBlockState(pos).isAir(), "a gap over the pillar at " + pos.subtract(c));
				}
			}
		}
		helper.succeed();
	}

	/** Light from blocks, worked out here because the game's own arrives a few ticks later. Dark spots are left out. */
	private static Map<BlockPos, Integer> light(ServerLevel level, BoundingBox box) {
		Map<BlockPos, Integer> light = new HashMap<>();
		List<BlockPos> bright = new ArrayList<>();
		BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()).forEach(pos -> {
			int glow = level.getBlockState(pos).getLightEmission();
			if (glow > 0) {
				light.put(pos.immutable(), glow);
				bright.add(pos.immutable());
			}
		});
		for (int i = 0; i < bright.size(); i++) {
			BlockPos pos = bright.get(i);
			for (Direction direction : Direction.values()) {
				BlockPos next = pos.relative(direction);
				int left = light.get(pos) - Math.max(1, level.getBlockState(next).getLightDampening());
				if (left > light.getOrDefault(next, 0)) {
					light.put(next, left);
					bright.add(next);
				}
			}
		}
		return light;
	}

	/** From one floor to the next, in a room with two. */
	private static final int FLOOR = 16;

	private static int digs(Map<BlockPos, Integer> digs, BlockPos middle, Room room, Set<Direction> doors) {
		return doors.stream().mapToInt(side -> digs.getOrDefault(middle.relative(side, room.reach(side) - 1), 999)).min().orElseThrow();
	}

	/** Pillars may reach far below the fort, and past the bottom of the world. */
	private static List<StructurePiece> withoutPillars(List<StructurePiece> pieces) {
		return pieces.stream().filter(piece -> ((StrongholdPiece) piece).pillarTop().isEmpty()).toList();
	}

	private static void draw(ServerLevel level, List<StructurePiece> pieces, BoundingBox box) {
		for (StructurePiece piece : pieces) {
			if (piece.getBoundingBox().intersects(box)) {
				piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), box,
					ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())), BlockPos.ZERO);
			}
		}
	}

	/** The fewest blocks a player has to break to walk to each spot without leaving the rooms and passages. */
	private static Map<BlockPos, Integer> digsNeeded(ServerLevel level, StrongholdLayout layout, BlockPos from) {
		return digsNeeded(level, inside(layout), from);
	}

	private static Set<BlockPos> inside(StrongholdLayout layout) {
		Set<BlockPos> inside = new HashSet<>();
		for (Room room : layout.rooms()) {
			BlockPos c = room.center();
			int x = room.reach(Direction.EAST), z = room.reach(Direction.SOUTH);
			fill(inside, c.offset(-x, 0, -z), c.offset(x, room.kind().spans() ? FLOOR + 5 : 11, z));
			for (Direction side : room.doors()) {
				hall(inside, c, side, room.reach(side) + 4, 3);
			}
			for (Direction side : room.upper()) {
				hall(inside, c.above(FLOOR), side, room.reach(side) + 4, 3);
			}
		}
		for (Passage passage : layout.passages()) {
			BlockPos low = passage.center().above(Math.min(0, passage.climb()));
			int height = 4 + Math.abs(passage.climb());
			// Some hallways are five wide, and the culvert's paths are at the sides.
			fill(inside, low.offset(-2, 0, -2), low.offset(2, height, 2));
		}
		for (Stair stair : layout.stairs()) {
			hall(inside, stair.top().below(stair.drop()), stair.down(), 19, stair.drop() + 4);
		}
		return inside;
	}

	private static Map<BlockPos, Integer> digsNeeded(ServerLevel level, Set<BlockPos> inside, BlockPos from) {
		Map<BlockPos, Integer> best = new HashMap<>();
		PriorityQueue<Map.Entry<BlockPos, Integer>> queue = new PriorityQueue<>(Map.Entry.comparingByValue());
		best.put(from, 0);
		queue.add(Map.entry(from, 0));
		while (!queue.isEmpty()) {
			var entry = queue.poll();
			BlockPos at = entry.getKey();
			if (entry.getValue() > best.get(at)) {
				continue;
			}
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				for (int up = 1; up >= -1; up--) {
					BlockPos next = at.relative(direction).above(up);
					if (!inside.contains(next) || !blocks(level, next.below())) {
						continue;
					}
					int cost = entry.getValue() + (blocks(level, next) ? 1 : 0) + (blocks(level, next.above()) ? 1 : 0)
						+ (up > 0 && blocks(level, at.above(2)) ? 1 : 0) + (up < 0 && blocks(level, next.above(2)) ? 1 : 0);
					if (cost < best.getOrDefault(next, Integer.MAX_VALUE)) {
						best.put(next, cost);
						queue.add(Map.entry(next, cost));
					}
				}
			}
		}
		return best;
	}

	/** Three wide, from the middle of something out to one side. */
	private static void hall(Set<BlockPos> inside, BlockPos from, Direction way, int length, int height) {
		Direction across = way.getClockWise();
		fill(inside, from.relative(across, -1), from.relative(way, length).relative(across, 1).above(height));
	}

	private static void fill(Set<BlockPos> inside, BlockPos a, BlockPos b) {
		BlockPos.betweenClosed(a, b).forEach(pos -> inside.add(pos.immutable()));
	}

	private static boolean blocks(ServerLevel level, BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}
}
