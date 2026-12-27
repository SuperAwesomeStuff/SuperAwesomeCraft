package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.stronghold.HordeMobs;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Run with {@code ./gradlew runGametest}. Covers how hard the Nether's mobs hit (docs/season-1/nether.md#mobs-that-hit-harder). */
public class NetherMobTests {
	private static final List<EntityType<? extends Mob>> HARDER = List.of(EntityTypes.BLAZE, EntityTypes.GHAST, EntityTypes.HOGLIN, EntityTypes.ZOGLIN,
		EntityTypes.MAGMA_CUBE, EntityTypes.PIGLIN, EntityTypes.PIGLIN_BRUTE, EntityTypes.WITHER_SKELETON, EntityTypes.ZOMBIFIED_PIGLIN, HordeMobs.PIGLIN, HordeMobs.RAISED);
	private static final List<EntityType<? extends Mob>> SAME = List.of(EntityTypes.SKELETON, EntityTypes.ENDERMAN, EntityTypes.WITHER, EntityTypes.ZOMBIE, HordeMobs.NECROMANCER);
	private static final List<Item> IRON = List.of(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);
	private static final List<Item> DIAMOND = List.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
	private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

	/** In survival, facing south, and ready to be hurt. */
	private static ServerPlayer player(GameTestHelper helper) {
		ServerPlayer player = ArenaFightTests.player(helper.getLevel(), helper.absoluteVec(new Vec3(3.5, 1, 1.5)));
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setNoGravity(true);
		return player;
	}

	/** Three blocks in front of the player. */
	private static <T extends Mob> T mob(GameTestHelper helper, EntityType<T> type) {
		T mob = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		mob.snapTo(helper.absoluteVec(new Vec3(3.5, 1, 4.5)));
		return mob;
	}

