package com.superawesomestuff.craft.stronghold;

import java.util.Optional;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.portal.PortalShape;

/**
 * Lights ordinary Nether portals, which nothing else does ({@link com.superawesomestuff.craft.mixin.PortalFireMixin}). Its fire is
 * soul fire, on any floor. Otherwise it's a flint and steel.
 */
public class SoulFlintAndSteelItem extends FlintAndSteelItem {
	public SoulFlintAndSteelItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockState clicked = level.getBlockState(context.getClickedPos());
		if (CampfireBlock.canLight(clicked) || CandleBlock.canLight(clicked) || CandleCakeBlock.canLight(clicked)) {
			return super.useOn(context);
		}
		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
		if (!level.getBlockState(pos).isAir() || !level.isInValidBounds(pos)) {
			return InteractionResult.FAIL;
		}
		boolean canOpen = level.dimension() == Level.OVERWORLD || level.dimension() == Level.NETHER;
		Optional<PortalShape> portal = canOpen ? PortalShape.findEmptyPortalShape(level, pos, context.getHorizontalDirection().getCounterClockWise().getAxis()) : Optional.empty();
		BlockState fire = Blocks.SOUL_FIRE.defaultBlockState();
		if (portal.isPresent()) {
			portal.get().createPortalBlocks(level);
		} else if (fire.canSurvive(level, pos)) {
			level.setBlock(pos, fire, Block.UPDATE_ALL_IMMEDIATE);
		} else {
			return InteractionResult.FAIL;
		}
		Player player = context.getPlayer();
		level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
		if (player instanceof ServerPlayer serverPlayer) {
			playSound(level, pos, player.getSoundSource());
			CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, pos, context.getItemInHand());
			context.getItemInHand().hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
		}
		return InteractionResult.SUCCESS;
	}
}
