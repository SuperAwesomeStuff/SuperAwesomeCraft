package com.superawesomestuff.craft;

import com.superawesomestuff.craft.enchanting.EnchantingRecipesSync;
import com.superawesomestuff.craft.enchanting.Harvesting;
import com.superawesomestuff.craft.enchanting.ModComponents;
import com.superawesomestuff.craft.enchanting.ModMenus;
import com.superawesomestuff.craft.enchanting.RandomEnchantLimits;
import com.superawesomestuff.craft.enchanting.ToolAbilities;
import com.superawesomestuff.craft.durability.MaterialRepairRecipe;
import com.superawesomestuff.craft.durability.RecipeDurability;
import com.superawesomestuff.craft.durability.RepairMaterials;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import com.superawesomestuff.craft.village.ClearVillageBellRecipe;
import com.superawesomestuff.craft.village.MarkedBells;
import com.superawesomestuff.craft.village.StewardScreenSync;
import com.superawesomestuff.craft.village.Stewards;
import com.superawesomestuff.craft.village.VillageComponents;
import com.superawesomestuff.craft.village.VillageMembers;
import com.superawesomestuff.craft.village.VillageTrades;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SuperAwesomeCraft implements ModInitializer {
	public static final String MOD_ID = "superawesomecraft";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ModComponents.init();
		ModMenus.init();
		com.superawesomestuff.craft.enchanting.Grapple.init();
		com.superawesomestuff.craft.enchanting.BlazingBookshelf.init();
		RepairMaterials.init();
		RecipeDurability.init();
		RandomEnchantLimits.init();
		com.superawesomestuff.craft.tweaks.Tweaks.init();
		com.superawesomestuff.craft.daynight.DayNight.init();
		ToolAbilities.init();
		Harvesting.init();
		EnchantingRecipesSync.init();
		PlaytestLog.init();
		com.superawesomestuff.craft.village.VillageConfig.init();
		VillageComponents.init();
		Stewards.init();
		MarkedBells.init();
		StewardScreenSync.init();
		VillageTrades.init();
		com.superawesomestuff.craft.village.trade.Market.init();
		com.superawesomestuff.craft.village.quest.QuestBoard.init();
		com.superawesomestuff.craft.village.LevelUps.init();
		com.superawesomestuff.craft.village.Standing.init();
		com.superawesomestuff.craft.village.Crowding.init();
		com.superawesomestuff.craft.village.Charters.init();
		com.superawesomestuff.craft.village.Engineers.init();
		com.superawesomestuff.craft.village.build.Builders.init();
		com.superawesomestuff.craft.grave.Graves.init();
		com.superawesomestuff.craft.cart.Carts.init();
		com.superawesomestuff.craft.brewing.StackingPotions.init();
		com.superawesomestuff.craft.armour.NetheriteArmour.init();
		com.superawesomestuff.craft.elytra.ArmoredElytra.init();
		com.superawesomestuff.craft.teleport.Teleportation.init();
		com.superawesomestuff.craft.beacon.BeaconConfig.init();
		com.superawesomestuff.craft.beacon.PowerBeaconMenu.init();
		com.superawesomestuff.craft.loot.PersonalLoot.init();
		com.superawesomestuff.craft.crate.Crates.init();
		com.superawesomestuff.craft.stronghold.NetherStronghold.init();
		com.superawesomestuff.craft.nether.NetherFurnace.init();
		com.superawesomestuff.craft.stronghold.HordeMobs.init();
		com.superawesomestuff.craft.stronghold.Arenas.init();
		com.superawesomestuff.craft.ore.NetherOres.init();
		com.superawesomestuff.craft.gametest.StrongholdGallery.init();
		com.superawesomestuff.craft.gametest.ArenaGallery.init();
		com.superawesomestuff.craft.stronghold.ArenaCommands.init();
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			VillageMembers.clearCache();
			com.superawesomestuff.craft.village.build.BuildingCatalogue.clear();
		});
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("material_repair"), MaterialRepairRecipe.SERIALIZER);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("clear_village_bell"), ClearVillageBellRecipe.SERIALIZER);
		LOGGER.info("Super Awesome Craft loaded");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
