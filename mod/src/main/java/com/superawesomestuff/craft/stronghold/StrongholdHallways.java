package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Passage;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Style;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

/**
 * The straight stretches between rooms and corners, five blocks at a time. Each {@link Style} has a cross-section of its own,
 * so you can tell them apart by their shape. They all start and end with the same arch, so any of them can meet anything.
 *
 * <p>{@code up} is always from the floor under a column, which rises or falls when the passage climbs.
 */
final class StrongholdHallways {
	/** The highest block any of them needs, from the floor. */
	static final int HIGHEST = 8;
	private static final int ARCH = StrongholdShell.DOOR_HEIGHT;

	private final Blueprint plan;
	private final Passage passage;
	private final int climb;

	private StrongholdHallways(Blueprint plan, Passage passage) {
		this.plan = plan;
		this.passage = passage;
		this.climb = passage.climb();
	}

	/** How thick the floor is. Some dig a channel or a gap into it. */
	static int depth(Passage passage) {
		return switch (passage.style()) {
			case CLEFT -> 5;
			case CULVERT -> 3;
			default -> 2;
		};
	}

	static void draw(Blueprint plan, Passage passage) {
		new StrongholdHallways(plan, passage).draw();
	}

	private void draw() {
		for (int forward = -2; forward <= 2; forward++) {
			if (isEnd(forward)) {
				end(forward);
				continue;
			}
			for (int right = -3; right <= 3; right++) {
				if (passage.style() == Style.CLEFT) {
					crack(right, forward);
				} else if (Math.abs(right) <= half(right)) {
					inside(right, forward);
				} else if (Math.abs(right) == half(right) + 1) {
					wall(right, forward);
				}
			}
		}
		switch (passage.style()) {
			case ARCHES -> arches();
			case DRIFT -> drift();
			case GABLE -> gable();
			case VAULT -> vault();
			case CULVERT -> culvert();
			case LOOPHOLES -> loopholes();
			case CLEFT -> { }
			case BAFFLES -> baffles();
		}
		if (passage.index() % 2 == 0) {
			int up = switch (passage.style()) {
				case DRIFT -> 2;
				case GABLE -> 3;
				case VAULT, LOOPHOLES, BAFFLES, CULVERT -> 4;
				default -> -1;
			};
			if (up > 0) {
				StrongholdShell.lamp(plan, 0, floor(0) + up, 0);
			}
		}
	}

	// ---- What they share

	/** Blocks from the middle to the wall on one side. A passage right behind it leaves less room. */
	private int half(int right) {
		return passage.style() == Style.ARCHES || passage.tight().contains(plan.side(right)) ? 1 : 2;
	}

	private boolean isEnd(int forward) {
		return passage.style() == Style.ARCHES ? Math.abs(forward) == 2
			: forward == -2 && passage.index() == 0 || forward == 2 && passage.index() == passage.count() - 1;
	}

	/** One step goes in the middle. Two or three fill the rest. */
	private boolean isStep(int forward) {
		return switch (Math.abs(climb)) {
			case 0 -> false;
			case 1 -> forward == 0;
			case 2 -> forward == 0 || forward == -1;
			default -> Math.abs(forward) <= 1;
		};
	}

	/** The height of the floor before a spot, counting from where the passage starts. */
	private int before(int forward) {
		int height = 0;
		for (int at = -2; at < forward; at++) {
			height += isStep(at) ? Integer.signum(climb) : 0;
		}
		return height;
	}

	/** Where feet go. On a step, that's the top of it. */
	private int floor(int forward) {
		return Math.max(before(forward), before(forward + 1));
	}

	/** Blocks from the floor to the ceiling. */
	private int roof(int right) {
		int out = Math.abs(right);
		return switch (passage.style()) {
			case ARCHES, CLEFT, BAFFLES -> StrongholdShell.PASSAGE_HEIGHT;
			case DRIFT -> 4;
			case GABLE -> 7 - out;
			case VAULT -> 6 - out;
			case CULVERT -> out == 2 ? 4 : 5;
			// A roof that leans against the outer wall.
			case LOOPHOLES -> Math.clamp(5 + right * outer(), 4, 6);
		};
	}

