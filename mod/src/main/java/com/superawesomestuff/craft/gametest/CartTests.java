package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.cart.CartConfig;
import com.superawesomestuff.craft.cart.Carts;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.OldMinecartBehavior;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.MinecartCollisionContext;

/** Run with {@code ./gradlew runGametest}. Covers the minecarts part of docs/season-1/getting-around/README.md. */
public class CartTests {
	private static AbstractMinecart cart(GameTestHelper helper, EntityType<? extends AbstractMinecart> type) {
		AbstractMinecart cart = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		helper.assertTrue(cart != null, "made a " + type);
		return cart;
	}

	private static ItemStack craft(GameTestHelper helper, int width, int height, Item... grid) {
		List<ItemStack> items = new ArrayList<>();
		for (Item item : grid) {
			items.add(item == null ? ItemStack.EMPTY : new ItemStack(item));
		}
		CraftingInput input = CraftingInput.of(width, height, items);
		ServerLevel level = helper.getLevel();
		return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
			.map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	@GameTest
	public void normalCartsUseTheNewPhysicsAndClassicCartsTheOld(GameTestHelper helper) {
		for (EntityType<? extends AbstractMinecart> type : List.of(EntityTypes.MINECART, EntityTypes.CHEST_MINECART, EntityTypes.HOPPER_MINECART,
			EntityTypes.TNT_MINECART, EntityTypes.FURNACE_MINECART)) {
			AbstractMinecart cart = cart(helper, type);
			helper.assertTrue(cart.getBehavior() instanceof NewMinecartBehavior, type + " uses the new physics");
			helper.assertTrue(CollisionContext.of(cart) instanceof MinecartCollisionContext, type + " collides the new way");
		}
		for (EntityType<? extends AbstractMinecart> type : List.of(Carts.CLASSIC_MINECART, Carts.CLASSIC_CHEST_MINECART, Carts.CLASSIC_HOPPER_MINECART,
			Carts.CLASSIC_TNT_MINECART, Carts.CLASSIC_FURNACE_MINECART)) {
			AbstractMinecart cart = cart(helper, type);
			helper.assertTrue(cart.getBehavior() instanceof OldMinecartBehavior, type + " keeps the old physics");
			helper.assertFalse(CollisionContext.of(cart) instanceof MinecartCollisionContext, type + " collides the old way");
		}
		helper.succeed();
	}

	@GameTest
	public void theSpeedLimitComesFromTheSettings(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		AbstractMinecart normal = cart(helper, EntityTypes.MINECART);
		helper.assertValueEqual(normal.getBehavior().getMaxSpeed(level), 1000 / 20.0, "default limit, blocks a tick");
		CartConfig.Settings settings = new CartConfig.Settings();
		settings.maxSpeed = 30;
		CartConfig.Settings previous = CartConfig.get();
		CartConfig.install(settings);
		try {
			helper.assertValueEqual(normal.getBehavior().getMaxSpeed(level), 30 / 20.0, "configured limit");
		} finally {
			CartConfig.install(previous);
		}
		AbstractMinecart classic = cart(helper, Carts.CLASSIC_MINECART);
		helper.assertValueEqual(classic.getBehavior().getMaxSpeed(level), 8 / 20.0, "classic carts keep vanilla's 8 blocks a second");
		helper.succeed();
	}

	@GameTest
	public void classicCartsDropAndPickAsThemselves(GameTestHelper helper) {
		helper.assertTrue(cart(helper, Carts.CLASSIC_MINECART).getPickResult().is(Carts.CLASSIC_MINECART_ITEM), "classic minecart");
		helper.assertTrue(cart(helper, Carts.CLASSIC_CHEST_MINECART).getPickResult().is(Carts.CLASSIC_CHEST_MINECART_ITEM), "classic chest minecart");
		helper.assertTrue(cart(helper, Carts.CLASSIC_HOPPER_MINECART).getPickResult().is(Carts.CLASSIC_HOPPER_MINECART_ITEM), "classic hopper minecart");
		helper.assertTrue(cart(helper, Carts.CLASSIC_TNT_MINECART).getPickResult().is(Carts.CLASSIC_TNT_MINECART_ITEM), "classic TNT minecart");
		helper.assertTrue(cart(helper, Carts.CLASSIC_FURNACE_MINECART).getPickResult().is(Carts.CLASSIC_FURNACE_MINECART_ITEM), "classic furnace minecart");

		AbstractMinecart classic = cart(helper, Carts.CLASSIC_CHEST_MINECART);
		BlockPos at = helper.absolutePos(new BlockPos(2, 2, 2));
		classic.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		helper.getLevel().addFreshEntity(classic);
		classic.destroy(helper.getLevel(), Carts.CLASSIC_CHEST_MINECART_ITEM);
		helper.runAfterDelay(2, () -> {
			helper.assertItemEntityPresent(Carts.CLASSIC_CHEST_MINECART_ITEM, new BlockPos(2, 2, 2), 2);
			helper.succeed();
		});
	}

	@GameTest
	public void recipesUseCopper(GameTestHelper helper) {
		Item c = Items.COPPER_INGOT, g = Items.GOLD_INGOT;
		ItemStack rails = craft(helper, 3, 3, c, null, c, c, Items.STICK, c, c, Items.REDSTONE, c);
		helper.assertTrue(rails.is(Items.POWERED_RAIL) && rails.getCount() == 6, "copper makes 6 powered rails, got " + rails);
		helper.assertTrue(craft(helper, 3, 3, g, null, g, g, Items.STICK, g, g, Items.REDSTONE, g).isEmpty(), "gold no longer makes powered rails");
		helper.assertTrue(craft(helper, 3, 2, c, null, c, c, c, c).is(Carts.CLASSIC_MINECART_ITEM), "copper makes a classic minecart");
		Item i = Items.IRON_INGOT;
		helper.assertTrue(craft(helper, 3, 2, i, null, i, i, i, i).is(Items.MINECART), "iron still makes a minecart");
		helper.assertTrue(craft(helper, 2, 1, Items.CHEST, Carts.CLASSIC_MINECART_ITEM).is(Carts.CLASSIC_CHEST_MINECART_ITEM), "chest");
		helper.assertTrue(craft(helper, 2, 1, Items.HOPPER, Carts.CLASSIC_MINECART_ITEM).is(Carts.CLASSIC_HOPPER_MINECART_ITEM), "hopper");
		helper.assertTrue(craft(helper, 2, 1, Items.TNT, Carts.CLASSIC_MINECART_ITEM).is(Carts.CLASSIC_TNT_MINECART_ITEM), "TNT");
		helper.assertTrue(craft(helper, 2, 1, Items.FURNACE, Carts.CLASSIC_MINECART_ITEM).is(Carts.CLASSIC_FURNACE_MINECART_ITEM), "furnace");
		helper.assertTrue(craft(helper, 2, 1, Items.CHEST, Items.MINECART).is(Items.CHEST_MINECART), "vanilla chest minecart unchanged");
		helper.succeed();
	}
}
