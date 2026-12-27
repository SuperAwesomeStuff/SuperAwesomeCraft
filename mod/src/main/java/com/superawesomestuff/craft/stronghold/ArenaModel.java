package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;

/**
 * The arena before it's placed, drawn whole and then ruined, as {@link Blueprint} is for the fort's rooms. It's one big box
 * instead of many small ones, counted from the middle of the yard, where {@code y} 0 is where a player's feet go.
 */
final class ArenaModel {
	static final int RADIUS = 116, DOWN = 36, UP = 62;
	/** The top of the Nether's lava sea, if the floor is at {@link #FLOOR}. */
	static final int LAVA = -13;
	static final int FLOOR = 44;
	/** How far the lake reaches from the middle. Its shore wanders up to 15 blocks either way. */
	static final int LAKE = 89;
	private static final int WIDTH = RADIUS * 2 + 1, HEIGHT = DOWN + UP + 1;
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	/** Done growing. A younger one would grow down into the yard over time, and the necromancer would take it for something players built. */
	private static final BlockState GROWN_VINE = Blocks.WEEPING_VINES.defaultBlockState().setValue(GrowingPlantHeadBlock.AGE, GrowingPlantHeadBlock.MAX_AGE);

	/** What the ground is made of. It's never part of the building, so it doesn't fall or age. */
	private static final Part ROCK = Part.PROP;

	final StrongholdBlocks blocks;
	private final StrongholdPalette palette;
	private final BlockState[] states = new BlockState[WIDTH * WIDTH * HEIGHT];
	private final Part[] parts = new Part[states.length];
	/** Where they are, and the kind of room whose loot they hold. */
	final Map<BlockPos, Kind> chests = new HashMap<>();
	/** What was here before something that older versions of the arena don't have was drawn over it. */
	final Map<BlockPos, Block> before = new HashMap<>();

	ArenaModel(long seed, StrongholdPalette palette) {
		this.blocks = new StrongholdBlocks(seed);
		this.palette = palette;
	}

	private static int index(int x, int y, int z) {
		return ((x + RADIUS) * WIDTH + z + RADIUS) * HEIGHT + y + DOWN;
	}

	private static boolean inside(int x, int y, int z) {
		return Math.abs(x) <= RADIUS && Math.abs(z) <= RADIUS && y >= -DOWN && y <= UP;
	}

	// ---- Looking

	/** Null where the Nether stays as it was. */
	BlockState get(int x, int y, int z) {
		return inside(x, y, z) ? states[index(x, y, z)] : null;
	}

	boolean isOpen(int x, int y, int z) {
		BlockState state = get(x, y, z);
		return state != null && state.isAir();
	}

	/** Whether a block of the building is here. */
	boolean isBuilt(int x, int y, int z) {
		return inside(x, y, z) && parts[index(x, y, z)] != null && parts[index(x, y, z)] != Part.PROP;
	}

	float patch(int x, int y, int z, float size, int salt) {
		return blocks.patch(new BlockPos(x, y, z), size, salt);
	}

	float random(int x, int y, int z, int salt) {
		return blocks.random(x, y, z, salt);
	}

	/** The first open spot from {@code y} up. */
	int ground(int x, int y, int z) {
		while (y < UP && !isOpen(x, y, z)) {
			y++;
		}
		return y;
	}

	interface Cell {
		void at(int x, int y, int z);
	}