	private int top() {
		return HIGHEST + Math.max(0, climb);
	}

	/** A wall across, with an arch in the middle. */
	private void end(int forward) {
		int floor = floor(forward);
		for (int right = -2; right <= 2; right++) {
			int out = Math.abs(right);
			for (int up = -depth(passage); up <= HIGHEST; up++) {
				if (up < 0) {
					plan.build(right, floor + up, forward, out == 2 ? Part.LANE : Part.FLOOR);
				} else if (out == 2 || up >= ARCH) {
					plan.build(right, floor + up, forward, up == 0 ? Part.BAND : up <= ARCH ? Part.PIER : Part.WALL);
				} else if (out == 1 && up == ARCH - 1) {
					plan.corbel(right, floor + up, forward, plan.side(right), Part.PIER);
				} else {
					plan.open(right, floor + up, forward);
				}
			}
		}
	}

	private void inside(int right, int forward) {
		int floor = floor(forward), roof = floor + roof(right);
		boolean edge = Math.abs(right) == half(right);
		for (int up = Math.min(before(forward), before(forward + 1)) - depth(passage); up < floor; up++) {
			plan.build(right, up, forward, edge ? Part.LANE : Part.FLOOR);
		}
		if (isStep(forward)) {
			plan.step(right, floor - 1, forward, plan.ahead(climb));
		}
		for (int up = floor; up < roof; up++) {
			plan.open(right, up, forward);
		}
		for (int up = roof; up <= Math.min(roof + 2, top()); up++) {
			plan.build(right, up, forward, passage.style() == Style.GABLE ? Part.RIB : Part.CEILING);
		}
	}

	private void wall(int right, int forward) {
		int floor = floor(forward);
		for (int up = -depth(passage); up <= roof(right - Integer.signum(right)) + 1; up++) {
			plan.build(right, floor + up, forward, up < 0 ? Part.FLOOR : up == 0 ? Part.BAND : Part.WALL);
		}
	}

	/** Rounds off the ceiling where it comes down towards the walls. */
	private void haunches(int forward, Part part) {
		for (int right = -2; right <= 2; right++) {
			if (right != 0 && Math.abs(right) <= half(right)) {
				plan.corbel(right, floor(forward) + roof(right) - 1, forward, plan.side(right), part);
			}
		}
	}

	private void prop(int right, int up, int forward, BlockState state) {
		if (plan.isOpen(plan.at(right, floor(forward) + up, forward))) {
			plan.prop(right, floor(forward) + up, forward, state);
		}
	}

	private void prop(int right, int up, int forward, Block block) {
		prop(right, up, forward, block.defaultBlockState());
	}

	/** Two posts with a beam across, level with the walls of the narrowest part. */
	private void posts(int height) {
		int floor = floor(0);
		for (int side : new int[] {-2, 2}) {
			for (int up = 0; up < height; up++) {
				plan.prop(side, floor + up, 0, Blocks.STRIPPED_DARK_OAK_LOG);
			}
		}
		beam(height);
	}

