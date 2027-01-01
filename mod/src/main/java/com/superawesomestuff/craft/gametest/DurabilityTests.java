package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.durability.MaterialRepairRecipe;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.block.Blocks;

/** Run with {@code ./gradlew runGametest}. Covers docs/season-1/enchanting/README.md#durability. */
public class DurabilityTests {
	private static ItemStack brokenPick(GameTestHelper helper) {
		ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
		pick.hurtAndBreak(10_000, helper.getLevel(), null, broken -> helper.fail("The pickaxe broke"));
		return pick;
	}

	@GameTest
	public void gearStopsAtZeroInsteadOfBreaking(GameTestHelper helper) {
		ItemStack pick = brokenPick(helper);
		helper.assertFalse(pick.isEmpty(), "pickaxe should still exist");
		helper.assertTrue(pick.isBroken(), "pickaxe should be broken");
		helper.succeed();
	}

	@GameTest
	public void brokenGearStopsWorking(GameTestHelper helper) {
		ItemStack pick = brokenPick(helper);
		helper.assertValueEqual(pick.getDestroySpeed(Blocks.STONE.defaultBlockState()), 1.0F, "mining speed");
		helper.assertFalse(pick.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()), "harvests ore");
		AtomicInteger modifiers = new AtomicInteger();
		pick.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> modifiers.incrementAndGet());
		helper.assertValueEqual(modifiers.get(), 0, "attribute modifiers");

		ItemStack fresh = new ItemStack(Items.IRON_PICKAXE);
		helper.assertTrue(fresh.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()), "a working pickaxe harvests ore");
		helper.succeed();
	}

	/** {@code tool} and {@code count} of {@code material} in a 3x3 grid. */
	private static CraftingInput grid(ItemStack tool, Item material, int count) {
		List<ItemStack> slots = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
		slots.set(0, tool);
		for (int i = 1; i <= count; i++) {
			slots.set(i, new ItemStack(material));
		}
		return CraftingInput.of(3, 3, slots);
	}

	private static ItemStack broken(Item item) {
		ItemStack stack = new ItemStack(item);
		stack.setDamageValue(stack.getMaxDamage());
		return stack;
	}

	/** The damage left after repairing with {@code count} of {@code material}, or -1 if the grid makes nothing. */
	private static int damageAfter(GameTestHelper helper, ItemStack tool, Item material, int count) {
		CraftingInput input = grid(tool, material, count);
		if (!MaterialRepairRecipe.INSTANCE.matches(input, helper.getLevel())) {
			return -1;
		}
		return MaterialRepairRecipe.INSTANCE.assemble(input).getDamageValue();
	}

	@GameTest
	public void eachIngotRepairsAThirdOfAPickaxe(GameTestHelper helper) {
		ItemStack pick = brokenPick(helper);
		helper.assertValueEqual(pick.getMaxDamage(), 375, "iron pickaxe durability");
		helper.assertValueEqual(damageAfter(helper, pick, Items.IRON_INGOT, 1), 250, "damage after one ingot");
		helper.assertValueEqual(damageAfter(helper, pick, Items.IRON_INGOT, 2), 125, "damage after two ingots");
		helper.assertValueEqual(damageAfter(helper, pick, Items.IRON_INGOT, 3), 0, "damage after three ingots");
		helper.assertValueEqual(damageAfter(helper, pick, Items.IRON_INGOT, 4), -1, "a fourth ingot is refused");
		helper.assertValueEqual(damageAfter(helper, pick, Items.DIAMOND, 1), -1, "diamond doesn't repair iron");
		helper.succeed();
	}

	@GameTest
	public void eightDiamondsRepairABrokenChestplate(GameTestHelper helper) {
		ItemStack chestplate = broken(Items.DIAMOND_CHESTPLATE);
		helper.assertValueEqual(chestplate.getDamageValue(), 608, "damage of a broken diamond chestplate");
		helper.assertValueEqual(damageAfter(helper, chestplate, Items.DIAMOND, 7), 76, "damage after seven diamonds");
		helper.assertValueEqual(damageAfter(helper, chestplate, Items.DIAMOND, 8), 0, "damage after eight diamonds");
		helper.succeed();
	}

	@GameTest
	public void gearHasTheDurabilityPlayersAreTold(GameTestHelper helper) {
		Map<Item, Integer> promised = Map.ofEntries(
			Map.entry(Items.WOODEN_SHOVEL, 30),
			Map.entry(Items.STONE_SWORD, 132),
			Map.entry(Items.COPPER_AXE, 285),
			Map.entry(Items.IRON_SPEAR, 125),
			Map.entry(Items.GOLDEN_HOE, 32),
			Map.entry(Items.DIAMOND_PICKAXE, 2343),
			Map.entry(Items.DIAMOND_SHOVEL, 781),
			Map.entry(Items.NETHERITE_PICKAXE, 3048),
			Map.entry(Items.LEATHER_HELMET, 55),
			Map.entry(Items.COPPER_LEGGINGS, 175),
			Map.entry(Items.CHAINMAIL_CHESTPLATE, 272),
			Map.entry(Items.IRON_BOOTS, 136),
			Map.entry(Items.GOLDEN_CHESTPLATE, 128),
			Map.entry(Items.DIAMOND_LEGGINGS, 532),
			Map.entry(Items.NETHERITE_CHESTPLATE, 680),
			// Outside the tiers, vanilla's.
			Map.entry(Items.BOW, 384),
			Map.entry(Items.TURTLE_HELMET, 275),
			Map.entry(Items.TRIDENT, 250));
		promised.forEach((item, durability) -> helper.assertValueEqual(new ItemStack(item).getMaxDamage(), durability.intValue(), item + " durability"));
		helper.succeed();
	}

	/**
	 * Walks the loaded recipes, so the piece counts can't drift from them: anything crafted from its own repair material takes
	 * as many pieces to repair as its recipe uses, and Netherite as many Diamonds as the diamond item it's made from.
	 */
	@GameTest
	public void aFullRepairCostsWhatTheRecipeDid(GameTestHelper helper) {
		var recipes = helper.getLevel().getServer().getRecipeManager().getRecipes();
		Map<Item, Integer> crafted = new HashMap<>();
		for (RecipeHolder<?> holder : recipes) {
			if (!(holder.value() instanceof ShapedRecipe || holder.value() instanceof ShapelessRecipe)) {
				continue;
			}
			CraftingRecipe recipe = (CraftingRecipe) holder.value();
			ItemStack made = recipe.assemble(CraftingInput.EMPTY);
			Repairable repairable = made.get(DataComponents.REPAIRABLE);
			var ingredients = recipe.placementInfo().ingredients();
			// A recipe that takes the item itself only dyes or decorates it.
			if (!made.isDamageableItem() || repairable == null || ingredients.stream().anyMatch(ingredient -> ingredient.test(made))) {
				continue;
			}
			// One entry for each ingredient slot that takes the repair material.
			List<Item> materials = new ArrayList<>();
			ingredients.forEach(ingredient -> ingredient.items()
				.filter(item -> MaterialRepairRecipe.isRepairMaterial(repairable, new ItemStack(item)))
				.findFirst()
				.ifPresent(item -> materials.add(item.value())));
			if (materials.isEmpty()) {
				continue;
			}
			assertRepairTakes(helper, made.getItem(), materials.getFirst(), materials.size(), holder.id().identifier().toString());
			crafted.put(made.getItem(), materials.size());
		}
		helper.assertTrue(crafted.size() >= 69, "the walk found only " + crafted.size() + " craftable repairable items");

		int netherite = 0;
		for (RecipeHolder<?> holder : recipes) {
			if (!(holder.value() instanceof SmithingTransformRecipe recipe)) {
				continue;
			}
			Item base = recipe.baseIngredient().items().findFirst().orElseThrow().value();
			ItemStack made = recipe.assemble(new SmithingRecipeInput(ItemStack.EMPTY, new ItemStack(base), ItemStack.EMPTY));
			if (!made.isDamageableItem()) {
				continue;
			}
			helper.assertTrue(crafted.containsKey(base), made.getItem() + " is made from " + base + ", which the walk didn't find");
			assertRepairTakes(helper, made.getItem(), Items.DIAMOND, crafted.get(base), holder.id().identifier().toString());
			netherite++;
		}
		// Six tools and four pieces of armour.
		helper.assertTrue(netherite >= 10, "the walk found only " + netherite + " netherite items");
		SuperAwesomeCraft.LOGGER.info("Repair costs checked for {} crafted items and {} smithed ones", crafted.size(), netherite);
		helper.succeed();
	}

	/** A broken {@code item} is whole again after exactly {@code pieces} of {@code material}. */
	private static void assertRepairTakes(GameTestHelper helper, Item item, Item material, int pieces, String recipe) {
		ItemStack tool = broken(item);
		String what = item + " with " + pieces + " " + material + " (" + recipe + ")";
		helper.assertValueEqual(damageAfter(helper, tool, material, pieces), 0, "damage left on " + what);
		if (pieces > 1) {
			helper.assertTrue(damageAfter(helper, tool, material, pieces - 1) > 0, "one fewer shouldn't fully repair " + what);
		}
	}

	@GameTest
	public void gearWithoutARecipeTakesTwo(GameTestHelper helper) {
		for (var pair : List.of(Map.entry(Items.TRIDENT, Items.PRISMARINE_SHARD), Map.entry(Items.ELYTRA, Items.PHANTOM_MEMBRANE))) {
			ItemStack tool = broken(pair.getKey());
			helper.assertTrue(damageAfter(helper, tool, pair.getValue(), 1) > 0, pair.getKey() + " isn't whole after one");
			helper.assertValueEqual(damageAfter(helper, tool, pair.getValue(), 2), 0, pair.getKey() + " damage after two");
		}
		helper.succeed();
	}

	@GameTest
	public void netheriteRepairsWithDiamonds(GameTestHelper helper) {
		ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
		sword.setDamageValue(100);
		helper.assertTrue(MaterialRepairRecipe.INSTANCE.matches(
			CraftingInput.of(2, 1, List.of(sword, new ItemStack(Items.DIAMOND))), helper.getLevel()), "diamond repairs netherite");
		helper.assertFalse(MaterialRepairRecipe.INSTANCE.matches(
			CraftingInput.of(2, 1, List.of(sword, new ItemStack(Items.NETHERITE_INGOT))), helper.getLevel()), "ingots don't");
		helper.succeed();
	}

	@GameTest
	public void gearVanillaCantRepairGetsAMaterial(GameTestHelper helper) {
		for (var pair : List.of(List.of(Items.BOW, Items.STRING), List.of(Items.CROSSBOW, Items.STRING),
			List.of(Items.TRIDENT, Items.PRISMARINE_SHARD), List.of(Items.SHIELD, Items.IRON_INGOT), List.of(Items.FISHING_ROD, Items.STRING),
			List.of(Items.ELYTRA, Items.PHANTOM_MEMBRANE))) {
			ItemStack tool = new ItemStack(pair.get(0));
			tool.setDamageValue(10);
			helper.assertTrue(MaterialRepairRecipe.INSTANCE.matches(CraftingInput.of(2, 1, List.of(tool, new ItemStack(pair.get(1)))),
				helper.getLevel()), pair.get(0) + " repairs with " + pair.get(1));
		}
		helper.succeed();
	}

	@GameTest
	public void aPlainToolRepairsAnEnchantedOneAndKeepsItsEnchantments(GameTestHelper helper) {
		var efficiency = helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
			.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY);
		ItemStack enchanted = brokenPick(helper);
		enchanted.enchant(efficiency, 3);
		ItemStack plain = new ItemStack(Items.IRON_PICKAXE);
		plain.setDamageValue(50);
		var recipe = net.minecraft.world.item.crafting.RepairItemRecipe.INSTANCE;
		CraftingInput input = CraftingInput.of(2, 1, List.of(plain, enchanted));
		helper.assertTrue(recipe.matches(input, helper.getLevel()), "an enchanted and a plain pickaxe combine");
		ItemStack result = recipe.assemble(input);
		helper.assertValueEqual(net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(efficiency, result), 3, "Efficiency III is kept");
		int max = enchanted.getMaxDamage();
		helper.assertValueEqual(result.getDamageValue(), Math.max(0, max - ((max - 50) + max * 5 / 100)), "with the plain one's durability and vanilla's bonus");

		ItemStack other = new ItemStack(Items.IRON_PICKAXE);
		other.enchant(efficiency, 1);
		helper.assertFalse(recipe.matches(CraftingInput.of(2, 1, List.of(other, enchanted)), helper.getLevel()), "two enchanted pickaxes don't combine");
		ItemStack plainBroken = brokenPick(helper);
		helper.assertTrue(recipe.matches(CraftingInput.of(2, 1, List.of(plain, plainBroken)), helper.getLevel()), "two plain ones still do, as in vanilla");
		helper.succeed();
	}
}
