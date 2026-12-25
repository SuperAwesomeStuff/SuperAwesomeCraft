package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Spread;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * One room or tunnel before it's placed. It's drawn whole, as the builders left it, and {@link StrongholdAging} then ruins it:
 * that needs to know what each block is for and what's next to it, which a world being generated can't tell.
 *
 * <p>Positions are {@code right}, {@code up} and {@code forward} from the middle of the floor, facing the portal.
 */
final class Blueprint {
	/** What a block is for. It decides the block, and how that ages. */
	enum Part {
		WALL(false), CEILING(false), FLOOR(false), LANE(false),
		/** Walls put up in a hurry. */
		ROUGH(false),
		PIER(true), RIB(true), BAND(true),
		/** Anything that isn't the building. It never ages. */
		PROP(false);

		/** Part of what holds the building up. It lasts longest. */
		final boolean frame;

		Part(boolean frame) {
			this.frame = frame;
		}
	}

	record Cell(BlockState state, Part part) {
		boolean open() {
			return state.isAir();
		}
	}

	private static final Cell OPEN = new Cell(Blocks.CAVE_AIR.defaultBlockState(), Part.PROP);

	final StrongholdBlocks blocks;
	final BlockPos origin;
	final Direction inward;
	private final StrongholdPalette palette;
	private final Spread spread;
	/** Growth is never thinner than this, however far away the portal is. */
	float leastGrowth;
	/** Within this far of the middle there's only burnt stone. Nothing grows. */
	int scorched;
	private final Map<BlockPos, Cell> cells = new HashMap<>();
	private final Set<BlockPos> doorways = new HashSet<>();
	private final List<BlockPos> chests = new ArrayList<>();
	/** Which room this is. It decides what its chests hold. */
	Kind kind;
	private final List<BlockPos> piglins = new ArrayList<>();

	Blueprint(StrongholdBlocks blocks, StrongholdPalette palette, Spread spread, BlockPos origin, Direction inward) {
		this.blocks = blocks;
		this.palette = palette;
		this.spread = spread;
		this.origin = origin;
		this.inward = inward;
	}

	BlockPos at(int right, int up, int forward) {
		return origin.relative(inward.getClockWise(), right).above(up).relative(inward, forward);
	}

	/** The way {@code right} points, or the other way if it's negative. */
	Direction side(int right) {
		return right < 0 ? inward.getCounterClockWise() : inward.getClockWise();
	}

	/** The way {@code forward} points, or the other way if it's negative. */
	Direction ahead(int forward) {
		return forward < 0 ? inward.getOpposite() : inward;
	}

	/** How close to the portal a spot is, from 0 to 1. */
	float closeness(BlockPos pos) {
		return Math.max(leastGrowth, spread.at(pos));
	}

	int forward(BlockPos pos) {
		return (pos.getX() - origin.getX()) * inward.getStepX() + (pos.getZ() - origin.getZ()) * inward.getStepZ();
	}

	int right(BlockPos pos) {
		Direction right = inward.getClockWise();
		return (pos.getX() - origin.getX()) * right.getStepX() + (pos.getZ() - origin.getZ()) * right.getStepZ();
	}

	int up(BlockPos pos) {
		return pos.getY() - origin.getY();
	}

	// ---- Drawing

	void build(int right, int up, int forward, Part part) {
		BlockPos pos = at(right, up, forward);
		cells.put(pos, new Cell(blocks.planned(pos, part, palette), part));
	}

	/** An upside-down stair under a ceiling or an arch, with its back to {@code towards}. */
	void corbel(int right, int up, int forward, Direction towards, Part part) {
		Block stairs = (part.frame ? palette.frame() : part == Part.CEILING ? palette.ceiling() : palette.wall()).stairs();
		put(at(right, up, forward), stairs.defaultBlockState().setValue(StairBlock.FACING, towards).setValue(StairBlock.HALF, Half.TOP), part);
	}

	/** One stair of the floor, with its back to {@code towards}. */
	void step(int right, int up, int forward, Direction towards) {
		put(at(right, up, forward), palette.floor().stairs().defaultBlockState().setValue(StairBlock.FACING, towards), Part.FLOOR);
	}

	void open(int right, int up, int forward) {
		cells.put(at(right, up, forward), OPEN);
	}

	/** Puts something in the room, unless it would stand in a doorway. */
	void prop(int right, int up, int forward, BlockState state) {
		BlockPos pos = at(right, up, forward);
		if (!doorways.contains(pos)) {
			put(pos, state, Part.PROP);
		}
	}

	/** From here on, props can't go here. */
	void keepClear(BlockPos pos) {
		doorways.add(pos);
	}

	boolean isDoorway(int right, int up, int forward) {
		return doorways.contains(at(right, up, forward));
	}

	void prop(int right, int up, int forward, Block block) {
		prop(right, up, forward, block.defaultBlockState());
	}

	void put(BlockPos pos, BlockState state, Part part) {
		cells.put(pos, new Cell(state, part));
	}

	void clear(BlockPos pos) {
		cells.put(pos, OPEN);
	}

	/** How far up the floor is here. A room can have raised and sunken parts, and they may have things on them. */
	int ground(int right, int forward) {
		for (int up = -2; up < 8; up++) {
			if (isOpen(at(right, up, forward))) {
				return up;
			}
		}
		return 0;
	}

	/** Puts something on the floor, however high that is. */
	void stand(int right, int forward, BlockState state) {
		prop(right, ground(right, forward), forward, state);
	}

	void stand(int right, int forward, Block block) {
		stand(right, forward, block.defaultBlockState());
	}