	private void beam(int up) {
		for (int right = -2; right <= 2; right++) {
			plan.prop(right, floor(0) + up, 0, Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, plan.side(1).getAxis()));
		}
	}

	/** Something small against a wall, now and then. */
	private void clutter(float chance) {
		Block[] things = switch (passage.wing()) {
			case DEFENCES -> new Block[] {Blocks.TARGET, Blocks.FLETCHING_TABLE, Blocks.COBBLED_DEEPSLATE};
			case QUARTERS -> new Block[] {Blocks.DECORATED_POT, Blocks.BOOKSHELF, Blocks.SPRUCE_PLANKS, Blocks.LOOM};
			case WORKS -> new Block[] {Blocks.CAULDRON, Blocks.COBBLED_DEEPSLATE, Blocks.COMPOSTER, Blocks.STONECUTTER};
			case BREACH -> new Block[] {Blocks.BONE_BLOCK, Blocks.COBBLED_DEEPSLATE, Blocks.SKELETON_SKULL};
		};
		for (int side : new int[] {-2, 2}) {
			for (int forward : new int[] {-1, 1}) {
				float r = plan.random(side, 0, forward, 90);
				if (r < chance && half(side) == 2 && !isStep(forward)) {
					prop(side, 0, forward, things[(int) (r / chance * things.length)]);
				}
			}
		}
	}

	// ---- One by one

	private void arches() {
		for (int side : new int[] {-1, 1}) {
			if (climb == 0 && !passage.tight().contains(plan.side(side))) {
				StrongholdPassages.niche(plan, passage, plan.side(side));
			}
		}
	}

	private void drift() {
		for (int forward = -2; forward <= 2; forward++) {
			if (isEnd(forward)) {
				continue;
			}
			for (int side : new int[] {-2, 2}) {
				BlockPos pos = plan.at(side, 0, forward);
				// Dug by hand, so the walls wander in and out.
				if (half(side) == 2 && plan.blocks.patch(pos, 2.5F, 91) < 0.5F) {
					int high = plan.blocks.random(pos, 92) < 0.35F ? 2 : 4;
					for (int up = 0; up < high; up++) {
						plan.build(side, floor(forward) + up, forward, Part.WALL);
					}
				}
			}
			for (int right = -1; right <= 1; right++) {
				BlockPos pos = plan.at(right, 0, forward);
				if (plan.blocks.patch(pos, 3, 93) < 0.5F) {
					plan.put(plan.at(right, floor(forward) + 4, forward), StrongholdBlocks.state(Blocks.DARK_OAK_PLANKS), Part.PROP);
				}
			}
			if (climb == 0 && plan.blocks.patch(plan.at(0, 0, forward), 4, 94) < 0.6F) {
				boolean east = plan.inward.getAxis() == Direction.Axis.X;
				prop(0, 0, forward, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, east ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH));
			}
		}
		posts(3);
		clutter(0.12F);
	}

	/** Roof timbers rest on posts, with a beam across to stop them pushing the walls out. */
	private void gable() {
		for (int forward = -2; forward <= 2; forward++) {
			if (!isEnd(forward)) {
				haunches(forward, Part.RIB);
				for (int right = -1; right <= 1; right++) {
					if (!isStep(forward) && plan.blocks.patch(plan.at(right, 0, forward), 3, 63) < 0.55F) {
						prop(right, 0, forward, Blocks.CARPET.red());
					}
				}
			}
		}
		posts(4);
		plan.prop(0, floor(0) + 5, 0, Blocks.STRIPPED_DARK_OAK_LOG);
		plan.prop(0, floor(0) + 6, 0, Blocks.STRIPPED_DARK_OAK_LOG);
		clutter(0.3F);
	}

	private void vault() {
		for (int forward = -2; forward <= 2; forward++) {
			if (!isEnd(forward)) {
				haunches(forward, Part.CEILING);
			}
		}
		int floor = floor(0);
		for (int side : new int[] {-1, 1}) {
			for (int up = 0; up < 4; up++) {
				plan.build(side * 2, floor + up, 0, up == 0 ? Part.BAND : Part.PIER);
			}
			plan.corbel(side, floor + 4, 0, plan.side(side), Part.RIB);
		}
		plan.build(0, floor + 5, 0, Part.RIB);
		clutter(0.25F);
	}

	/** A channel between two paths. It stops wherever the floor has steps. */
	private void culvert() {
		for (int forward = -2; forward <= 2; forward++) {
			if (isEnd(forward)) {
				continue;
			}
			haunches(forward, Part.CEILING);
			boolean landing = forward == -1 && passage.index() == 0 || forward == 1 && passage.index() == passage.count() - 1;
			if (climb != 0 || landing) {
				continue;
			}
			for (int right = -1; right <= 1; right++) {
				if (Math.abs(right) == half(right)) {
					continue;
				}
				plan.prop(right, -2, forward, Blocks.WATER);
				if (forward == 0 && passage.index() % 2 == 1) {
					plan.build(right, -1, forward, Part.LANE);
				} else {
					plan.prop(right, -1, forward, Blocks.WATER);
				}
			}
		}
		clutter(0.1F);
	}

	/** Which side the slits are on. */
	private int outer() {
		return passage.tight().contains(plan.side(1)) ? -1 : 1;
	}

	private void loopholes() {
		int side = outer();
		if (half(side) < 2) {
			return;
		}
		for (int forward = -2; forward <= 2; forward++) {
			if (isEnd(forward)) {
				continue;
			}
			int floor = floor(forward);
			plan.build(side * 2, floor, forward, Part.FLOOR);
			if (Math.abs(forward) == 1) {
				for (int up = 2; up <= 3; up++) {
					plan.prop(side * 3, floor + up, forward, Blocks.IRON_BARS);
				}
			}
			if (climb == 0) {
				plan.step(side, floor, forward, plan.side(side));
			}
			plan.corbel(0, floor + 4, forward, plan.side(-side), Part.CEILING);
			plan.corbel(side, floor + 5, forward, plan.side(-side), Part.CEILING);
		}
		for (int up = 0; up < 4; up++) {
			plan.build(-side * 2, floor(0) + up, 0, up == 0 ? Part.BAND : Part.PIER);
		}
		if (plan.random(0, 0, 0, 95) < 0.3F) {
			plan.prop(side * 2, floor(0) + 1, 0, Blocks.TARGET);
		}
	}

	/** Natural rock, split open. The path was laid through it later, and there's a glow in the gaps beside it. */
	private void crack(int right, int forward) {
		int out = Math.abs(right), floor = floor(forward);
		if (out > half(right) + 1) {
			return;
		}
		BlockPos foot = plan.at(right, 0, forward);
		boolean gap = out == 2 && half(right) == 2 && !isStep(forward) && climb == 0 && plan.blocks.patch(foot, 2.5F, 96) < 0.62F;
		int bottom = Math.min(0, climb) - depth(passage);
		for (int up = bottom; up <= top(); up++) {
			BlockPos pos = plan.at(right, up, forward);
			int high = up - floor;
			double middle = plan.blocks.patch(pos, 5, 97) * 6 - 3, width = 1.2 + plan.blocks.patch(pos, 2.5F, 89) * 2.4 - high * 0.2;
			boolean open = high >= 0 && high <= 6 && Math.abs(right - middle * high / 6) < width || out <= 1 && high >= 0 && high < 3;
			if (out <= 1 && high < 0 && high >= -2) {
				plan.build(right, up, forward, out == 1 ? Part.LANE : Part.FLOOR);
			} else if (out <= half(right) && open || gap && high < 0 && up > bottom) {
				plan.open(right, up, forward);
			} else {
				plan.put(pos, gap && up == bottom ? StrongholdBlocks.state(Blocks.MAGMA_BLOCK) : plan.blocks.rock(pos), Part.WALL);
			}
		}
		if (isStep(forward) && out <= 1) {
			plan.step(right, floor - 1, forward, plan.ahead(climb));
		}
	}

	/** A wall from alternate sides in each cell, with a slit to shoot through. */
	private void baffles() {
		if (climb != 0) {
			return;
		}
		int side = passage.index() % 2 == 0 ? 1 : -1;
		for (int out = 0; out <= half(side); out++) {
			for (int up = 0; up < StrongholdShell.PASSAGE_HEIGHT; up++) {
				boolean slit = out == 1 && (up == 1 || up == 2);
				if (slit) {
					plan.prop(side * out, up, 0, Blocks.IRON_BARS);
				} else {
					plan.build(side * out, up, 0, up == 0 ? Part.BAND : out == 0 || up == 3 ? Part.PIER : Part.WALL);
				}
			}
		}
		clutter(0.2F);
	}
}
