package com.superawesomestuff.craft.durability;

import com.mojang.serialization.MapCodec;
import com.superawesomestuff.craft.elytra.ArmoredElytra;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Repair in the crafting grid: a damaged item plus the material it's made from, in any arrangement. Each material item
 * restores an equal share of the item's durability, so a full repair takes as many as the recipe did (see
 * {@link RepairPieces}). Enchantments and slot upgrades are kept. Never accepts more material than needed.
 * Netherite gear repairs with Diamonds, since Netherite Ingots are too dear to spend on repairs.
 */
public class MaterialRepairRecipe extends CustomRecipe {
	public static final MaterialRepairRecipe INSTANCE = new MaterialRepairRecipe();
	public static final MapCodec<MaterialRepairRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
	public static final StreamCodec<RegistryFriendlyByteBuf, MaterialRepairRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	public static final RecipeSerializer<MaterialRepairRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	/**
	 * A repair the grid holds: the damaged item, how many material items it uses, and whether it repairs the chestplate inside
	 * an armored Elytra rather than the item itself.
	 */
	public record Found(ItemStack tool, int materials, boolean chestplate) {
		/** What's actually being repaired: the item, or the chestplate inside it. */
		public ItemStack repaired() {
			return chestplate ? ArmoredElytra.chestplate(tool) : tool;
		}
	}

	/** The durability one material item gives back, rounded up. */
	public static int perMaterial(ItemStack tool) {
		return Math.ceilDiv(tool.getMaxDamage(), RepairPieces.of(tool.getItem()));
	}

	/** The repair {@code input} makes, or null if it isn't one. */
	public static @Nullable Found find(CraftingInput input) {
		ItemStack tool = null;
		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if (!stack.isEmpty() && stack.isDamageableItem() && stack.has(DataComponents.REPAIRABLE)) {
				if (tool != null) {
					return null;
				}
				tool = stack;
			}
		}
		if (tool == null || tool.getCount() != 1) {
			return null;
		}
		Found found = check(input, tool, tool, false);
		if (found == null && ArmoredElytra.isArmored(tool)) {
			// An armored Elytra: the chestplate's own material repairs the chestplate inside.
			found = check(input, tool, ArmoredElytra.chestplate(tool), true);
		}
		return found;
	}

	private static @Nullable Found check(CraftingInput input, ItemStack tool, ItemStack repaired, boolean chestplate) {
		Repairable repairable = repaired.get(DataComponents.REPAIRABLE);
		if (repairable == null || !repaired.isDamaged()) {
			return null;
		}
		int materials = 0;
		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if (stack.isEmpty() || stack == tool) {
				continue;
			}
			if (!isRepairMaterial(repairable, stack)) {
				return null;
			}
			materials++;
		}
		int needed = (repaired.getDamageValue() + perMaterial(repaired) - 1) / perMaterial(repaired);
		if (materials == 0 || materials > needed) {
			return null;
		}
		return new Found(tool, materials, chestplate);
	}

	public static boolean isRepairMaterial(Repairable repairable, ItemStack stack) {
		if (repairable.isValidRepairItem(new ItemStack(Items.NETHERITE_INGOT))) {
			return stack.is(Items.DIAMOND);
		}
		return repairable.isValidRepairItem(stack);
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return find(input) != null;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		Found found = find(input);
		if (found == null) {
			return ItemStack.EMPTY;
		}
		ItemStack result = found.tool.copy();
		if (found.chestplate) {
			ItemStack chest = ArmoredElytra.chestplate(result).copy();
			chest.setDamageValue(Math.max(0, chest.getDamageValue() - found.materials * perMaterial(chest)));
			ArmoredElytra.setChestplate(result, chest);
			return result;
		}
		result.setDamageValue(Math.max(0, result.getDamageValue() - found.materials * perMaterial(result)));
		return result;
	}

	@Override
	public RecipeSerializer<MaterialRepairRecipe> getSerializer() {
		return SERIALIZER;
	}
}
