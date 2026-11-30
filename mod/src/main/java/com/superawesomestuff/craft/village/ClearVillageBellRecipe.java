package com.superawesomestuff.craft.village;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Clearing a bell: a marked bell and a piece of Paper make a plain bell, and the Village is deleted when the result is
 * taken (docs/season-1/villages/README.md#the-village-and-its-bell). The paper makes it deliberate.
 */
public class ClearVillageBellRecipe extends CustomRecipe {
	public static final ClearVillageBellRecipe INSTANCE = new ClearVillageBellRecipe();
	public static final MapCodec<ClearVillageBellRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
	public static final StreamCodec<RegistryFriendlyByteBuf, ClearVillageBellRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	public static final RecipeSerializer<ClearVillageBellRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	private static @Nullable ItemStack find(CraftingInput input) {
		ItemStack bell = null;
		int paper = 0;
		for (int i = 0; i < input.size(); i++) {
			ItemStack stack = input.getItem(i);
			if (stack.isEmpty()) {
				continue;
			}
			if (stack.is(Items.BELL) && MarkedBells.isMarked(stack) && bell == null) {
				bell = stack;
			} else if (stack.is(Items.PAPER)) {
				paper++;
			} else {
				return null;
			}
		}
		return paper == 1 ? bell : null;
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return find(input) != null;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		ItemStack bell = find(input);
		if (bell == null) {
			return ItemStack.EMPTY;
		}
		ItemStack result = new ItemStack(Items.BELL);
		result.set(VillageComponents.CLEARS_VILLAGE, bell.get(VillageComponents.VILLAGE).id());
		return result;
	}

	@Override
	public RecipeSerializer<ClearVillageBellRecipe> getSerializer() {
		return SERIALIZER;
	}
}
