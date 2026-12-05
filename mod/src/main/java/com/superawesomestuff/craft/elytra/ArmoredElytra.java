package com.superawesomestuff.craft.elytra;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jspecify.annotations.Nullable;

/**
 * Armored Elytra (docs/season-1/getting-around/README.md#armored-elytra), after the Armored Elytra mod (MIT). An Elytra and
 * a chestplate are combined at the anvil and split again at the grindstone. The result is still an Elytra: the chestplate
 * rides inside it in the {@link #PARTS} component, with its own wear, enchantments and slot upgrades, and the Elytra keeps
 * its own. Each half wears and is repaired on its own; when one half is broken, only that half stops working. The Elytra's
 * armour, enchantments and fire resistance are worked out from the two halves by {@link #refresh} whenever either changes.
 */
public final class ArmoredElytra {
	/** The chestplate inside, and the Elytra's own enchantments (the item's enchantments are both halves together). */
	public record Parts(ItemStack chestplate, ItemEnchantments elytraEnchantments) {
		public static final Codec<Parts> CODEC = RecordCodecBuilder.create(i -> i.group(
			ItemStack.CODEC.fieldOf("chestplate").forGetter(Parts::chestplate),
			ItemEnchantments.CODEC.optionalFieldOf("elytra_enchantments", ItemEnchantments.EMPTY).forGetter(Parts::elytraEnchantments)
		).apply(i, Parts::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, Parts> STREAM_CODEC = StreamCodec.composite(
			ItemStack.STREAM_CODEC, Parts::chestplate, ItemEnchantments.STREAM_CODEC, Parts::elytraEnchantments, Parts::new);

		@Override
		public boolean equals(Object other) {
			return other instanceof Parts parts && ItemStack.matches(chestplate, parts.chestplate) && elytraEnchantments.equals(parts.elytraEnchantments);
		}

		@Override
		public int hashCode() {
			return ItemStack.hashItemAndComponents(chestplate) * 31 + elytraEnchantments.hashCode();
		}
	}

	public static final DataComponentType<Parts> PARTS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, SuperAwesomeCraft.id("armored_elytra"),
		DataComponentType.<Parts>builder().persistent(Parts.CODEC).networkSynchronized(Parts.STREAM_CODEC).build());

	/** Components worked out from the two halves, never copied back to either. */
	private static final Set<DataComponentType<?>> DERIVED = Set.of(PARTS, DataComponents.ENCHANTMENTS, DataComponents.ATTRIBUTE_MODIFIERS, DataComponents.DAMAGE_RESISTANT,
		DataComponents.ITEM_NAME);

	private ArmoredElytra() {
	}

	public static void init() {
	}

	public static boolean isArmored(ItemStack stack) {
		return stack.has(PARTS);
	}

	/** The chestplate inside, or empty. */
	public static ItemStack chestplate(ItemStack stack) {
		Parts parts = stack.get(PARTS);
		return parts == null ? ItemStack.EMPTY : parts.chestplate();
	}

	public static boolean canCombine(ItemStack elytra, ItemStack chestplate) {
		return elytra.is(Items.ELYTRA) && !isArmored(elytra) && elytra.getCount() == 1
			&& chestplate.is(ItemTags.CHEST_ARMOR) && !chestplate.is(Items.ELYTRA) && chestplate.getCount() == 1;
	}

	/** The armored Elytra an anvil makes from these two (in either order), or empty. */
	public static ItemStack combine(ItemStack left, ItemStack right) {
		if (canCombine(left, right)) {
			return build(left, right);
		}
		if (canCombine(right, left)) {
			return build(right, left);
		}
		return ItemStack.EMPTY;
	}

	private static ItemStack build(ItemStack elytra, ItemStack chestplate) {
		ItemStack result = elytra.copy();
		result.set(PARTS, new Parts(chestplate.copyWithCount(1), elytra.getEnchantments()));
		result.set(DataComponents.ITEM_NAME, net.minecraft.network.chat.Component.translatable("item.superawesomecraft.armored_elytra"));
		refresh(result);
		return result;
	}

