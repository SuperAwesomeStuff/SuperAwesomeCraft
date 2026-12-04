package com.superawesomestuff.craft.cart;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.MinecartDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * Minecarts (docs/season-1/getting-around/README.md#minecarts): every vanilla cart uses the experimental minecart
 * physics, and copper classic carts, one for each kind of cart, keep the old physics for technical builds.
 */
public final class Carts {
	public static final EntityType<ClassicMinecart> CLASSIC_MINECART = entity("classic_minecart", EntityType.Builder.of(ClassicMinecart::new, MobCategory.MISC));
	public static final EntityType<ClassicChestMinecart> CLASSIC_CHEST_MINECART = entity("classic_chest_minecart", EntityType.Builder.of(ClassicChestMinecart::new, MobCategory.MISC));
	public static final EntityType<ClassicHopperMinecart> CLASSIC_HOPPER_MINECART = entity("classic_hopper_minecart", EntityType.Builder.of(ClassicHopperMinecart::new, MobCategory.MISC));
	public static final EntityType<ClassicTntMinecart> CLASSIC_TNT_MINECART = entity("classic_tnt_minecart", EntityType.Builder.of(ClassicTntMinecart::new, MobCategory.MISC));
	public static final EntityType<ClassicFurnaceMinecart> CLASSIC_FURNACE_MINECART = entity("classic_furnace_minecart", EntityType.Builder.of(ClassicFurnaceMinecart::new, MobCategory.MISC));

	public static final Item CLASSIC_MINECART_ITEM = item("classic_minecart", CLASSIC_MINECART);
	public static final Item CLASSIC_CHEST_MINECART_ITEM = item("classic_chest_minecart", CLASSIC_CHEST_MINECART);
	public static final Item CLASSIC_HOPPER_MINECART_ITEM = item("classic_hopper_minecart", CLASSIC_HOPPER_MINECART);
	public static final Item CLASSIC_TNT_MINECART_ITEM = item("classic_tnt_minecart", CLASSIC_TNT_MINECART);
	public static final Item CLASSIC_FURNACE_MINECART_ITEM = item("classic_furnace_minecart", CLASSIC_FURNACE_MINECART);

	private Carts() {
	}

	/** Built like vanilla's minecart types. */
	private static <T extends Entity> EntityType<T> entity(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, SuperAwesomeCraft.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
			builder.noLootTable().sized(0.98F, 0.7F).passengerAttachments(0.1875F).clientTrackingRange(8).build(key));
	}

	private static Item item(String name, EntityType<? extends AbstractMinecart> type) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, SuperAwesomeCraft.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, new MinecartItem(type, new Item.Properties().setId(key).stacksTo(1)));
		DispenserBlock.registerBehavior(item, new MinecartDispenseItemBehavior(type));
		return item;
	}

	/** Whether a cart uses the experimental physics: every cart but the classic ones. */
	public static boolean newPhysics(Entity cart) {
		return !(cart instanceof ClassicCart);
	}

	/** Whether carts of this type use the experimental physics. */
	public static boolean newPhysics(EntityType<?> type) {
		return type != CLASSIC_MINECART && type != CLASSIC_CHEST_MINECART && type != CLASSIC_HOPPER_MINECART
			&& type != CLASSIC_TNT_MINECART && type != CLASSIC_FURNACE_MINECART;
	}

	public static void init() {
		CartConfig.init();
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(output -> {
			output.insertAfter(Items.HOPPER_MINECART, CLASSIC_MINECART_ITEM, CLASSIC_CHEST_MINECART_ITEM, CLASSIC_HOPPER_MINECART_ITEM,
				CLASSIC_TNT_MINECART_ITEM, CLASSIC_FURNACE_MINECART_ITEM);
		});
	}
}
