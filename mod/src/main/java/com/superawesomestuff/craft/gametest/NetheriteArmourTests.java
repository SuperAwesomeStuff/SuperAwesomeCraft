package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;

/** Run with {@code ./gradlew runGametest}. Covers Netherite armour's extra points (docs/season-1/nether.md#netherite-armour). */
public class NetheriteArmourTests {
	private static final Map<EquipmentSlot, Item> NETHERITE = Map.of(EquipmentSlot.HEAD, Items.NETHERITE_HELMET, EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE,
		EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS, EquipmentSlot.FEET, Items.NETHERITE_BOOTS);
	private static final Map<EquipmentSlot, Item> DIAMOND = Map.of(EquipmentSlot.HEAD, Items.DIAMOND_HELMET, EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE,
		EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS, EquipmentSlot.FEET, Items.DIAMOND_BOOTS);

	private static ServerPlayer wearing(GameTestHelper helper, Map<EquipmentSlot, Item> armour) {
		ServerPlayer player = NetherMobTests.player(helper);
		armour.forEach((slot, item) -> player.setItemSlot(slot, new ItemStack(item)));
		player.doTick();
		return player;
	}

	/** The health a player in this armour loses to one hit. */
	private static float damageTaken(GameTestHelper helper, Map<EquipmentSlot, Item> armour, Consumer<ServerPlayer> attack) {
		ServerPlayer player = wearing(helper, armour);
		player.setHealth(20);
		attack.accept(player);
		ArenaFightTests.leave(player);
		return 20 - player.getHealth();
	}

	@GameTest
	public void eachPieceGivesOneMorePointThanVanilla(GameTestHelper helper) {
		Map.of(EquipmentSlot.HEAD, 4.0, EquipmentSlot.CHEST, 9.0, EquipmentSlot.LEGS, 7.0, EquipmentSlot.FEET, 4.0).forEach((slot, points) ->
			helper.assertValueEqual(wearing(helper, Map.of(slot, NETHERITE.get(slot))).getAttributeValue(Attributes.ARMOR), points, "armour from Netherite on " + slot));

		ServerPlayer full = wearing(helper, NETHERITE);
		helper.assertValueEqual(full.getAttributeValue(Attributes.ARMOR), 24.0, "a full set's armour");
		helper.assertValueEqual(full.getAttributeValue(Attributes.ARMOR_TOUGHNESS), 12.0, "a full set's toughness, as in vanilla");
		helper.assertTrue(Math.abs(full.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) - 0.4) < 1e-6, "a full set's knockback resistance, as in vanilla");
		helper.assertValueEqual(wearing(helper, DIAMOND).getAttributeValue(Attributes.ARMOR), 20.0, "a full set of diamond, as in vanilla");
		helper.succeed();
	}

	@GameTest
	public void animalArmourStaysVanilla(GameTestHelper helper) {
		for (Item item : List.of(Items.NETHERITE_HORSE_ARMOR, Items.NETHERITE_NAUTILUS_ARMOR)) {
			helper.assertValueEqual(item.components().get(DataComponents.ATTRIBUTE_MODIFIERS), ArmorMaterials.NETHERITE.createAttributes(ArmorType.BODY),
				"the attributes of " + item);
		}
		helper.succeed();
	}

	/** The target: Netherite against the Nether's harder hits feels like diamond does in vanilla. */
	@GameTest
	public void netheriteAgainstAPiglinTakesWhatDiamondTakesInVanilla(GameTestHelper helper) {
		record Case(Difficulty difficulty, double diamondInVanilla, double netherite, int hitsToKill) {
		}
		ServerLevel level = helper.getLevel();
		for (Case now : List.of(new Case(Difficulty.NORMAL, 2.24, 2.4, 9), new Case(Difficulty.HARD, 3.84, 3.6, 6))) {
			NetherMobTests.on(now.difficulty, level, () -> {
				// A Zombie hits as hard as in vanilla. 8 is what a Piglin does with a golden sword.
				Mob zombie = NetherMobTests.swordsman(helper, EntityTypes.ZOMBIE), piglin = NetherMobTests.swordsman(helper, EntityTypes.PIGLIN);
				float diamond = damageTaken(helper, DIAMOND, player -> player.hurtServer(level, level.damageSources().mobAttack(zombie), 8));
				float netherite = damageTaken(helper, NETHERITE, player -> piglin.doHurtTarget(level, player));
				helper.assertTrue(Math.abs(diamond - now.diamondInVanilla) < 0.01, "diamond took " + diamond + " in " + now);
				helper.assertTrue(Math.abs(netherite - now.netherite) < 0.01, "Netherite took " + netherite + " in " + now);
				helper.assertValueEqual(Mth.ceil(20 / diamond), now.hitsToKill, "vanilla hits to kill in diamond in " + now);
				helper.assertValueEqual(Mth.ceil(20 / netherite), now.hitsToKill, "a Piglin's hits to kill in Netherite in " + now);
			});
		}
		helper.succeed();
	}

	@GameTest
	public void smithingDiamondIntoNetheriteGivesTheExtraPoint(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = NetherMobTests.player(helper);
		DIAMOND.forEach((slot, diamond) -> {
			ItemStack worn = new ItemStack(diamond);
			worn.setDamageValue(10);
			SmithingRecipeInput input = new SmithingRecipeInput(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), worn, new ItemStack(Items.NETHERITE_INGOT));
			ItemStack made = level.getServer().getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, level).orElseThrow().value().assemble(input);
			helper.assertTrue(made.is(NETHERITE.get(slot)), "smithing gives Netherite, got " + made);
			player.setItemSlot(slot, made);
		});
		player.doTick();
		helper.assertValueEqual(player.getAttributeValue(Attributes.ARMOR), 24.0, "armour of a smithed set");
		helper.succeed();
	}

	/** An Armored Elytra saves its armour, so one from before the extra point still says 8. */
	@GameTest
	public void anArmoredElytraFromAnOldWorldGetsTheExtraPoint(GameTestHelper helper) {
		ItemStack old = ArmoredElytra.combine(new ItemStack(Items.ELYTRA), new ItemStack(Items.NETHERITE_CHESTPLATE));
		old.set(DataComponents.ATTRIBUTE_MODIFIERS, ArmorMaterials.NETHERITE.createAttributes(ArmorType.CHESTPLATE));
		ServerPlayer player = NetherMobTests.player(helper);
		player.setItemSlot(EquipmentSlot.CHEST, old);
		player.doTick();
		helper.assertValueEqual(player.getAttributeValue(Attributes.ARMOR), 8.0, "armour before the world is loaded again");

		RegistryOps<Tag> ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		Tag saved = ItemStack.CODEC.encodeStart(ops, old).getOrThrow();
		player.setItemSlot(EquipmentSlot.CHEST, ItemStack.CODEC.parse(ops, saved).getOrThrow());
		player.doTick();
		helper.assertValueEqual(player.getAttributeValue(Attributes.ARMOR), 9.0, "armour once it's loaded");
		helper.succeed();
	}
}
