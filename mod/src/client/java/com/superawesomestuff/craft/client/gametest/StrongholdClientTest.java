package com.superawesomestuff.craft.client.gametest;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.stronghold.ArenaPortal;
import com.superawesomestuff.craft.stronghold.Island;
import com.superawesomestuff.craft.stronghold.NetherStronghold;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Passage;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Room;
import com.superawesomestuff.craft.stronghold.StrongholdPiece;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The Nether Stronghold nearest 0, 0 in an ordinary generated world (docs/season-1/nether-stronghold.md). {@code
 * StrongholdTests} covers its shape. This checks that a real world generates one, and takes pictures of every room.
 */
public class StrongholdClientTest implements FabricClientGameTest {
	/** Its fort is on a plain, and cuts through an ordinary amount of cave. Seed 5's is nearly all cave. */
	private static final String SEED = "34";
	/** Crying obsidian's glowing cracks. */
	private static final Pixels.Colour CRYING = (r, g, b) -> b > 110 && r > g * 1.6 && r < b && b > g * 2;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false)
			.adjustSettings(settings -> settings.setSeed(SEED)).create()) {
			for (String command : List.of("time set noon", "gamerule advance_time false", "weather clear", "gamemode spectator @a")) {
				game.getServer().runCommand(command);
			}
			Fort fort = game.getServer().computeOnServer(s -> generate(s.overworld()));
			Room[] rooms = fort.rooms().toArray(Room[]::new);
			BlockPos entrance = rooms[0].center();
			int surface = game.getServer().computeOnServer(s -> surface(s.overworld(), entrance));
			BlockPos slab = entrance.atY(surface);
			String prefix = "stronghold-";
			look(context, game, slab.offset(34, 18, 34), slab.above(6));
			context.runOnClient(client -> {
				client.gui.toastManager().clear();
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});
			context.takeScreenshot(prefix + "00-surface");
			BlockPos near = game.getServer().computeOnServer(s -> best(s.overworld(), slab.above(7), Stream.of(new int[] {-28, 10}, new int[] {28, -10}, new int[] {10, 28}, new int[] {-10, -28}, new int[] {21, 21}, new int[] {-21, -21})
				.map(at -> slab.offset(at[0], 0, at[1])).map(at -> at.atY(surface(s.overworld(), at) + 1)).toList()));
			look(context, game, near, slab.above(7));
			context.takeScreenshot(prefix + "01-surface-close");
			look(context, game, slab.offset(-30, 22, 10), slab.above(4));
			context.takeScreenshot(prefix + "01-surface-side");

			game.getServer().runCommand("effect give @a night_vision infinite 0 true");
			View stairs = game.getServer().computeOnServer(s -> stairTop(s.overworld(), slab));
			look(context, game, stairs.from(), stairs.at());
			context.takeScreenshot(prefix + "01-top-of-the-stairs");
			List<View> pillars = game.getServer().computeOnServer(s -> pillars(s.overworld(), fort.pillars()));
			for (int i = 0; i < Math.min(3, pillars.size()); i++) {
				look(context, game, pillars.get(i).from(), pillars.get(i).at());
				context.takeScreenshot(prefix + "pillar-" + i);
			}
			game.getServer().runCommand("effect clear @a");

			for (int i = 0; i < rooms.length; i++) {
				Room room = rooms[i];
				String name = prefix + "%02d-".formatted(i + 2) + room.kind().name().toLowerCase(Locale.ROOT).replace('_', '-');
				int high = room.kind().spans() ? 7 : room.kind() == Kind.TREASURY ? 1 : Math.min(room.kind().spring() - 2, 4);
				// Shallow rooms are seen from one end, with the far wall on the right.
				boolean shallow = room.kind().length() < room.kind().width() && room.kind().length() == 3;
				BlockPos at = shallow ? room.center().relative(room.inward().getClockWise(), 4).relative(room.inward(), 2).above(1)
					: room.center().relative(room.inward(), room.kind().length() / 4).above(high);
				look(context, game, game.getServer().computeOnServer(s -> shallow ? room.center().relative(room.inward().getClockWise(), -6).above(1) : eye(s.overworld(), room, at)), at);
				if (DARK.contains(room.kind())) {
					context.takeScreenshot(name + "-dark");
				}
				game.getServer().runCommand("effect give @a night_vision infinite 0 true");
				context.waitTicks(5);
				if (room.kind() == Kind.PORTAL_ROOM) {
					Pixels.shoot(context, name).shows("the crying obsidian frame", 40, CRYING);
				} else {
					context.takeScreenshot(name);
				}
				if (i % 5 == 1) {
					// Out of a door, at the passage.
					Direction out = room.doors().iterator().next();
					look(context, game, room.center().relative(out, room.reach(out)).above(1), room.center().relative(out, room.reach(out) + 9).above(1));
					context.takeScreenshot(name + "-door");
				}
				game.getServer().runCommand("effect clear @a");
			}
			game.getServer().runCommand("effect give @a night_vision infinite 0 true");
			for (Passage[] ends : corridors(fort.passages())) {
				look(context, game, ends[0].center().above(Math.max(0, ends[0].climb())), ends[1].center().above(1 + ends[1].climb()));
				context.takeScreenshot(prefix + "corridor-" + (ends[0].wing().name() + "-" + ends[0].style().name()).toLowerCase(Locale.ROOT));
			}
			goThrough(context, game, Stream.of(rooms).filter(room -> room.kind() == Kind.PORTAL_ROOM).findFirst().orElseThrow());
		}
	}

	/** Stands in the portal, as a player would, until it takes them to the arena. */
	private static void goThrough(ClientGameTestContext context, TestSingleplayerContext game, Room room) {
		BlockPos portal = room.center().above(2);
		game.getServer().runCommand("effect clear @a");
		game.getServer().runCommand("gamemode survival @a");
		look(context, game, portal, portal.relative(room.inward(), 4));
		int waited = 0;
		while (game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().level().dimension() != Level.NETHER)) {
			if (waited++ > 60) {
				throw new AssertionError("The fort's portal at " + portal + " doesn't lead anywhere");
			}
			context.waitTicks(5);
		}
		context.waitTicks(20);
		game.getConnection().waitForChunksRender();
		context.takeScreenshot("stronghold-through-the-portal");
		BlockPos at = game.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst().blockPosition());
		if (at.distManhattan(ArenaPortal.ARENA.offset(Island.ARRIVAL)) > 2) {
			throw new AssertionError("The fort's portal leads to " + at + ", not to the arena");
		}
	}

	/** Both ends of the longest stretch of each kind of hallway on each floor. */
	private static List<Passage[]> corridors(List<Passage> passages) {
		Map<BlockPos, Passage> at = passages.stream().collect(Collectors.toMap(Passage::center, p -> p));
		Map<String, Passage[]> longest = new TreeMap<>();
		for (Passage first : passages) {
			if (first.count() == 0 || first.index() > 0) {
				continue;
			}
			Passage last = first;
			while (last.index() < last.count() - 1) {
				last = at.get(last.center().relative(last.ahead(), 5).above(last.climb()));
			}
			Passage[] ends = {first, last};
			longest.merge(first.wing() + " " + first.style(), ends, (a, b) -> b[0].count() > a[0].count() ? b : a);
		}
		return List.copyOf(longest.values());
	}

	/** @param pillars the top of each place that gets a pillar if there's a cave under it */
	private record Fort(List<Room> rooms, List<Passage> passages, List<BlockPos> pillars) {
	}

	private record View(BlockPos from, BlockPos at) {
	}

	/** On the last landing, looking round the corner. */
	private static View stairTop(ServerLevel level, BlockPos slab) {
		BlockPos landing = slab.offset(3, -3, 3);
		while (!level.getBlockState(landing).isAir() || !level.getBlockState(landing.above()).isAir() || !blocks(level, landing.below())) {
			landing = landing.below();
		}
		BlockPos from = landing;
		return Stream.of(new BlockPos(-3, 0, 3), new BlockPos(3, 0, -3)).map(to -> new View(from, slab.atY(from.getY() - 1).offset(to)))
			.max(Comparator.comparingDouble(view -> sight(level, view.from().above(), view.at()))).orElseThrow();
	}

	/** The pillars that hang furthest down into a cave, longest first. */
	private static List<View> pillars(ServerLevel level, List<BlockPos> tops) {
		Map<View, Integer> lengths = new HashMap<>();
		for (BlockPos top : tops) {
			int length = 0;
			while (length < 48 && blocks(level, top.below(length)) && level.getBlockState(top.below(length).east(3)).isAir() && level.getBlockState(top.below(length).west(3)).isAir()) {
				length++;
			}
			if (length >= 4) {
				BlockPos middle = top.below(length / 2);
				lengths.put(new View(best(level, middle, Direction.Plane.HORIZONTAL.stream().flatMap(way -> Stream.of(6, 9, 12).map(far -> middle.relative(way, far).relative(way.getClockWise(), far / 2))).toList()), top), length);
			}
		}
		SuperAwesomeCraft.LOGGER.info("{} pillars in caves, {} blocks long", lengths.size(), lengths.values().stream().sorted().toList());
		return lengths.entrySet().stream().sorted(Map.Entry.<View, Integer>comparingByValue().reversed()).map(Map.Entry::getKey).toList();
	}

	private static boolean blocks(ServerLevel level, BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	private static final Set<Kind> DARK = Set.of(Kind.WARNING_HALL, Kind.PORTAL_ROOM, Kind.GALLERY_HALL, Kind.MESS_HALL, Kind.CELLS, Kind.FORGE);

	/** Somewhere to see the room from: near its back wall, wherever least stands in the way. */
	private static BlockPos eye(ServerLevel level, Room room, BlockPos at) {
		Kind kind = room.kind();
		Direction right = room.inward().getClockWise();
		int back = 1 - kind.length(), side = kind.width() - 2, up = 1;
		switch (kind) {
			case PORTAL_ROOM -> {
				side = 0;
				up = 5;
			}
			case WARNING_HALL, MUSTER_HALL, CISTERN, CELLS, TREASURY, BARRACKS -> side = 0;
			case FUNGUS_GARDEN -> side = 2;
			default -> { }
		}
		List<BlockPos> spots = new ArrayList<>();
		for (int across : side == 0 ? new int[] {0} : new int[] {side, -side, side - 2, 2 - side, 0}) {
			for (int higher = 0; higher < Math.min(4, kind.spring() - 1); higher++) {
				for (int closer = 0; closer <= (kind.length() > 3 ? 2 : 0); closer += 2) {
					spots.add(room.center().relative(room.inward(), back + closer).relative(right, across).above(up + higher));
				}
			}
		}
		return best(level, at, spots);
	}

	/** The spot with the longest clear view towards somewhere, and some room round it. */
	private static BlockPos best(ServerLevel level, BlockPos at, List<BlockPos> spots) {
		return spots.stream().max(Comparator.comparingDouble(spot -> sight(level, spot.above(), at))).orElseThrow();
	}

	private static double sight(ServerLevel level, BlockPos eye, BlockPos at) {
		if (!level.getBlockState(eye).isAir() || !level.getBlockState(eye.above()).isAir()) {
			return -1;
		}
		long room = BlockPos.betweenClosedStream(eye.offset(-1, 0, -1), eye.offset(1, 0, 1)).filter(pos -> level.getBlockState(pos).isAir()).count();
		Vec3 from = Vec3.atCenterOf(eye), ahead = Vec3.atCenterOf(at).subtract(from).normalize();
		double seen = 0;
		for (int turn = -40; turn <= 40; turn += 10) {
			for (int tilt = -20; tilt <= 20; tilt += 10) {
				Vec3 way = ahead.yRot(turn * Mth.DEG_TO_RAD).add(0, tilt / 57.0, 0).normalize();
				double far = 1;
				while (far < 30 && level.getBlockState(BlockPos.containing(from.add(way.scale(far)))).isAir()) {
					far += 0.5;
				}
				seen += far;
			}
		}
		return seen * room;
	}

	/** Finds the structure as {@code /locate} does, generates all of it, and gives its rooms, the way in first, and its passages. */
	private Fort generate(ServerLevel level) {
		var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(NetherStronghold.KEY);
		var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), BlockPos.ZERO, 100, false);
		if (found == null) {
			throw new AssertionError("The world has no Nether Stronghold");
		}
		ChunkPos start = ChunkPos.containing(found.getFirst());
		var pieces = level.getChunk(start.x(), start.z(), ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure.value()).getPieces();
		List<Room> rooms = pieces.stream().map(p -> ((StrongholdPiece) p).room()).flatMap(Optional::stream).toList();
		for (Room room : rooms) {
			level.getChunkAt(room.center());
		}
		Room portal = rooms.stream().filter(r -> r.kind() == Kind.PORTAL_ROOM).findFirst().orElseThrow();
		if (!level.getBlockState(portal.center().above()).is(Blocks.CRYING_OBSIDIAN)) {
			throw new AssertionError("The portal room at " + portal.center() + " didn't generate");
		}
		return new Fort(rooms, pieces.stream().map(p -> ((StrongholdPiece) p).passage()).flatMap(Optional::stream).toList(),
			pieces.stream().map(p -> ((StrongholdPiece) p).pillarTop()).flatMap(Optional::stream).toList());
	}

	private static int surface(ServerLevel level, BlockPos entrance) {
		return level.getHeight(Heightmap.Types.MOTION_BLOCKING, entrance.getX(), entrance.getZ());
	}

	private static void look(ClientGameTestContext context, TestSingleplayerContext game, BlockPos from, BlockPos at) {
		game.getServer().runCommand("tp @a %d.5 %d %d.5 facing %d.5 %d.5 %d.5".formatted(from.getX(), from.getY(), from.getZ(), at.getX(), at.getY(), at.getZ()));
		context.waitTicks(10);
		game.getConnection().waitForChunksRender();
	}
}
