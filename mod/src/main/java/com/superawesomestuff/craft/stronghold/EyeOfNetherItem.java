package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.SuperAwesomeCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.Vec3;

/** Flies towards the nearest Nether Stronghold, and may break, just as an Eye of Ender does for vanilla's. */
public class EyeOfNetherItem extends Item {
	/** What it looks for. */
	public static final TagKey<Structure> LOCATED = TagKey.create(Registries.STRUCTURE, SuperAwesomeCraft.id("eye_of_nether_located"));

	public EyeOfNetherItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!(level instanceof ServerLevel server)) {
			return InteractionResult.SUCCESS;
		}
		BlockPos fort = server.findNearestMapStructure(LOCATED, player.blockPosition(), 100, false);
		if (fort == null) {
			player.sendOverlayMessage(Component.translatable("item.superawesomecraft.eye_of_nether.nothing"));
			return InteractionResult.CONSUME;
		}
		ItemStack stack = player.getItemInHand(hand);
		EyeOfEnder eye = new EyeOfEnder(level, player.getX(), player.getY(0.5), player.getZ());
		eye.setItem(stack);
		eye.signalTo(Vec3.atLowerCornerOf(fort));
		level.gameEvent(GameEvent.PROJECTILE_SHOOT, eye.position(), GameEvent.Context.of(player));
		level.addFreshEntity(eye);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 1,
			Mth.lerp(level.getRandom().nextFloat(), 0.33F, 0.5F));
		stack.consume(1, player);
		player.awardStat(Stats.ITEM_USED.get(this));
		return InteractionResult.SUCCESS_SERVER;
	}
}
