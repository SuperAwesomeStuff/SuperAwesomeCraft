package com.superawesomestuff.craft.stronghold;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import java.lang.ref.SoftReference;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/** One part of a Nether Stronghold: the field on the surface, the way in, a room, a stretch of passage or a flight of stairs. {@link StrongholdRooms} and {@link StrongholdSurface} draw them. */
public class StrongholdPiece extends StructurePiece {
	public static final StructurePieceType TYPE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, SuperAwesomeCraft.id("nether_stronghold"),
		(StructurePieceType.ContextlessType) StrongholdPiece::new);

	/** What to draw. */
	sealed interface Part {
		/** The black slab over the entrance and the spikes around it. */
		record Field(BlockPos entrance, List<StrongholdLayout.Spike> spikes) implements Part {
		}

		/** A pillar down to the floor of a cave, if there is one. {@code top} is right under what it holds up. */
		record Support(BlockPos top) implements Part {
		}

		/** The spiral stairs from under the slab to the platform in the first room. */
		record WayIn(BlockPos bottom, int top) implements Part {
		}

		record InRoom(StrongholdLayout.Room room) implements Part {
		}

		record InPassage(StrongholdLayout.Passage passage) implements Part {
		}

		record InStair(StrongholdLayout.Stair stair) implements Part {
		}
	}

	/** What every part of one fort shares. */
	record Fort(long seed, StrongholdLayout.Spread spread) {
	}

	private static final Codec<StrongholdLayout.Kind> KIND = Codec.STRING.xmap(StrongholdLayout.Kind::valueOf, Enum::name);
	private static final Codec<StrongholdLayout.Wing> WING = Codec.STRING.xmap(StrongholdLayout.Wing::valueOf, Enum::name);
	private static final Codec<Set<Direction>> SIDES = Direction.CODEC.listOf().xmap(StrongholdPiece::sides, List::copyOf);
	private static final Codec<Fort> FORT = RecordCodecBuilder.create(i -> i.group(
		Codec.LONG.fieldOf("seed").forGetter(Fort::seed),
		BlockPos.CODEC.fieldOf("spread_from").forGetter(f -> f.spread().source()),
		Codec.FLOAT.fieldOf("spread_reach").forGetter(f -> f.spread().reach())
	).apply(i, (seed, source, reach) -> new Fort(seed, new StrongholdLayout.Spread(source, reach))));
	private static final Codec<StrongholdLayout.Spike> SPIKE = RecordCodecBuilder.create(i -> i.group(
		BlockPos.CODEC.fieldOf("root").forGetter(StrongholdLayout.Spike::root),
		BlockPos.CODEC.fieldOf("tip").forGetter(StrongholdLayout.Spike::tip),
		Codec.FLOAT.fieldOf("radius").forGetter(StrongholdLayout.Spike::radius)
	).apply(i, StrongholdLayout.Spike::new));
	private static final Codec<Part.Field> FIELD = RecordCodecBuilder.create(i -> i.group(
		BlockPos.CODEC.fieldOf("entrance").forGetter(Part.Field::entrance),
		SPIKE.listOf().fieldOf("spikes").forGetter(Part.Field::spikes)
	).apply(i, Part.Field::new));
	private static final Codec<Part.Support> SUPPORT = BlockPos.CODEC.fieldOf("top").xmap(Part.Support::new, Part.Support::top).codec();
	private static final Codec<Part.WayIn> WAY_IN = RecordCodecBuilder.create(i -> i.group(
		BlockPos.CODEC.fieldOf("bottom").forGetter(Part.WayIn::bottom),
		Codec.INT.fieldOf("top").forGetter(Part.WayIn::top)
	).apply(i, Part.WayIn::new));
	private static final Codec<Part.InRoom> ROOM = RecordCodecBuilder.create(i -> i.group(
		KIND.fieldOf("kind").forGetter(p -> p.room().kind()),
		BlockPos.CODEC.fieldOf("center").forGetter(p -> p.room().center()),
		Direction.CODEC.fieldOf("inward").forGetter(p -> p.room().inward()),
		SIDES.fieldOf("doors").forGetter(p -> p.room().doors()),
		SIDES.fieldOf("upper").forGetter(p -> p.room().upper()),
		WING.fieldOf("wing").forGetter(p -> p.room().wing())
	).apply(i, (kind, center, inward, doors, upper, wing) -> new Part.InRoom(new StrongholdLayout.Room(kind, center, inward, doors, upper, wing))));
	private static final Codec<Part.InPassage> PASSAGE = RecordCodecBuilder.create(i -> i.group(
		BlockPos.CODEC.fieldOf("center").forGetter(p -> p.passage().center()),
		SIDES.fieldOf("open").forGetter(p -> p.passage().open()),
		SIDES.fieldOf("tight").forGetter(p -> p.passage().tight()),
		Codec.STRING.xmap(StrongholdLayout.Barrier::valueOf, Enum::name).fieldOf("barrier").forGetter(p -> p.passage().barrier()),
		WING.fieldOf("wing").forGetter(p -> p.passage().wing()),
		Codec.STRING.xmap(StrongholdLayout.Style::valueOf, Enum::name).fieldOf("style").forGetter(p -> p.passage().style()),
		Direction.CODEC.fieldOf("ahead").forGetter(p -> p.passage().ahead()),
		Codec.INT.fieldOf("climb").forGetter(p -> p.passage().climb()),
		Codec.INT.fieldOf("index").forGetter(p -> p.passage().index()),
		Codec.INT.fieldOf("count").forGetter(p -> p.passage().count())
	).apply(i, (center, open, tight, barrier, wing, style, ahead, climb, index, count) ->
		new Part.InPassage(new StrongholdLayout.Passage(center, open, tight, barrier, wing, style, ahead, climb, index, count))));
	private static final Codec<Part.InStair> STAIR = RecordCodecBuilder.create(i -> i.group(
		BlockPos.CODEC.fieldOf("top").forGetter(p -> p.stair().top()),
		Direction.CODEC.fieldOf("down").forGetter(p -> p.stair().down()),
		Codec.INT.fieldOf("drop").forGetter(p -> p.stair().drop()),
		WING.fieldOf("wing").forGetter(p -> p.stair().wing())
	).apply(i, (top, down, drop, wing) -> new Part.InStair(new StrongholdLayout.Stair(top, down, drop, wing))));

	private final Part part;
	private final Fort fort;
	/** Drawing a part takes much longer than placing it, and every chunk it touches needs it. It never changes once drawn. */
	private volatile SoftReference<Blueprint> drawn = new SoftReference<>(null);

	StrongholdPiece(Part part, Fort fort) {
		super(TYPE, 0, box(part));
		this.part = part;
		this.fort = fort;
	}

	public StrongholdPiece(CompoundTag tag) {
		super(TYPE, tag);
		this.fort = tag.read("Fort", FORT).orElseThrow();
		this.part = tag.read("Field", FIELD).<Part>map(p -> p)
			.or(() -> tag.read("Support", SUPPORT))
			.or(() -> tag.read("WayIn", WAY_IN))
			.or(() -> tag.read("Room", ROOM))
			.or(() -> tag.read("Passage", PASSAGE))
			.or(() -> tag.read("Stair", STAIR))
			.orElseThrow();
	}

	private static Set<Direction> sides(List<Direction> list) {
		Set<Direction> sides = EnumSet.noneOf(Direction.class);
		sides.addAll(list);
		return sides;
	}

	@Override
	protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
		tag.store("Fort", FORT, fort);
		switch (part) {
			case Part.Field field -> tag.store("Field", FIELD, field);
			case Part.Support support -> tag.store("Support", SUPPORT, support);
			case Part.WayIn wayIn -> tag.store("WayIn", WAY_IN, wayIn);
			case Part.InRoom room -> tag.store("Room", ROOM, room);
			case Part.InPassage passage -> tag.store("Passage", PASSAGE, passage);
			case Part.InStair stair -> tag.store("Stair", STAIR, stair);
		}
	}

	/**
	 * Every piece of a layout, in drawing order. Pillars come first, so that whatever stands in their way cuts through them. The
	 * way in comes after the room it leads to, because it cuts through the ceiling.
	 */
	public static List<StructurePiece> of(StrongholdLayout layout, long seed) {
		Fort fort = new Fort(seed, layout.spread());
		List<StructurePiece> out = new ArrayList<>();
		out.add(new StrongholdPiece(new Part.Field(layout.entrance(), layout.spikes()), fort));
		StrongholdSupports.under(layout).forEach(top -> out.add(new StrongholdPiece(new Part.Support(top), fort)));
		layout.rooms().forEach(room -> out.add(new StrongholdPiece(new Part.InRoom(room), fort)));
		out.add(new StrongholdPiece(new Part.WayIn(layout.rooms().getFirst().center().above(StrongholdRooms.PLATFORM), layout.entrance().getY() - StrongholdSurface.SLAB_DEPTH), fort));
		layout.passages().forEach(passage -> out.add(new StrongholdPiece(new Part.InPassage(passage), fort)));
		layout.stairs().forEach(stair -> out.add(new StrongholdPiece(new Part.InStair(stair), fort)));
		return out;
	}

	public Optional<StrongholdLayout.Room> room() {
		return part instanceof Part.InRoom(StrongholdLayout.Room room) ? Optional.of(room) : Optional.empty();
	}

	/** Right under what a pillar holds up, if this is one. Its box may reach down past the bottom of the world. */
	public Optional<BlockPos> pillarTop() {
		return part instanceof Part.Support(BlockPos top) ? Optional.of(top) : Optional.empty();
	}

	public Optional<StrongholdLayout.Passage> passage() {
		return part instanceof Part.InPassage(StrongholdLayout.Passage passage) ? Optional.of(passage) : Optional.empty();
	}

	/** Nothing may be drawn outside this: chunks it doesn't touch never draw the piece. */
	private static BoundingBox box(Part part) {
		return switch (part) {
			case Part.Field field -> StrongholdSurface.box(field);
			case Part.Support(BlockPos top) -> StrongholdSupports.box(top);
			case Part.WayIn(BlockPos bottom, int top) ->
				new BoundingBox(bottom.getX() - 4, bottom.getY() - 1, bottom.getZ() - 4, bottom.getX() + 4, top, bottom.getZ() + 4);
			case Part.InRoom(StrongholdLayout.Room room) -> {
				BlockPos c = room.center();
				yield new BoundingBox(c.getX() - out(room, Direction.WEST), c.getY() - 2 - room.kind().depth(), c.getZ() - out(room, Direction.NORTH),
					c.getX() + out(room, Direction.EAST), c.getY() + room.kind().height() + 1, c.getZ() + out(room, Direction.SOUTH));
			}
			case Part.InPassage(StrongholdLayout.Passage passage) -> {
				BlockPos c = passage.center();
				int climb = passage.climb(), high = passage.count() == 0 ? StrongholdShell.PASSAGE_HEIGHT + 1 : StrongholdHallways.HIGHEST;
				yield new BoundingBox(c.getX() - 3, c.getY() - StrongholdHallways.depth(passage) + Math.min(0, climb), c.getZ() - 3, c.getX() + 3, c.getY() + high + Math.max(0, climb), c.getZ() + 3);
			}
			case Part.InStair(StrongholdLayout.Stair stair) -> {
				Direction side = stair.down().getClockWise();
				yield BoundingBox.fromCorners(stair.top().relative(side, 2).below(stair.drop() + 2),
					stair.top().relative(stair.down(), StrongholdShell.STAIR_LENGTH - 1).relative(side, -2).above(StrongholdShell.PASSAGE_HEIGHT + 1));
			}
		};
	}

	private static int out(StrongholdLayout.Room room, Direction side) {
		return room.reach(side) + (room.doors().contains(side) || room.upper().contains(side) ? StrongholdShell.DOORWAY : 1);
	}

	@Override
	public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox,
		ChunkPos chunk, BlockPos reference) {
		StrongholdBlocks blocks = new StrongholdBlocks(fort.seed());
		StrongholdCanvas canvas = new StrongholdCanvas(level, chunkBox, blocks);
		if (part instanceof Part.Field field) {
			StrongholdSurface.field(canvas, field);
		} else if (part instanceof Part.Support(BlockPos top)) {
			StrongholdSupports.draw(canvas, top);
		} else {
			Blueprint plan = drawn.get();
			if (plan == null) {
				plan = draw(blocks);
				plan.stoneUnderside();
				plan.requireInside(boundingBox, part);
				drawn = new SoftReference<>(plan);
			}
			plan.place(canvas);
		}
		canvas.connect();
	}

	private Blueprint draw(StrongholdBlocks blocks) {
		return switch (part) {
			case Part.Field field -> throw new IllegalStateException("The field has no blueprint");
			case Part.Support support -> throw new IllegalStateException("A pillar has no blueprint");
			case Part.WayIn(BlockPos bottom, int top) -> StrongholdPassages.wayIn(plan(blocks, StrongholdLayout.Wing.DEFENCES, bottom, Direction.NORTH), top - bottom.getY());
			case Part.InRoom(StrongholdLayout.Room room) -> StrongholdRooms.room(plan(blocks, room.wing(), room.center(), room.inward()), room);
			case Part.InPassage(StrongholdLayout.Passage passage) ->
				StrongholdPassages.passage(plan(blocks, passage.wing(), passage.center(), passage.ahead()), passage);
			case Part.InStair(StrongholdLayout.Stair stair) -> StrongholdPassages.stair(plan(blocks, stair.wing(), stair.top(), stair.down()), stair.drop());
		};
	}

	private Blueprint plan(StrongholdBlocks blocks, StrongholdLayout.Wing wing, BlockPos origin, Direction inward) {
		Blueprint plan = new Blueprint(blocks, StrongholdPalette.of(wing), fort.spread(), origin, inward);
		// The whole of the lowest floor is lost, not just what's next to the portal.
		plan.leastGrowth = wing == StrongholdLayout.Wing.BREACH ? 0.8F : 0;
		return plan;
	}
}
