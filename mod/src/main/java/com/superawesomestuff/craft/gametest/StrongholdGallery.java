package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.stronghold.StrongholdLayout;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Barrier;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Passage;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Room;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Spread;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Style;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Wing;
import com.superawesomestuff.craft.stronghold.StrongholdPiece;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

/**
 * Every hallway and room of the Nether Stronghold in rows on flat ground, each behind a sign with its name.
 * {@code tools/prism.py --gallery} makes a world of it. The command only exists when the mod runs from its source.
 */
public final class StrongholdGallery {
	/** The way each hallway climbs, cell by cell. */
	private static final int[] CLIMBS = {0, 0, 2, 0, -1, 0};

	private final ServerLevel level;
	private final int ground;

	private StrongholdGallery(ServerLevel level) {
		this.level = level;
		this.ground = level.getHeight(Heightmap.Types.WORLD_SURFACE, 0, 0);
	}

	public static void init() {
		if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
			CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> dispatcher.register(Commands.literal("stronghold_gallery")
				.executes(context -> {
					new StrongholdGallery(context.getSource().getLevel()).build();
					context.getSource().sendSuccess(() -> Component.literal("The gallery is ready"), false);
					return 1;
				})));
		}
	}

	private void build() {
		int x = 0, row = 60;
		for (Wing wing : Wing.values()) {
			for (Style style : wing.styles()) {
				hallway(wing, style, new BlockPos(x, ground, 0));
				x += 12;
			}
			int across = 0;
			for (Kind kind : kinds(wing)) {
				room(wing, kind, new BlockPos(across + kind.width(), ground, row + kind.length()));
				across += kind.width() * 2 + 12;
			}
			row += wing == Wing.WORKS ? 48 : 44;
		}
	}

	private static List<Kind> kinds(Wing wing) {
		return switch (wing) {
			case DEFENCES -> List.of(Kind.ENTRANCE, Kind.WARNING_HALL, Kind.GUARD_HALL, Kind.MUSTER_HALL, Kind.ARMOURY);
			case QUARTERS -> List.of(Kind.STAIRWELL, Kind.BARRACKS, Kind.MESS_HALL, Kind.KITCHEN, Kind.LIBRARY, Kind.SHRINE);
			case WORKS -> List.of(Kind.GALLERY_HALL, Kind.CELLS, Kind.CRYPT, Kind.LABORATORY, Kind.FORGE, Kind.CISTERN, Kind.STOREROOM, Kind.TREASURY);
			case BREACH -> List.of(Kind.FALLEN_HALL, Kind.CHASM, Kind.FUNGUS_GARDEN, Kind.LAST_STAND, Kind.PORTAL_ROOM);
		};
	}

	private void hallway(Wing wing, Style style, BlockPos start) {
		List<Passage> cells = new ArrayList<>();
		BlockPos at = start.south(2);
		for (int i = 0; i < CLIMBS.length; i++) {
			cells.add(new Passage(at, Set.of(Direction.NORTH, Direction.SOUTH), Set.of(), Barrier.NONE, wing, style, Direction.SOUTH, CLIMBS[i], i, CLIMBS.length));
			at = at.south(5).above(CLIMBS[i]);
		}
		draw(List.of(), cells);
		int out = at.getZ() - 2;
		clear(start.offset(-1, 0, -1), start.offset(1, 3, -1));
		clear(new BlockPos(start.getX() - 1, at.getY(), out), new BlockPos(start.getX() + 1, at.getY() + 3, out));
		sign(start.offset(2, 0, -3), wing, style.name());
	}

	private void room(Wing wing, Kind kind, BlockPos middle) {
		Set<Direction> back = Set.of(Direction.NORTH);
		Room room = new Room(kind, middle, Direction.SOUTH, kind == Kind.WARNING_HALL ? Set.of(Direction.NORTH, Direction.SOUTH) : back, kind.spans() ? back : Set.of(), wing);
		draw(List.of(room), List.of());
		sign(middle.offset(3, 0, -kind.length() - 6), wing, kind.name());
	}

	private void draw(List<Room> rooms, List<Passage> passages) {
		// Far from any portal, so only the lowest floor is overgrown.
		Spread spread = new Spread(new BlockPos(0, ground, -100_000), 1);
		Room first = new Room(Kind.ENTRANCE, new BlockPos(0, ground, 0), Direction.SOUTH, Set.of(), Set.of(), Wing.DEFENCES);
		List<Room> all = rooms.isEmpty() ? List.of(first) : rooms;
		List<StrongholdPiece> pieces = StrongholdPiece.of(new StrongholdLayout(new BlockPos(0, ground + 40, 0), all, passages, List.of(), List.of(), spread), 7).stream()
			.map(piece -> (StrongholdPiece) piece).filter(piece -> rooms.isEmpty() ? piece.passage().isPresent() : piece.room().isPresent()).toList();
		// Walls have gaps where there was air before, as if it were a cave.
		for (StructurePiece piece : pieces) {
			BoundingBox box = piece.getBoundingBox();
			for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
				set(pos, Blocks.STONE);
			}
		}
		for (StructurePiece piece : pieces) {
			BoundingBox box = piece.getBoundingBox();
			piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), box,
				ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())), BlockPos.ZERO);
		}
	}

	private void clear(BlockPos from, BlockPos to) {
		BlockPos.betweenClosed(from, to).forEach(pos -> set(pos, Blocks.AIR));
	}

	private void set(BlockPos pos, Block block) {
		level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	/** Not with a command: those fail in chunks that aren't loaded, and most of the gallery's aren't. */
	private void sign(BlockPos pos, Wing wing, String name) {
		level.setBlock(pos, Blocks.SPRUCE_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 8), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		SignBlockEntity sign = (SignBlockEntity) level.getBlockEntity(pos);
		List<Component> lines = List.of(Component.literal(words(name)), Component.empty(), Component.literal(words(wing.name())), Component.empty());
		sign.setText(new SignText(lines, lines, DyeColor.WHITE, true), SignTextSlot.FRONT);
	}

	private static String words(String name) {
		return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT).replace('_', ' ');
	}
}