	/** A chest that faces {@code facing}. */
	void chest(int right, int up, int forward, Direction facing) {
		put(at(right, up, forward), StrongholdCanvas.chestFacing(facing), Part.PROP);
		chests.add(at(right, up, forward));
	}

	List<BlockPos> chests() {
		return chests;
	}

	void piglin(int right, int up, int forward) {
		piglins.add(at(right, up, forward));
	}

	/** Iron bars, also in place of the stairs that round off an arch, so that a gate or grille reaches solid blocks on every side. */
	void bars(int right, int up, int forward) {
		Cell cell = cells.get(at(right, up, forward));
		if (cell != null && (cell.open() || cell.state.getBlock() instanceof StairBlock && cell.state.getValue(StairBlock.HALF) == Half.TOP)) {
			prop(right, up, forward, Blocks.IRON_BARS);
		}
	}

	/** Turns the wood that shows from under the building into stone, as in a cave you can see it from there. */
	void stoneUnderside() {
		for (BlockPos pos : positions()) {
			Cell cell = cells.get(pos);
			boolean edge = isBuilt(pos.above()) && Direction.Plane.HORIZONTAL.stream().anyMatch(side -> !cells.containsKey(pos.relative(side)));
			if (cell.part == Part.FLOOR && cell.state.ignitedByLava() && (edge || !cells.containsKey(pos.below()))) {
				put(pos, blocks.planned(pos, Part.WALL, palette), Part.FLOOR);
			}
		}
	}

	// ---- Looking

	/** Null outside the room and its walls. */
	Cell get(BlockPos pos) {
		return cells.get(pos);
	}

	boolean isOpen(BlockPos pos) {
		Cell cell = cells.get(pos);
		return cell != null && cell.open();
	}

	/** Whether there's a whole block here that belongs to the building. */
	boolean isBuilt(BlockPos pos) {
		Cell cell = cells.get(pos);
		return cell != null && !cell.open() && cell.part != Part.PROP;
	}

	List<BlockPos> positions() {
		return new ArrayList<>(cells.keySet());
	}

	float random(int right, int up, int forward, int salt) {
		return blocks.random(at(right, up, forward), salt);
	}

	/** Anything outside its piece's box would be cut off at the edge of a chunk. */
	void requireInside(BoundingBox box, Object part) {
		for (BlockPos pos : cells.keySet()) {
			if (!box.isInside(pos)) {
				throw new IllegalStateException(part + " draws " + cells.get(pos) + " at " + pos + ", outside " + box);
			}
		}
	}

	void place(StrongholdCanvas canvas) {
		Map<BlockPos, List<Direction>> loose = new HashMap<>();
		cells.forEach((pos, cell) -> {
			List<Direction> holds = StrongholdProps.holds(cell.state);
			if (!holds.isEmpty()) {
				loose.put(pos, holds);
			} else if (!isGone(canvas, pos, cell)) {
				canvas.set(pos, cell.state);
			}
		});
		Set<BlockPos> held = held(canvas, loose);
		loose.keySet().forEach(pos -> canvas.set(pos, held.contains(pos) ? cells.get(pos).state : OPEN.state));
		chests.forEach(pos -> canvas.fillChest(pos, kind));
		piglins.forEach(pos -> canvas.zombifiedPiglin(standing(pos)));
	}

	private boolean isGone(StrongholdCanvas canvas, BlockPos pos, Cell cell) {
		return fallsIn(pos, cell) && canvas.isAir(pos);
	}

	/** Chains, bars and the like that still have something to hold on to, or that hold on to one that does. */
	private Set<BlockPos> held(StrongholdCanvas canvas, Map<BlockPos, List<Direction>> loose) {
		Set<BlockPos> held = new HashSet<>();
		boolean more = true;
		while (more) {
			more = false;
			for (var entry : loose.entrySet()) {
				if (!held.contains(entry.getKey()) && entry.getValue().stream().map(entry.getKey()::relative).anyMatch(on -> {
					Cell cell = cells.get(on);
					return loose.containsKey(on) ? held.contains(on) : cell == null ? !canvas.isAir(on) : !cell.open() && !isGone(canvas, on, cell);
				})) {
					held.add(entry.getKey());
					more = true;
				}
			}
		}
		return held;
	}

	/**
	 * Where a cave was here first, walls and ceilings have gaps, as in vanilla's strongholds. Floors only lose a small patch now
	 * and then, and never on the way between doors, on steps or under furniture, so you can always walk on.
	 */
	private boolean fallsIn(BlockPos pos, Cell cell) {
		if (cell.part != Part.FLOOR) {
			return cell.part == Part.WALL || cell.part == Part.CEILING;
		}
		boolean way = Math.abs(right(pos)) <= 1 || Math.abs(forward(pos)) <= 1;
		return !way && !(cell.state.getBlock() instanceof StairBlock) && blocks.patch(pos.atY(0), 4, 80) < 0.2F && !holdsSomething(pos);
	}

	/** Whether steps, a pier or furniture stand on the floor here. */
	private boolean holdsSomething(BlockPos floor) {
		BlockPos up = floor.above();
		Cell cell = cells.get(up);
		while (cell != null && cell.part == Part.FLOOR && !(cell.state.getBlock() instanceof StairBlock)) {
			up = up.above();
			cell = cells.get(up);
		}
		return cell != null && !cell.open() && cell.part != Part.WALL && cell.part != Part.CEILING;
	}

	/** The first spot from here up with room to stand. Rubble or growth may have covered the floor. */
	private BlockPos standing(BlockPos pos) {
		for (int up = 0; up < 8; up++) {
			if (isOpen(pos.above(up)) && isOpen(pos.above(up + 1))) {
				return pos.above(up);
			}
		}
		return pos;
	}
}
