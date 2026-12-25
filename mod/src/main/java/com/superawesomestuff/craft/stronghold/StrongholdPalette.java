package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.StrongholdLayout.Wing;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * What one part of a fort is built from. The frame is always at least 10 lighter or darker than the walls, so that it shows
 * (docs/research/building-craft.md#palettes).
 */
record StrongholdPalette(Material wall, Material frame, Block band, Material floor, Block lane, Material ceiling) {
	/**
	 * Never natural stone: ores and pockets of granite generate later, and would grow into the walls.
	 *
	 * @param worn takes over in patches. The same as {@code block} if it doesn't wear
	 */
	record Material(Block block, Block worn, Block stairs) {
	}

	private static final Material STONE = new Material(Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICK_STAIRS);
	private static final Material DEEPSLATE = new Material(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICK_STAIRS);
	private static final Material TILES = new Material(Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_STAIRS);
	private static final Material TUFF = new Material(Blocks.TUFF_BRICKS, Blocks.POLISHED_TUFF, Blocks.TUFF_BRICK_STAIRS);
	private static final Material SPRUCE = new Material(Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS);
	private static final Material DARK_OAK = new Material(Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_STAIRS);
	private static final Material ANDESITE = new Material(Blocks.POLISHED_ANDESITE, Blocks.CRACKED_STONE_BRICKS, Blocks.POLISHED_ANDESITE_STAIRS);

	static StrongholdPalette of(Wing wing) {
		return switch (wing) {
			case DEFENCES, BREACH -> new StrongholdPalette(STONE, DEEPSLATE, Blocks.POLISHED_DEEPSLATE, TILES, Blocks.POLISHED_ANDESITE, STONE);
			case QUARTERS -> new StrongholdPalette(STONE, DARK_OAK, Blocks.POLISHED_DEEPSLATE, SPRUCE, Blocks.POLISHED_ANDESITE, SPRUCE);
			case WORKS -> new StrongholdPalette(TUFF, DEEPSLATE, Blocks.POLISHED_DEEPSLATE, ANDESITE, Blocks.DEEPSLATE_TILES, TUFF);
		};
	}
}
