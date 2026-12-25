package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Wing;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Furniture: small scenes that more than one room or passage uses (docs/research/building-craft.md#prop-recipes). Anything
 * that belongs to one room is in {@link StrongholdRooms}.
 */
final class StrongholdProps {
	private StrongholdProps() {
	}

	static BlockState stair(Block block, Direction back) {
		return block.defaultBlockState().setValue(StairBlock.FACING, back);
	}

	static BlockState topSlab(Block block) {
		return block.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
	}

	static BlockState facing(Block block, Direction facing) {
		return block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing);
	}

	/** Burnt out, except for a few that something keeps lit. */
	static BlockState candles(int count, boolean lit) {
		return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, count).setValue(CandleBlock.LIT, lit);
	}

	static BlockState banner(Direction facing) {
		return Blocks.WALL_BANNER.black().defaultBlockState().setValue(WallBannerBlock.FACING, facing);
	}

	static BlockState ladder(Direction facing) {
		return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing);
	}

	private static BlockState flap(Direction back) {
		return Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING, back).setValue(TrapDoorBlock.OPEN, true);
	}

	/** Something in a niche in a passage. {@code out} points into the wall. */
	static void niche(Blueprint plan, Wing wing, BlockPos middle, Direction out) {
		Direction along = out.getClockWise(), room = out.getOpposite();
		BlockPos left = middle.relative(along, -1), right = middle.relative(along, 1);
		int pick = (int) (plan.blocks.random(middle, 51) * 4);
		switch (wing) {
			case DEFENCES -> {
				switch (pick) {
					case 0 -> plinth(plan, middle);
					case 1 -> put(plan, middle.above(1), banner(room));
					case 2 -> {
						put(plan, left, StrongholdBlocks.state(Blocks.TARGET));
						put(plan, right, StrongholdBlocks.state(Blocks.FLETCHING_TABLE));
					}
					default -> rubble(plan, middle, along);
				}
			}
			case QUARTERS -> {
				switch (pick) {
					case 0 -> {
						for (BlockPos seat : new BlockPos[] {left, middle, right}) {
							put(plan, seat, stair(Blocks.SPRUCE_STAIRS, out));
						}
					}
					case 1 -> {
						put(plan, left, StrongholdBlocks.state(Blocks.DECORATED_POT));
						put(plan, middle, topSlab(Blocks.SPRUCE_SLAB));
						put(plan, middle.above(), candles(3, false));
					}
					case 2 -> {
						put(plan, left, StrongholdBlocks.state(Blocks.BOOKSHELF));
						put(plan, middle, facing(Blocks.CHISELED_BOOKSHELF, room));
						put(plan, right, StrongholdBlocks.state(Blocks.BOOKSHELF));
						put(plan, middle.above(), candles(1, false));
					}
					default -> put(plan, middle.above(1), banner(room));
				}
			}
			case WORKS -> {
				switch (pick) {
					case 0 -> {
						put(plan, left, StrongholdBlocks.state(Blocks.CAULDRON));
						put(plan, right, StrongholdBlocks.state(Blocks.COMPOSTER));
					}
					case 1 -> {
						put(plan, left, StrongholdBlocks.state(Blocks.BRICKS));
						put(plan, middle, StrongholdBlocks.state(Blocks.BRICKS));
						put(plan, middle.above(), StrongholdBlocks.state(Blocks.BRICK_SLAB));
						put(plan, left.above(), StrongholdBlocks.state(Blocks.BRICK_SLAB));
					}
					case 2 -> {
						for (int up = 0; up < 3; up++) {
							put(plan, middle.above(up), StrongholdBlocks.state(Blocks.IRON_CHAIN));
						}
						put(plan, right, StrongholdBlocks.state(Blocks.SKELETON_SKULL));
					}
					default -> rubble(plan, middle, along);
				}
			}
			case BREACH -> {
				switch (pick) {
					case 0 -> {
						put(plan, left, StrongholdBlocks.state(Blocks.SKELETON_SKULL));
						put(plan, middle, StrongholdBlocks.state(Blocks.BONE_BLOCK));
					}
					case 1 -> plinth(plan, middle);
					default -> rubble(plan, middle, along);
				}
			}
		}
	}

	private static void put(Blueprint plan, BlockPos pos, BlockState state) {
		if (plan.isOpen(pos)) {
			plan.put(pos, state, Part.PROP);
		}
	}

	private static void rubble(Blueprint plan, BlockPos middle, Direction along) {
		put(plan, middle, plan.blocks.rubble(middle));
		put(plan, middle.relative(along), StrongholdBlocks.state(Blocks.COBBLED_DEEPSLATE_SLAB));
		put(plan, middle.relative(along, -1), plan.blocks.rubble(middle));
		put(plan, middle.relative(along, -1).above(), StrongholdBlocks.state(Blocks.COBBLESTONE_SLAB));
	}

	/** An empty plinth. Whatever stood here was taken. */
	private static void plinth(Blueprint plan, BlockPos foot) {
		put(plan, foot, StrongholdBlocks.state(Blocks.POLISHED_DEEPSLATE));
		put(plan, foot.above(), StrongholdBlocks.state(Blocks.CHISELED_DEEPSLATE));
		put(plan, foot.above(2), StrongholdBlocks.state(Blocks.POLISHED_DEEPSLATE_SLAB));
	}

	// ---- For rooms

	/**
	 * Columns two by two, in line with the piers, on both sides of the middle.
	 *
	 * @param from how far from the middle they start. A hall needs 4 to look wide
	 */
	static void columns(Blueprint plan, Kind kind, int from) {
		for (int right = -from - 1; right <= from + 1; right++) {
			for (int forward = 1 - kind.length(); forward < kind.length(); forward++) {
				boolean end = kind.length() > 8 ? Math.abs(forward) > kind.length() - 3 : Math.abs(forward) > 3;
				if (!end && Math.abs(right) >= from && StrongholdShell.isPier(forward)) {
					for (int up = 0; up < kind.height(); up++) {
						if (plan.isOpen(plan.at(right, up, forward)) || up <= kind.spring()) {
							plan.build(right, up, forward, up == 0 || up == kind.spring() ? Part.BAND : Part.PIER);
						}
					}
				}
			}
		}
	}

	/** A table along the room, with a seat every other place. Some have been knocked away. */
	static void table(Blueprint plan, int right, int from, int to) {
		for (int forward = from; forward <= to; forward++) {
			plan.prop(right, 0, forward, topSlab(Blocks.SPRUCE_SLAB));
			float r = plan.random(right, 0, forward, 52);
			if (r < 0.22F) {
				plan.prop(right, 1, forward, candles(1 + (int) (r * 18), false));
			} else if (r > 0.93F) {
				plan.prop(right, 1, forward, Blocks.DECORATED_POT);
			}
			for (int side : new int[] {-1, 1}) {
				if ((forward - from) % 2 == 0 && plan.random(right + side, 0, forward, 53) < 0.72F) {
					plan.prop(right + side, 0, forward, stair(Blocks.SPRUCE_STAIRS, plan.side(side)));
				}
			}
		}
	}

	/** Candles on a wooden cross, on a chain. They burnt out long ago. */
	static void chandelier(Blueprint plan, int right, int up, int forward) {
		if (!plan.isOpen(plan.at(right, up, forward))) {
			return;
		}
		for (int chain = up + 1; plan.isOpen(plan.at(right, chain, forward)); chain++) {
			plan.prop(right, chain, forward, Blocks.IRON_CHAIN);
		}
		plan.prop(right, up, forward, Blocks.DARK_OAK_FENCE);
		for (int side : new int[] {-1, 1}) {
			plan.prop(right + side, up, forward, Blocks.DARK_OAK_FENCE);
			plan.prop(right, up, forward + side, Blocks.DARK_OAK_FENCE);
			plan.prop(right + side, up + 1, forward, candles(1 + (int) (plan.random(right + side, up, forward, 59) * 3), false));
			plan.prop(right, up + 1, forward + side, candles(1, false));
		}
	}

	/** A stone coffin that lies along the room. An open one has its lid beside it. */
	static void coffin(Blueprint plan, int right, int forward, boolean robbed) {
		for (int along = -1; along <= 1; along++) {
			plan.prop(right, 0, forward + along, along == -1 ? Blocks.CHISELED_DEEPSLATE : Blocks.POLISHED_DEEPSLATE);
			if (!robbed) {
				plan.prop(right, 1, forward + along, Blocks.POLISHED_DEEPSLATE_SLAB);
			}
		}
		if (robbed) {
			int side = right > 0 ? -1 : 1;
			plan.prop(right, 1, forward, Blocks.SKELETON_SKULL);
			plan.prop(right + side, 0, forward, Blocks.POLISHED_DEEPSLATE_SLAB);
			plan.prop(right + side, 0, forward + 1, Blocks.POLISHED_DEEPSLATE_SLAB);
		}
	}

	/** Something at the foot of a side wall's niche, three wide. */
	static void bay(Blueprint plan, int right, int forward, BlockState... row) {
		for (int along = 0; along < row.length; along++) {
			if (row[along] != null) {
				plan.stand(right, forward - 1 + along, row[along]);
			}
		}
	}

	/** A post with a straw body, to hit. */
	static void dummy(Blueprint plan, int right, int forward) {
		plan.stand(right, forward, Blocks.SPRUCE_FENCE);
		plan.stand(right, forward, Blocks.HAY_BLOCK);
		plan.stand(right, forward, facing(Blocks.CARVED_PUMPKIN, plan.side(-right)));
	}

	/** Crates and sacks against a corner, higher towards the wall, no two piles alike. */
	static void goods(Blueprint plan, int right, int forward, int size) {
		int side = Integer.signum(right), end = Integer.signum(forward);
		BlockState[] kinds = {StrongholdBlocks.state(Blocks.SPRUCE_PLANKS), StrongholdBlocks.state(Blocks.HAY_BLOCK), StrongholdBlocks.state(Blocks.WOOL.brown()),
			StrongholdBlocks.state(Blocks.STRIPPED_SPRUCE_WOOD), StrongholdBlocks.state(Blocks.BRICKS)};
		int floor = plan.ground(right, forward);
		for (int a = 0; a < size; a++) {
			for (int b = 0; b < size; b++) {
				for (int up = floor; up < floor + size - a - b; up++) {
					int x = right - side * a, z = forward - end * b;
					BlockPos pos = plan.at(x, up, z);
					if (plan.random(x, up, z, 54) < 0.88F && (up == floor || !plan.isOpen(pos.below()))) {
						plan.prop(x, up, z, kinds[(int) (plan.blocks.patch(pos, 2, 55) * kinds.length * 0.999F)]);
					}
				}
			}
		}
	}

	/** Shelves on a wall: open trapdoors for the fronts of boxes, with gaps. */
	static void shelf(Blueprint plan, int right, int up, int forward, Direction back) {
		plan.prop(right, up, forward, topSlab(Blocks.SPRUCE_SLAB));
		float r = plan.random(right, up, forward, 56);
		if (r < 0.3F) {
			plan.prop(right, up + 1, forward, Blocks.DECORATED_POT);
		} else if (r < 0.5F) {
			plan.prop(right, up + 1, forward, candles(2, false));
		} else if (r < 0.65F) {
			plan.prop(right, up + 1, forward, flap(back));
		}
	}

	/** What holds up a top made of each slab. */
	private record Legs(Block stairs, Block whole) {
	}

	private static final Map<Block, Legs> LEGS = Map.of(
		Blocks.SPRUCE_SLAB, new Legs(Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_PLANKS),
		Blocks.STONE_BRICK_SLAB, new Legs(Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICKS),
		Blocks.POLISHED_DEEPSLATE_SLAB, new Legs(Blocks.POLISHED_DEEPSLATE_STAIRS, Blocks.POLISHED_DEEPSLATE));
	/** Tops any higher than this are ceilings and galleries, which hang from the walls. */
	private static final int HIGHEST_TOP = 3;

	/**
	 * A slab in the top of its space has a gap under it, so tables, bunks and shelves would float. This gives each row of them an
	 * upside-down stair at both ends, as a leg or a bracket, and a whole block now and then between. One on its own becomes a block.
	 */
	static void support(Blueprint plan) {
		Set<BlockPos> tops = plan.positions().stream().filter(pos -> plan.up(pos) <= HIGHEST_TOP && isTop(plan, pos)).collect(Collectors.toSet());
		for (BlockPos pos : tops) {
			Direction along = row(tops, pos, plan.inward) >= row(tops, pos, plan.side(1)) ? plan.inward : plan.side(1);
			int before = steps(tops, pos, along.getOpposite()), after = steps(tops, pos, along);
			Legs legs = LEGS.get(plan.get(pos).state().getBlock());
			if (before + after == 0) {
				plan.put(pos, legs.whole().defaultBlockState(), Part.PROP);
			} else if (before == 0 || after == 0) {
				plan.put(pos, upsideDown(stair(legs.stairs(), before == 0 ? along.getOpposite() : along)), Part.PROP);
			} else if (before % 3 == 0 && after >= 2) {
				plan.put(pos, legs.whole().defaultBlockState(), Part.PROP);
			}
		}
	}

	private static boolean isTop(Blueprint plan, BlockPos pos) {
		BlockState state = plan.get(pos).state();
		return LEGS.containsKey(state.getBlock()) && state.getValue(SlabBlock.TYPE) == SlabType.TOP;
	}

	private static int row(Set<BlockPos> tops, BlockPos pos, Direction along) {
		return steps(tops, pos, along) + steps(tops, pos, along.getOpposite());
	}

	private static int steps(Set<BlockPos> tops, BlockPos pos, Direction way) {
		int steps = 0;
		while (tops.contains(pos.relative(way, steps + 1))) {
			steps++;
		}
		return steps;
	}

	/** The sides something can hang on to or stand on. Empty for anything that doesn't fall when what's next to it does. */
	static List<Direction> holds(BlockState state) {
		Block block = state.getBlock();
		return switch (block) {
			case LanternBlock lantern -> List.of(state.getValue(LanternBlock.HANGING) ? Direction.UP : Direction.DOWN);
			case WallBannerBlock banner -> List.of(state.getValue(WallBannerBlock.FACING).getOpposite());
			case LadderBlock ladder -> List.of(state.getValue(LadderBlock.FACING).getOpposite());
			case IronBarsBlock bars -> List.of(Direction.values());
			case FenceBlock fence -> List.of(Direction.values());
			case TrapDoorBlock flap -> List.of(Direction.values());
			default -> UP.contains(block) ? List.of(Direction.UP) : DOWN.contains(block) ? List.of(Direction.DOWN) : List.of();
		};
	}

	private static final Set<Block> UP = Set.of(Blocks.IRON_CHAIN, Blocks.WEEPING_VINES, Blocks.WEEPING_VINES_PLANT);
	private static final Set<Block> DOWN = Set.of(Blocks.CANDLE, Blocks.SKELETON_SKULL, Blocks.DECORATED_POT, Blocks.RAIL, Blocks.CARPET.red(), Blocks.CARPET.gray(),
		Blocks.CRIMSON_ROOTS, Blocks.CRIMSON_FUNGUS);

	static BlockState upsideDown(BlockState stair) {
		return stair.setValue(StairBlock.HALF, Half.TOP);
	}

	/** One of the Nether's own trees. Its cap droops at the edges. */
	static void fungus(Blueprint plan, int right, int forward, int height) {
		int foot = 0;
		while (foot < 4 && !plan.isOpen(plan.at(right, foot, forward))) {
			foot++;
		}
		int radius = height > 8 ? 3 : 2;
		for (int up = -1; up <= 2; up++) {
			double wide = up == 2 ? radius - 1.4 : up == -1 ? radius + 0.4 : radius + 0.2;
			for (int x = -radius; x <= radius; x++) {
				for (int z = -radius; z <= radius; z++) {
					double out = Math.hypot(x, z);
					BlockPos pos = plan.at(right + x, foot + height + up, forward + z);
					boolean rim = up != -1 || out > radius - 0.8 && plan.blocks.random(pos, 57) < 0.6F;
					if (out <= wide && rim && plan.isOpen(pos)) {
						plan.put(pos, StrongholdBlocks.state(plan.blocks.random(pos, 58) < 0.03F ? Blocks.SHROOMLIGHT : Blocks.NETHER_WART_BLOCK), Part.PROP);
					}
				}
			}
		}
		for (int up = 0; up <= height; up++) {
			BlockPos pos = plan.at(right, foot + up, forward);
			if (plan.isOpen(pos) || plan.get(pos).part() == Part.PROP) {
				plan.put(pos, StrongholdBlocks.state(Blocks.CRIMSON_STEM), Part.PROP);
			}
		}
	}
}
