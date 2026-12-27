package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.enchanting.ModEnchantments;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Run with {@code ./gradlew runGametest}. Covers netherrack's hardness (docs/season-1/nether.md#netherrack). */
@SuppressWarnings("removal")
public class NetherrackTests {
	private static final BlockPos MIDDLE = new BlockPos(4, 5, 4);
	/** Further than TNT reaches through any block in these tests. */
	private static final int REACH = 4;

	/** How many ticks the player's tool needs to break this block. 1 is instant. */
	private static int ticks(GameTestHelper helper, ServerPlayer player, Block block) {
		helper.setBlock(MIDDLE, block);
		BlockPos pos = helper.absolutePos(MIDDLE);
		return (int) Math.ceil(1 / helper.getLevel().getBlockState(pos).getDestroyProgress(player, helper.getLevel(), pos));
	}

	private static void enchant(GameTestHelper helper, ItemStack item, ResourceKey<Enchantment> enchantment, int level) {
		item.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment), level);
	}

	@GameTest
	public void itTakesAsLongToMineAsStone(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setOnGround(true);
		for (ItemStack tool : List.of(ItemStack.EMPTY, new ItemStack(Items.WOODEN_PICKAXE), new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.IRON_PICKAXE),
			new ItemStack(Items.GOLDEN_PICKAXE), new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.NETHERITE_PICKAXE))) {
			player.setItemInHand(InteractionHand.MAIN_HAND, tool);
			helper.assertValueEqual(ticks(helper, player, Blocks.NETHERRACK), ticks(helper, player, Blocks.STONE), "ticks with " + tool);
		}
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.assertValueEqual(ticks(helper, player, Blocks.NETHERRACK), 150, "7.5 seconds by hand");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		helper.assertValueEqual(ticks(helper, player, Blocks.NETHERRACK), 8, "ticks with an iron pickaxe");
		helper.assertValueEqual(ticks(helper, player, Blocks.CRIMSON_NYLIUM), 2, "nylium stays vanilla");
		helper.succeed();
	}

	@GameTest
	public void onlyHasteBringsInstantMiningBack(GameTestHelper helper) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
		enchant(helper, pick, Enchantments.EFFICIENCY, 5);
		player.setItemInHand(InteractionHand.MAIN_HAND, pick);
		// Efficiency counts from the player's next tick, and nothing ticks a mock player.
		player.doTick();
		player.setOnGround(true);
		helper.assertValueEqual(ticks(helper, player, Blocks.NETHERRACK), 2, "ticks with Efficiency V");
		player.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, 1));
		helper.assertValueEqual(ticks(helper, player, Blocks.NETHERRACK), 1, "ticks with Efficiency V and Haste II");
		enchant(helper, pick, ModEnchantments.EXCAVATING, 1);
		helper.assertValueEqual(ticks(helper, player, Blocks.NETHERRACK), 1, "and with Excavating");
		player.removeAllEffects();
		helper.assertValueEqual(ticks(helper, player, Blocks.NETHERRACK), 5, "ticks with Efficiency V and Excavating");
		helper.succeed();
	}

	/** Blows up a real TNT in the middle of a solid cube of this block, and counts what it cleared. */
	private static int blast(GameTestHelper helper, Block block, long seed) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = helper.absolutePos(MIDDLE);
		List<BlockPos> cube = BlockPos.betweenClosedStream(middle.offset(-REACH, -REACH, -REACH), middle.offset(REACH, REACH, REACH)).map(BlockPos::immutable).toList();
		cube.forEach(pos -> level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS));
		level.removeBlock(middle, false);
		level.getRandom().setSeed(seed);
		PrimedTnt tnt = new PrimedTnt(level, middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, null);
		tnt.setFuse(1);
		tnt.tick();
		int cleared = (int) cube.stream().filter(pos -> level.getBlockState(pos).isAir()).count() - 1;
		cube.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
		level.getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(REACH + 2)).forEach(ItemEntity::discard);
		return cleared;
	}

	@GameTest
	public void itBlowsUpAsEasilyAsInVanilla(GameTestHelper helper) {
		// Nylium has vanilla netherrack's hardness and blast resistance, and the mod doesn't touch it.
		int netherrack = blast(helper, Blocks.NETHERRACK, 1);
		helper.assertValueEqual(netherrack, blast(helper, Blocks.CRIMSON_NYLIUM, 1), "the same blast in vanilla");
		helper.assertTrue(netherrack > 200, "one TNT clears over 200 netherrack, cleared " + netherrack);
		int stone = blast(helper, Blocks.STONE, 1);
		helper.assertTrue(stone < 50, "and under 50 stone, cleared " + stone);
		helper.succeed();
	}
}
