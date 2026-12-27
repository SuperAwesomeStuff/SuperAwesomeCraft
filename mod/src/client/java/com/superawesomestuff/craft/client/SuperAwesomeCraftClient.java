package com.superawesomestuff.craft.client;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.enchanting.EnchantingRecipes;
import com.superawesomestuff.craft.enchanting.EnchantingRecipesSync;
import com.superawesomestuff.craft.enchanting.ModMenus;
import com.superawesomestuff.craft.village.StewardScreenSync;
import com.superawesomestuff.craft.village.VillageComponents;
import com.superawesomestuff.craft.village.VillageMark;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.MenuScreens;

public class SuperAwesomeCraftClient implements ClientModInitializer {
	/** Menu screens are a client registry from 26.4. */
	private static net.minecraft.core.WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> menuScreens() {
		return (net.minecraft.core.WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN;
	}

	@Override
	public void onInitializeClient() {
		MenuScreens.register(menuScreens(), ModMenus.SLOT_ENCHANTING, SlotEnchantingScreen::new);
		TeleportationClient.init();
		MenuScreens.register(menuScreens(), com.superawesomestuff.craft.beacon.PowerBeaconMenu.TYPE, PowerBeaconScreen::new);
		MenuScreens.register(menuScreens(), com.superawesomestuff.craft.crate.Crates.MENU, net.minecraft.client.gui.screens.inventory.ContainerScreen::new);
		// The server's enchanting costs, so the screen matches what it charges.
		ClientPlayNetworking.registerGlobalReceiver(EnchantingRecipesSync.Payload.TYPE, (payload, context) -> {
			try {
				EnchantingRecipes.install(EnchantingRecipes.fromJson(payload.json()));
			} catch (RuntimeException e) {
				SuperAwesomeCraft.LOGGER.error("Couldn't read the server's enchanting recipes", e);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(com.superawesomestuff.craft.village.trade.MarketSync.Payload.TYPE,
			(payload, context) -> ClientMarket.receive(payload));
		ClientPlayNetworking.registerGlobalReceiver(StewardScreenSync.Payload.TYPE, (payload, context) -> {
			if (context.client().gui.screen() instanceof StewardScreen open && open.info().steward() == payload.steward()) {
				open.update(payload);
			} else {
				context.client().gui.setScreen(new StewardScreen(payload));
			}
		});
		MenuScreens.register(menuScreens(), com.superawesomestuff.craft.village.build.Builders.BENCH_MENU, BenchScreen::new);
		MenuScreens.register(menuScreens(), com.superawesomestuff.craft.village.build.Builders.BUILDER_MENU, BuilderMenuScreen::new);
		ClientPlayNetworking.registerGlobalReceiver(com.superawesomestuff.craft.village.build.BuilderScreenSync.Payload.TYPE, (payload, context) -> {
			if (context.client().gui.screen() instanceof BuilderMenuScreen open && open.builder() == payload.builder()) {
				open.update(payload.status());
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(com.superawesomestuff.craft.village.build.BuildGhosts.Preview.TYPE,
			(payload, context) -> BuildingPreview.receive(payload));
		BuildGhostRenderer.init();
		com.superawesomestuff.craft.client.cart.ClassicCartRenderers.init();
		com.superawesomestuff.craft.client.stronghold.HordeRenderers.init();
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(
			(net.minecraft.core.WritableRegistry<net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>>) net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
			com.superawesomestuff.craft.grave.Graves.BLOCK_ENTITY,
			com.superawesomestuff.craft.client.grave.GraveRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry.register(context -> new BuildingPreviewRenderer());
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> BlueprintTooltip.add(stack, lines));
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> ArmoredElytraTooltip.add(stack, lines));
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			VillageMark mark = stack.get(VillageComponents.VILLAGE);
			if (mark != null) {
				lines.add(Math.min(lines.size(), 1), Component.translatable("superawesomecraft.village.bell_of", mark.name()).withStyle(ChatFormatting.GOLD));
				lines.add(Math.min(lines.size(), 2), Component.translatable("superawesomecraft.village.bell_clear_hint").withStyle(ChatFormatting.GRAY));
			}
			if (stack.isBroken()) {
				lines.add(1, Component.translatable("superawesomecraft.durability.broken").withStyle(ChatFormatting.RED));
			}
			Component repair = RepairTooltip.describe(stack);
			if (repair != null) {
				lines.add(Math.min(lines.size(), stack.isBroken() ? 2 : 1), repair);
			}
		});
	}
}