	/** The plain Elytra left after taking the chestplate out: its own wear, name and enchantments. */
	public static ItemStack elytraHalf(ItemStack armored) {
		Parts parts = armored.get(PARTS);
		if (parts == null) {
			return armored.copy();
		}
		ItemStack elytra = new ItemStack(Items.ELYTRA);
		elytra.applyComponents(armored.getComponentsPatch().forget(DERIVED::contains));
		elytra.set(DataComponents.ENCHANTMENTS, parts.elytraEnchantments());
		return elytra;
	}

	/** Puts a changed chestplate back inside and works the Elytra out again. */
	public static void setChestplate(ItemStack armored, ItemStack chestplate) {
		Parts parts = armored.get(PARTS);
		if (parts != null) {
			armored.set(PARTS, new Parts(chestplate.copyWithCount(1), parts.elytraEnchantments()));
			refresh(armored);
		}
	}

	/** Whether the wings still work (vanilla stops gliding one use before the end). */
	public static boolean wingsWork(ItemStack armored) {
		return !armored.nextDamageWillBreak();
	}

	/**
	 * Works out the armored Elytra's own components from its halves: the chestplate's armour while it isn't broken, both
	 * halves' enchantments (each only while its half works; the higher level where both have one), and the chestplate's
	 * fire resistance.
	 */
	public static void refresh(ItemStack armored) {
		Parts parts = armored.get(PARTS);
		if (parts == null) {
			return;
		}
		ItemStack chest = parts.chestplate();
		boolean chestWorks = !chest.isBroken();
		ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		if (wingsWork(armored)) {
			parts.elytraEnchantments().entrySet().forEach(e -> enchantments.upgrade(e.getKey(), e.getIntValue()));
		}
		if (chestWorks) {
			chest.getEnchantments().entrySet().forEach(e -> enchantments.upgrade(e.getKey(), e.getIntValue()));
		}
		ItemEnchantments merged = enchantments.toImmutable();
		if (!merged.equals(armored.getEnchantments())) {
			armored.set(DataComponents.ENCHANTMENTS, merged);
		}
		ItemAttributeModifiers armour = chestWorks ? chest.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY) : ItemAttributeModifiers.EMPTY;
		if (!armour.equals(armored.get(DataComponents.ATTRIBUTE_MODIFIERS))) {
			armored.set(DataComponents.ATTRIBUTE_MODIFIERS, armour);
		}
		var resistant = chest.get(DataComponents.DAMAGE_RESISTANT);
		if (resistant != null) {
			armored.set(DataComponents.DAMAGE_RESISTANT, resistant);
		} else if (armored.has(DataComponents.DAMAGE_RESISTANT)) {
			armored.remove(DataComponents.DAMAGE_RESISTANT);
		}
	}

	/** How worn the more worn half is, from 0 (new) to 1 (broken), for the durability bar. */
	public static float worstWear(ItemStack armored) {
		ItemStack chest = chestplate(armored);
		float wings = armored.getMaxDamage() > 0 ? (float) armored.getDamageValue() / armored.getMaxDamage() : 0;
		float body = chest.isDamageableItem() ? (float) chest.getDamageValue() / chest.getMaxDamage() : 0;
		return Math.max(wings, body);
	}

	/** The half shown on the durability bar: whichever is more worn. */
	public static @Nullable ItemStack worseHalf(ItemStack armored) {
		ItemStack chest = chestplate(armored);
		if (chest.isEmpty()) {
			return null;
		}
		float wings = armored.getMaxDamage() > 0 ? (float) armored.getDamageValue() / armored.getMaxDamage() : 0;
		float body = chest.isDamageableItem() ? (float) chest.getDamageValue() / chest.getMaxDamage() : 0;
		return body > wings ? chest : null;
	}
}