	/** Every spot of the box. */
	static void box(int x1, int y1, int z1, int x2, int y2, int z2, Cell cell) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
				for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
					cell.at(x, y, z);
				}
			}
		}
	}

	// ---- Drawing

	void put(int x, int y, int z, BlockState state, Part part) {
		if (!inside(x, y, z)) {
			throw new IllegalStateException(state + " at " + x + " " + y + " " + z + " is outside the arena");
		}
		states[index(x, y, z)] = state;
		parts[index(x, y, z)] = part;
	}

	void build(int x, int y, int z, Part part) {
		BlockState state = blocks.planned(new BlockPos(x, y, z), part, palette);
		put(x, y, z, dry(state), part);
	}

	/** Nothing green grows here. */
	private static BlockState dry(BlockState state) {
		return state.is(Blocks.MOSSY_STONE_BRICKS) ? Blocks.STONE_BRICKS.defaultBlockState()
			: state.is(Blocks.MOSSY_COBBLESTONE) ? Blocks.COBBLESTONE.defaultBlockState() : state;
	}

	void build(int x1, int y1, int z1, int x2, int y2, int z2, Part part) {
		box(x1, y1, z1, x2, y2, z2, (x, y, z) -> build(x, y, z, part));
	}

	void open(int x, int y, int z) {
		put(x, y, z, AIR, null);
	}

	void open(int x1, int y1, int z1, int x2, int y2, int z2) {
		box(x1, y1, z1, x2, y2, z2, this::open);
	}

	void prop(int x, int y, int z, BlockState state) {
		put(x, y, z, state, Part.PROP);
	}

	void prop(int x, int y, int z, Block block) {
		prop(x, y, z, block.defaultBlockState());
	}

	/** A stair with its back to {@code back}. */
	void stair(int x, int y, int z, Direction back, Part part) {
		Block block = (part.frame ? palette.frame() : part == Part.FLOOR ? palette.floor() : palette.wall()).stairs();
		put(x, y, z, StrongholdProps.stair(block, back), part);
	}

	/** The same upside down, to round off an arch or carry a ledge. */
	void corbel(int x, int y, int z, Direction back, Part part) {
		stair(x, y, z, back, part);
		put(x, y, z, get(x, y, z).setValue(StairBlock.HALF, Half.TOP), part);
	}

	/** Raw Nether, darker and hotter close to the lava. */
	void rock(int x, int y, int z) {
		float r = patch(x, y, z, 7, 201);
		boolean hot = y <= LAVA + 1 && random(x, y, z, 202) < 0.16F;
		prop(x, y, z, hot ? Blocks.MAGMA_BLOCK : r < 0.34F ? Blocks.BLACKSTONE : r > 0.72F ? Blocks.BASALT : Blocks.NETHERRACK);
	}

	interface Land {
		/** The highest solid block here. Anything under {@link #LAVA} is lake. */
		int at(int x, int z);
	}

	/**
	 * Clears the space round the island and fills it with lava. Its edge follows wide, slow noise and slopes in towards the lake,
	 * as the Nether's own caverns do, and what's past it stays as the world made it.
	 */
	void lake(Land ground) {
		for (int x = -RADIUS + 1; x < RADIUS; x++) {
			for (int z = -RADIUS + 1; z < RADIUS; z++) {
				double out = Math.hypot(x, z);
				if (out >= RADIUS) {
					continue;
				}
				int top = ground.at(x, z);
				for (int y = LAVA - 7; y < UP; y++) {
					double wide = (LAKE + 9 * Math.clamp((y - LAVA) / 18.0, 0, 1)) * Math.sqrt(Math.max(0, 1 - Mth.square(Math.max(0, y - 4) / 50.0)));
					if (out > wide + 15 || out > wide - 15 && out + (patch(x, y, z, 23, 203) - 0.5) * 22 + (patch(x, y, z, 8, 204) - 0.5) * 8 > wide) {
						continue;
					}
					if (y <= top || y < LAVA - 3) {
						rock(x, y, z);
					} else if (y <= LAVA) {
						prop(x, y, z, Blocks.LAVA);
					} else {
						open(x, y, z);
					}
				}
			}
		}
	}

	/** @param r the size of the hole. Rubble as high as {@code heap} slopes away from under it */
	void bite(int cx, int cy, int cz, double r, int heap) {
		for (int x = cx - (int) r - 3; x <= cx + r + 3; x++) {
			for (int z = cz - (int) r - 3; z <= cz + r + 3; z++) {
				for (int y = 0; y <= cy + r + 3 && y < UP; y++) {
					double out = Math.sqrt(Mth.square(x - cx) + Mth.square((y - cy) * 0.8) + Mth.square(z - cz));
					if (isBuilt(x, y, z) && out < r + patch(x, y, z, 3, 206) * 5 - 2.5) {
						open(x, y, z);
					}
				}
			}
		}
		int far = (int) (heap * 2.2) + 3;
		for (int x = cx - far; x <= cx + far; x++) {
			for (int z = cz - far; z <= cz + far; z++) {
				double high = heap - Math.hypot(x - cx, z - cz) * 0.5 + patch(x, 0, z, 3, 207) * 3 - 1.5;
				for (int y = 0; y < high; y++) {
					if (isOpen(x, y, z) && !isOpen(x, y - 1, z)) {
						put(x, y, z, blocks.rubble(new BlockPos(x, y, z)), Part.ROUGH);
					}
				}
			}
		}
	}

	/** Takes everything built above a slanting line off a tower or a column. */
	void snap(int cx, int cz, double r, double y0, double slopeX, double slopeZ) {
		box(cx - Mth.ceil(r), 0, cz - Mth.ceil(r), cx + Mth.ceil(r), UP - 1, cz + Mth.ceil(r), (x, y, z) -> {
			if (Math.hypot(x - cx, z - cz) <= r + 0.5 && isBuilt(x, y, z) && y > y0 + (x - cx) * slopeX + (z - cz) * slopeZ + patch(x, y, z, 3, 208) * 5 - 2.5) {
				open(x, y, z);
			}
		});
	}

	/** Something round lying on its side. {@code hollow} is how thick its shell is, or 0 for solid. */
	void fallen(Vec3 from, Vec3 to, double r, double hollow, Part part) {
		Vec3 way = to.subtract(from);
		box((int) (Math.min(from.x, to.x) - r), (int) (Math.min(from.y, to.y) - r), (int) (Math.min(from.z, to.z) - r),
			(int) (Math.max(from.x, to.x) + r), (int) (Math.max(from.y, to.y) + r), (int) (Math.max(from.z, to.z) + r), (x, y, z) -> {
				Vec3 at = new Vec3(x, y, z).subtract(from);
				double along = at.dot(way) / way.lengthSqr();
				double out = at.distanceTo(way.scale(along));
				double ragged = patch(x, y, z, 3, 209) * 0.24 - 0.12;
				if (y >= 0 && along + ragged > 0 && along + ragged < 1 && out <= r + 0.3 && (hollow == 0 || out > r - hollow)) {
					build(x, y, z, (int) Math.floor(along * way.length() / 5) % 2 == 0 && out > r - 0.8 ? Part.BAND : part);
				}
			});
	}

	/** One of the builders' warnings, as on the surface above the fort. */
	void spike(int x0, int y0, int z0, double angle, double tilt, double length) {
		double out = Math.sin(Math.toRadians(tilt)) * length, high = Math.cos(Math.toRadians(tilt)) * length, r = 1 + length / 13;
		Vec3 root = new Vec3(x0, y0, z0), way = new Vec3(Math.cos(angle) * out, high, Math.sin(angle) * out), tip = root.add(way);
		box((int) (Math.min(root.x, tip.x) - r), y0 - 2, (int) (Math.min(root.z, tip.z) - r), (int) (Math.max(root.x, tip.x) + r), (int) (tip.y + r), (int) (Math.max(root.z, tip.z) + r), (x, y, z) -> {
			Vec3 at = new Vec3(x, y, z).subtract(root);
			double along = Math.clamp(at.dot(way) / way.lengthSqr(), 0, 1);
			if (inside(x, y, z) && at.distanceTo(way.scale(along)) <= Mth.lerp(along, r, 0.75)) {
				prop(x, y, z, blocks.spike(new BlockPos(x, y, z), along));
			}
		});
	}

	/** Several from one point: one tall, the rest leaning well over, but none towards the island. */
	void burst(int x, int y, int z, double length, int salt) {
		double turn = random(x, y, z, salt) * Math.PI * 2;
		spike(x, y, z, turn, 10, length);
		for (int i = 0; i < 5; i++) {
			double angle = turn + (i + random(x + i, y, z, salt + 1) * 0.4) * Math.PI * 2 / 5;
			if (Math.cos(angle - Math.atan2(z, x)) < -0.3) {
				continue;
			}
			spike(x, y, z, angle, 34 + random(x, y + i, z, salt + 2) * 24, length * (0.5 + random(x, y, z + i, salt + 3) * 0.35));
		}
	}

	/** Goes up one block for each step towards {@code up}, solid underneath, {@code half} blocks wide on either side of the middle. */
	void flight(int x, int y, int z, Direction up, int half, int steps) {
		Direction side = up.getClockWise();
		for (int i = 0; i < steps; i++) {
			for (int across = -half; across <= half; across++) {
				int sx = x + up.getStepX() * i + side.getStepX() * across, sz = z + up.getStepZ() * i + side.getStepZ() * across;
				for (int under = 0; under < i; under++) {
					build(sx, y + under, sz, Part.WALL);
				}
				if (Math.abs(across) == half) {
					build(sx, y + i, sz, Part.BAND);
				} else {
					stair(sx, y + i, sz, up, Part.FLOOR);
				}
				for (int above = 1; above <= 4; above++) {
					open(sx, y + i + above, sz);
				}
			}
		}
	}

	/**
	 * The crying obsidian frame between two buttresses that step up to a horn at each corner. Stone covers its faces, so that only
	 * the portal itself shows, with a step up to it. It's dark until the fight is won.
	 */
	void portal(int x, int y, int z) {
		box(x - 3, y, z, x + 3, y + 9, z, (px, py, pz) -> {
			if (Math.abs(px - x) == 3 || py == y || py == y + 9) {
				prop(px, py, pz, Blocks.CRYING_OBSIDIAN);
			} else {
				open(px, py, pz);
			}
		});
		build(x - 3, y + 10, z, x + 3, y + 10, z, Part.BAND);
		for (int side : new int[] {-1, 1}) {
			Direction in = side < 0 ? Direction.EAST : Direction.WEST;
			build(x + side * 4, y, z, x + side * 4, y + 11, z, Part.PIER);
			build(x + side * 4, y + 7, z, Part.BAND);
			build(x + side * 5, y, z, x + side * 5, y + 2, z, Part.PIER);
			stair(x + side * 5, y + 3, z, in, Part.BAND);
		}
		for (int face : new int[] {-1, 1}) {
			int fz = z + face;
			Direction back = face < 0 ? Direction.SOUTH : Direction.NORTH;
			for (int dx = -2; dx <= 2; dx++) {
				open(x + dx, y + 1, fz, x + dx, y + 8, fz);
				stair(x + dx, y, fz, back, Part.BAND);
				corbel(x + dx, y + 9, fz, back, Part.BAND);
			}
			prop(x, y + 9, fz, Blocks.CHISELED_POLISHED_BLACKSTONE);
			for (int side : new int[] {-1, 1}) {
				Direction in = side < 0 ? Direction.EAST : Direction.WEST;
				build(x + side * 3, y, fz, x + side * 3, y + 9, fz, Part.PIER);
				prop(x + side * 3, y + 9, fz, Blocks.CHISELED_POLISHED_BLACKSTONE);
				stair(x + side * 3, y + 10, fz, back, Part.BAND);
				build(x + side * 4, y, fz, x + side * 4, y + 6, fz, Part.PIER);
				stair(x + side * 4, y + 7, fz, back, Part.BAND);
				stair(x + side * 5, y, fz, in, Part.BAND);
			}
		}
	}

	/** A circle that the arena didn't have at first. */
	void newCircle(Ground.Circle circle) {
		int r = circle.radius() + 1;
		BlockPos at = circle.middle();
		BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, 4, r)).forEach(pos -> {
			BlockState state = get(pos.getX(), pos.getY(), pos.getZ());
			if (state != null) {
				before.put(pos.immutable(), state.getBlock());
			}
		});
		circle(circle);
	}

	/** Where the necromancer's worshippers stand: a pattern in the floor, flat, with nothing on it to trip over. */
	void circle(Ground.Circle circle) {
		BlockPos at = circle.middle();
		int r = circle.radius();
		// A big one goes round something. A small one has to be flat and empty.
		boolean whole = r <= 5;
		box(at.getX() - r - 1, at.getY(), at.getZ() - r - 1, at.getX() + r + 1, at.getY(), at.getZ() + r + 1, (x, y, z) -> {
			int dx = x - at.getX(), dz = z - at.getZ();
			double out = Math.hypot(dx, dz);
			boolean ring = Math.abs(out - r) < 0.6;
			if (whole && out < r + 0.6) {
				open(x, y, z, x, y + 4, z);
			}
			if (whole ? out < r + 0.6 : ring && isBuilt(x, y - 1, z) && isOpen(x, y, z)) {
				boolean star = whole && (dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz));
				Block block = whole && out < 1 ? Blocks.CHISELED_POLISHED_BLACKSTONE : ring || star ? Blocks.RED_NETHER_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS;
				put(x, y - 1, z, block.defaultBlockState(), Part.FLOOR);
			}
		});
	}

	/** @param like the kind of room whose loot it holds */
	void chest(int x, int y, int z, Direction facing, Kind like) {
		prop(x, y, z, StrongholdCanvas.chestFacing(facing));
		chests.put(new BlockPos(x, y, z), like);
	}

	/** Puts a low wall round every hole in the floor at {@code y}, except where steps come up. */
	void rails(int y, int reach) {
		box(-reach, y, -reach, reach, y, reach, (x, up, z) -> {
			if (isOpen(x, y, z) && isBuilt(x, y - 1, z) && !(get(x, y - 1, z).getBlock() instanceof StairBlock)
				&& Direction.Plane.HORIZONTAL.stream().anyMatch(way -> isOpen(x + way.getStepX(), y - 1, z + way.getStepZ()))) {
				build(x, y, z, Part.BAND);
			}
		});
	}

	// ---- Aging

	/** Covers what faces open space, most of all close to where the horde came in. {@code near} gives 0 to 1. */
	void grow(ToFloat near) {
		List<int[]> covered = new ArrayList<>();
		box(-RADIUS + 1, -DOWN + 1, -RADIUS + 1, RADIUS - 1, UP - 1, RADIUS - 1, (x, y, z) -> {
			if (isBuilt(x, y, z)) {
				Part part = parts[index(x, y, z)];
				if (part != Part.PROP && facesOpen(x, y, z) && blocks.overgrown(new BlockPos(x, y, z), part, near.at(x, y, z))) {
					covered.add(new int[] {x, y, z});
				}
			}
		});
		for (int[] at : covered) {
			BlockPos pos = new BlockPos(at[0], at[1], at[2]);
			BlockState old = get(at[0], at[1], at[2]);
			Part part = parts[index(at[0], at[1], at[2])];
			put(at[0], at[1], at[2], old.getBlock() instanceof StairBlock ? Blocks.BLACKSTONE_STAIRS.withPropertiesOf(old) : blocks.growth(pos, isOpen(at[0], at[1] + 1, at[2])), part);
		}
		for (int[] at : covered) {
			int x = at[0], y = at[1], z = at[2];
			float r = random(x, y, z, 211);
			if (isOpen(x, y + 1, z) && get(x, y, z).is(Blocks.CRIMSON_NYLIUM) && r < 0.1F) {
				prop(x, y + 1, z, r < 0.08F ? Blocks.CRIMSON_ROOTS : Blocks.CRIMSON_FUNGUS);
			} else if (r > 0.8F && isOpen(x, y - 1, z) && patch(x, y, z, 4, 212) < 0.45F) {
				int length = 1;
				while (length < 3 + r * 5 && isOpen(x, y - length - 4, z)) {
					length++;
				}
				for (int down = 1; down < length; down++) {
					prop(x, y - down, z, down == length - 1 ? GROWN_VINE : Blocks.WEEPING_VINES_PLANT.defaultBlockState());
				}
			}
		}
	}

	interface ToFloat {
		float at(int x, int y, int z);
	}

	private boolean facesOpen(int x, int y, int z) {
		return Direction.stream().anyMatch(d -> isOpen(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ()));
	}

	/** Takes away what the damage left hanging in the air: small lumps of building, and chains or bars with nothing to hold. */
	void settle() {
		boolean[] held = new boolean[states.length];
		List<int[]> next = new ArrayList<>();
		box(-RADIUS, -DOWN, -RADIUS, RADIUS, UP, RADIUS, (x, y, z) -> {
			// The ground, and the edge of the box, which rests on the Nether outside.
			if (solid(x, y, z) && (y < -1 && parts[index(x, y, z)] == ROCK || y == -DOWN)) {
				held[index(x, y, z)] = true;
				next.add(new int[] {x, y, z});
			}
		});
		for (int i = 0; i < next.size(); i++) {
			int[] at = next.get(i);
			for (Direction way : Direction.values()) {
				int x = at[0] + way.getStepX(), y = at[1] + way.getStepY(), z = at[2] + way.getStepZ();
				if (inside(x, y, z) && !held[index(x, y, z)] && solid(x, y, z)) {
					held[index(x, y, z)] = true;
					next.add(new int[] {x, y, z});
				}
			}
		}
		box(-RADIUS, -DOWN, -RADIUS, RADIUS, UP, RADIUS, (x, y, z) -> {
			if (solid(x, y, z) && !held[index(x, y, z)]) {
				open(x, y, z);
			}
		});
	}

	private boolean solid(int x, int y, int z) {
		BlockState state = get(x, y, z);
		return state != null && !state.isAir() && state.getFluidState().isEmpty();
	}

	/** Everything that was drawn, lowest first. */
	void forEach(BiConsumer<BlockPos, BlockState> place) {
		for (int y = -DOWN; y <= UP; y++) {
			for (int x = -RADIUS; x <= RADIUS; x++) {
				for (int z = -RADIUS; z <= RADIUS; z++) {
					BlockState state = get(x, y, z);
					if (state != null) {
						place.accept(new BlockPos(x, y, z), state);
					}
				}
			}
		}
	}
}
