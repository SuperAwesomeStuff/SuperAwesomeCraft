package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.elytra.ArmoredElytra;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.GameType;

/** Run with {@code ./gradlew runGametest}. Covers Netherite armour's extra points (docs/season-1/nether.md#netherite-armour). */
@SuppressWarnings("removal")
public class NetheriteArmourTests {
	private static final Map<EquipmentSlot, Item> NETHERITE = Map.of(EquipmentSlot.HEAD, Items.NETHERITE_HELMET, EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE,
		EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS, EquipmentSlot.FEET, Items.NETHERITE_BOOTS);
	private static final Map<EquipmentSlot, Item> DIAMOND = Map.of(EquipmentSlot.HEAD, Items.DIAMOND_HELMET, EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE,
		EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS, EquipmentSlot.FEET, Items.DIAMOND_BOOTS);

	/** A Piglin's sword hit in vanilla, on Normal and on Hard. */
	private static final float NORMAL_HIT = 8;
	private static final float HARD_HIT = 12;
	/** How much harder the Nether's mobs hit players. */
	private static final float NETHER = 1.5F;

	/** A survival player who can be hurt: the game protects one whose client is still loading. */
	private static ServerPlayer survivor(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
			new com.mojang.authlib.GameProfile(UUID.randomUUID(), "netherite-test"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
		new io.netty.channel.embedded.EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		player.getInventory().clearContent();
		var spot = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
		player.snapTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		return player;
	}

	private static ServerPlayer wearing(GameTestHelper helper, Map<EquipmentSlot, Item> armour) {
		ServerPlayer player = survivor(helper);
		armour.forEach((slot, item) -> player.setItemSlot(slot, new ItemStack(item)));
		player.doTick();
		return player;
	}

	/** The health a player in this armour loses to a Piglin's hit, on Normal, where a mob's damage isn't scaled. */
	private static float damageTaken(GameTestHelper helper, Map<EquipmentSlot, Item> armour, float hit) {
		ServerLevel level = helper.getLevel();
		helper.assertValueEqual(level.getDifficulty(), Difficulty.NORMAL, "the test world's difficulty");
		ServerPlayer player = wearing(helper, armour);
		Piglin piglin = EntityTypes.PIGLIN.create(level, EntitySpawnReason.COMMAND);
		piglin.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
		float before = player.getHealth();
		helper.assertTrue(player.hurtServer(level, level.damageSources().mobAttack(piglin), hit), "the hit lands");
		return before - player.getHealth();
	}

	private static void assertTakes(GameTestHelper helper, Map<EquipmentSlot, Item> armour, float hit, double expected, String what) {
		float taken = damageTaken(helper, armour, hit);
		helper.assertTrue(Math.abs(taken - expected) < 0.01, what + " should take " + expected + " damage, took " + taken);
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
	public void netheriteAgainstHarderHitsTakesWhatDiamondTakesInVanilla(GameTestHelper helper) {
		assertTakes(helper, DIAMOND, NORMAL_HIT, 2.24, "diamond against a vanilla hit on Normal");
		assertTakes(helper, NETHERITE, NORMAL_HIT * NETHER, 2.4, "Netherite against a Nether hit on Normal");
		assertTakes(helper, DIAMOND, HARD_HIT, 3.84, "diamond against a vanilla hit on Hard");
		assertTakes(helper, NETHERITE, HARD_HIT * NETHER, 3.6, "Netherite against a Nether hit on Hard");
		helper.succeed();
	}

	@GameTest
	public void smithingDiamondIntoNetheriteGivesTheExtraPoint(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer player = survivor(helper);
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
		ServerPlayer player = survivor(helper);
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
