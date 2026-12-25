package com.superawesomestuff.craft.stronghold;

import static com.superawesomestuff.craft.stronghold.StrongholdProps.stair;

import com.superawesomestuff.craft.stronghold.Blueprint.Part;
import com.superawesomestuff.craft.stronghold.StrongholdLayout.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The room with the portal. The ground round it is burnt the way vanilla's ruined portals burn it: flat
 * netherrack that thins out, single blocks of magma and small pools of lava (docs/research/minecraft-building.md#ruins-and-corruption).
 */
final class StrongholdPortal {
	private StrongholdPortal() {
	}

	static void portalRoom(Blueprint plan) {
		Kind kind = Kind.PORTAL_ROOM;
		dais(plan);
		for (int right = -8; right <= 8; right++) {
			for (int forward = -8; forward <= 8; forward++) {
				if (Math.abs(right) >= 7 && Math.abs(forward) >= 7) {
					for (int up = 0; up < kind.height(); up++) {
						if (plan.isOpen(plan.at(right, up, forward))) {
							plan.build(right, up, forward, up == 0 || up == kind.spring() ? Part.BAND : Part.PIER);
						}
					}
				}
			}
		}
		StrongholdAging.collapse(plan, 13, 13, 9);
		scorch(plan);
		plan.scorched = 20;
		for (int[] pool : new int[][] {{-10, -4}, {9, 4}, {-4, 10}, {4, -10}}) {
			pool(plan, pool[0], pool[1]);
		}
		for (int side : new int[] {-1, 1}) {
			StrongholdProps.chandelier(plan, side * 9, 8, 0);
		}
		for (int[] spot : new int[][] {{-9, -2}, {9, -5}, {-2, 9}}) {
			plan.piglin(spot[0], 0, spot[1]);
		}
	}

	/** Two steps up to the portal on every side, in cut stone that has cracked and lost pieces. */
	private static void dais(Blueprint plan) {
		for (int right = -6; right <= 6; right++) {
			for (int forward = -6; forward <= 6; forward++) {
				double out = Math.max(Math.max(Math.abs(right), Math.abs(forward)), (Math.abs(right) + Math.abs(forward)) * 0.72);
				boolean path = Math.abs(right) <= 1;
				if (out <= 6) {
					tread(plan, right, 0, forward, out > 5 && !path);
				}
				if (out <= 4) {
					tread(plan, right, 1, forward, out > 3 && !path);
				}
			}
		}
		for (int right = -1; right <= 1; right++) {
			for (int end : new int[] {-1, 1}) {
				plan.prop(right, 0, end * 7, stair(Blocks.STONE_BRICK_STAIRS, plan.ahead(-end)));
				plan.prop(right, 1, end * 5, stair(Blocks.STONE_BRICK_STAIRS, plan.ahead(-end)));
			}
		}
		portal(plan);
		for (int[] spot : new int[][] {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
			onTop(plan, spot[0], spot[1], StrongholdBlocks.state(Blocks.SOUL_LANTERN));
		}
		// What somebody left when they ran.
		onTop(plan, -4, -2, StrongholdBlocks.state(Blocks.GOLD_BLOCK));
		onTop(plan, 5, 3, StrongholdBlocks.state(Blocks.GOLD_BLOCK));
		onTop(plan, 5, -2, StrongholdBlocks.state(Blocks.IRON_BARS));
		plan.chest(-7, 0, 2, plan.side(-1));
	}

	private static void tread(Blueprint plan, int right, int up, int forward, boolean edge) {
		BlockPos pos = plan.at(right, up, forward);
		float r = plan.blocks.random(pos, 102);
		Block block = r < 0.06F ? Blocks.CHISELED_STONE_BRICKS : r < 0.3F ? Blocks.CRACKED_STONE_BRICKS : r < 0.42F ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS;
		if (edge && r > 0.6F) {
			block = r < 0.76F ? Blocks.STONE_BRICK_SLAB : r < 0.9F ? Blocks.NETHERRACK : Blocks.CAVE_AIR;
		}
		plan.put(pos, block.defaultBlockState(), Part.PROP);
	}

	private static void onTop(Blueprint plan, int right, int forward, BlockState state) {
		int up = 0;
		while (up < 3 && !plan.isOpen(plan.at(right, up, forward))) {
			up++;
		}
		plan.prop(right, up, forward, state);
	}

	/** Burnt ground, level with the floor. All of it is burnt near the portal, and less and less further out. */
	private static void scorch(Blueprint plan) {
		for (int right = -12; right <= 12; right++) {
			for (int forward = -12; forward <= 12; forward++) {
				BlockPos pos = plan.at(right, -1, forward);
				double out = Math.hypot(right, forward);
				float r = plan.blocks.random(pos, 103) * 0.6F + plan.blocks.patch(pos, 3, 104) * 0.4F;
				if (plan.isBuilt(pos) && r < 1.05 - Math.max(0, out - 7) * 0.13) {
					boolean magma = plan.blocks.random(pos, 105) < 0.07F;
					plan.put(pos, StrongholdBlocks.state(magma ? Blocks.MAGMA_BLOCK : Blocks.NETHERRACK), Part.PROP);
				}
			}
		}
	}

	/** Lava sunk into the floor, with a few blocks of magma on its edge. */
	private static void pool(Blueprint plan, int right, int forward) {
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				BlockPos pos = plan.at(right + x, -1, forward + z);
				double out = Math.hypot(x, z) + plan.blocks.patch(pos, 2, 106) * 1.4;
				if (out < 2.5 && plan.isOpen(pos.above())) {
					plan.put(pos, StrongholdBlocks.state(Blocks.LAVA), Part.PROP);
					plan.put(pos.below(), StrongholdBlocks.state(Blocks.NETHERRACK), Part.PROP);
				} else if (out < 3.4 && plan.get(pos) != null) {
					plan.put(pos, StrongholdBlocks.state(plan.blocks.random(pos, 107) < 0.3F ? Blocks.MAGMA_BLOCK : Blocks.NETHERRACK), Part.PROP);
				}
			}
		}
	}

	/**
	 * The frame, held between two pylons whose arch has half fallen. The portal in it is lit, and leads to the {@link Island}.
	 */
	private static void portal(Blueprint plan) {
		for (int right = -3; right <= 3; right++) {
			for (int up = 1; up <= 10; up++) {
				if (Math.abs(right) == 3 || up == 1 || up == 10) {
					plan.prop(right, up, 0, Blocks.CRYING_OBSIDIAN);
				} else {
					plan.prop(right, up, 0, StrongholdItems.PORTAL.defaultBlockState().setValue(CryingPortalBlock.AXIS, plan.side(1).getAxis()));
				}
			}
		}
		for (int side : new int[] {-1, 1}) {
			int top = side < 0 ? 13 : 8;
			for (int right = 4; right <= 5; right++) {
				for (int forward = -1; forward <= 1; forward++) {
					for (int up = 0; up <= top; up++) {
						if (up > 5 && right == 5 && forward != 0) {
							continue;
						}
						plan.build(side * right, up, forward, up == 6 || up == 13 ? Part.BAND : Part.PIER);
					}
				}
			}
		}
		for (int right = -3; right <= 0; right++) {
			plan.build(right, 12, 0, Part.RIB);
			plan.build(right, 13, 0, Part.BAND);
		}
		plan.corbel(-3, 11, 0, plan.side(-1), Part.RIB);
		plan.corbel(1, 13, 0, plan.side(-1), Part.RIB);
	}
}