	private static Mob swordsman(GameTestHelper helper, EntityType<? extends Mob> type) {
		Mob mob = mob(helper, type);
		mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_SWORD));
		// The sword's damage counts from the mob's next tick.
		mob.tick();
		return mob;
	}

	/** Only for this long. Other tests run beside this one. */
	private static void on(Difficulty difficulty, ServerLevel level, Runnable test) {
		Difficulty before = level.getDifficulty();
		level.getServer().setDifficulty(difficulty, true);
		try {
			test.run();
		} finally {
			level.getServer().setDifficulty(before, true);
		}
	}

	private static float lost(ServerPlayer player, DamageSource source, float damage) {
		player.setHealth(20);
		player.damageCooldownTime = 0;
		player.hurtServer(player.level(), source, damage);
		return 20 - player.getHealth();
	}

	@GameTest
	public void onlyTheNethersMobsHitHarder(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		DamageSources sources = level.damageSources();
		ServerPlayer player = player(helper);
		on(Difficulty.NORMAL, level, () -> {
			HARDER.forEach(type -> helper.assertValueEqual(lost(player, sources.mobAttack(mob(helper, type)), 4), 6F, "a hit of 4 from " + type));
			SAME.forEach(type -> helper.assertValueEqual(lost(player, sources.mobAttack(mob(helper, type)), 4), 4F, "a hit of 4 from " + type));
			helper.assertValueEqual(lost(player, sources.thorns(mob(helper, EntityTypes.PIGLIN)), 4), 4F, "a Piglin's Thorns");
			helper.assertValueEqual(lost(player, sources.onFire(), 1), 1F, "burning");
			helper.assertValueEqual(lost(player, sources.wither(), 1), 1F, "the Wither effect");
		});
		// Easy takes 4 down to 3, and Hard takes it up to 6.
		on(Difficulty.EASY, level, () -> helper.assertValueEqual(lost(player, sources.mobAttack(mob(helper, EntityTypes.HOGLIN)), 4), 4.5F, "a hit of 4 on Easy"));
		on(Difficulty.HARD, level, () -> helper.assertValueEqual(lost(player, sources.mobAttack(mob(helper, EntityTypes.HOGLIN)), 4), 9F, "a hit of 4 on Hard"));
		ArenaFightTests.leave(player);
		helper.succeed();
	}

	@GameTest
	public void theirProjectilesHitHarderUntilKnockedBack(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		DamageSources sources = level.damageSources();
		ServerPlayer player = player(helper);
		on(Difficulty.NORMAL, level, () -> {
			Mob piglin = mob(helper, EntityTypes.PIGLIN), ghast = helper.spawnWithNoFreeWill(EntityTypes.GHAST, new BlockPos(3, 1, 6));
			Arrow bolt = new Arrow(level, piglin, new ItemStack(Items.ARROW), new ItemStack(Items.CROSSBOW));
			helper.assertValueEqual(lost(player, sources.arrow(bolt, piglin), 4), 6F, "a Piglin's bolt");
			LargeFireball fireball = new LargeFireball(level, ghast, new Vec3(0, 0, -1), 1);
			level.addFreshEntity(fireball);
			helper.assertValueEqual(lost(player, sources.fireball(fireball, fireball.getOwner()), 4), 6F, "a Ghast's fireball");
			helper.assertValueEqual(lost(player, sources.explosion(fireball, fireball.getOwner()), 4), 6F, "its explosion");
			PrimedTnt tnt = new PrimedTnt(level, player.getX(), player.getY(), player.getZ(), (LivingEntity) fireball.getOwner());
			helper.assertValueEqual(lost(player, sources.explosion(tnt, tnt.getOwner()), 4), 4F, "TNT a Ghast set off");
			player.attack(fireball);
			helper.assertTrue(fireball.getOwner() == player, "it's the player's now, not " + fireball.getOwner());
			helper.assertValueEqual(lost(player, sources.fireball(fireball, fireball.getOwner()), 4), 4F, "a fireball a player hit back");
			fireball.discard();
			ghast.discard();
		});
		ArenaFightTests.leave(player);
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void aBlazesFireballHitsHarder(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		player.setHealth(20);
		Mob blaze = helper.spawnWithNoFreeWill(EntityTypes.BLAZE, new BlockPos(3, 1, 6));
		SmallFireball fireball = new SmallFireball(helper.getLevel(), blaze, new Vec3(0, 0, -1));
		fireball.setPos(helper.absoluteVec(new Vec3(3.5, 2, 4.5)));
		helper.getLevel().addFreshEntity(fireball);
		helper.startSequence()
			.thenWaitUntil(() -> helper.assertTrue(player.getHealth() < 20, "it hasn't hit yet"))
			.thenExecute(() -> {
				helper.assertValueEqual(20 - player.getHealth(), 7.5F, "vanilla's 5, half as much again");
				ArenaFightTests.leave(player);
			})
			.thenSucceed();
	}

	@GameTest
	public void theyHitOtherMobsAsHardAsEver(GameTestHelper helper) {
		on(Difficulty.NORMAL, helper.getLevel(), () -> HARDER.forEach(type -> {
			Mob hoglin = mob(helper, EntityTypes.HOGLIN);
			hoglin.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(mob(helper, type)), 4);
			helper.assertValueEqual(hoglin.getMaxHealth() - hoglin.getHealth(), 4F, "a hit of 4 from " + type);
		}));
		helper.succeed();
	}

	@GameTest
	public void aPiglinsSwordKillsInFewerHits(GameTestHelper helper) {
		record Case(Difficulty difficulty, List<Item> armor, int points, int hits) {
		}
		for (Case now : List.of(new Case(Difficulty.NORMAL, IRON, 15, 3), new Case(Difficulty.NORMAL, DIAMOND, 20, 6),
			new Case(Difficulty.HARD, IRON, 15, 2), new Case(Difficulty.HARD, DIAMOND, 20, 3))) {
			for (EntityType<? extends Mob> type : List.of(EntityTypes.PIGLIN, HordeMobs.PIGLIN)) {
				ServerPlayer player = player(helper);
				for (int i = 0; i < SLOTS.size(); i++) {
					player.setItemSlot(SLOTS.get(i), new ItemStack(now.armor.get(i)));
				}
				player.doTick();
				helper.assertValueEqual(player.getArmorValue(), now.points, "armour points");
				Mob piglin = swordsman(helper, type);
				int[] hits = {0};
				on(now.difficulty, helper.getLevel(), () -> {
					for (player.setHealth(20); !player.isDeadOrDying() && hits[0] < 20; hits[0]++) {
						player.damageCooldownTime = 0;
						piglin.doHurtTarget(helper.getLevel(), player);
					}
				});
				ArenaFightTests.leave(player);
				helper.assertValueEqual(hits[0], now.hits, type + "'s hits to kill on " + now);
			}
		}
		helper.succeed();
	}

	@GameTest
	public void blockingCostsTheShieldMore(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		ItemStack shield = new ItemStack(Items.SHIELD);
		EnchantingTests.raiseShield(player, shield);
		Mob piglin = swordsman(helper, EntityTypes.PIGLIN);
		on(Difficulty.NORMAL, helper.getLevel(), () -> piglin.doHurtTarget(helper.getLevel(), player));
		helper.assertValueEqual(player.getHealth(), 20F, "health behind the shield");
		// 1 and the damage. The sword does 8, and 12 with the increase.
		helper.assertValueEqual(player.getOffhandItem().getDamageValue(), 13, "the shield's wear");
		ArenaFightTests.leave(player);
		helper.succeed();
	}
}
