package com.superawesomestuff.craft.stronghold;

import com.mojang.serialization.MapCodec;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import java.util.List;
import java.util.Optional;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.AABB;

/**
 * Lights Nether portals, ordinary and crying obsidian ones, which nothing else does ({@link com.superawesomestuff.craft.mixin.PortalFireMixin}). Its fire is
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
		if (!light(level, pos, context.getHorizontalDirection().getCounterClockWise().getAxis())) {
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

	/** Opens a portal here, or else starts a soul fire. False if neither can be here. */
	private static boolean light(Level level, BlockPos pos, Direction.Axis axis) {
		boolean canOpen = level.dimension() == Level.OVERWORLD || level.dimension() == Level.NETHER;
		Optional<PortalShape> portal = canOpen ? PortalShape.findEmptyPortalShape(level, pos, axis) : Optional.empty();
		Optional<CryingFrame> crying = canOpen ? CryingFrame.findLightable(level, pos, axis) : Optional.empty();
		BlockState fire = Blocks.SOUL_FIRE.defaultBlockState();
		if (portal.isPresent()) {
			portal.get().createPortalBlocks(level);
		} else if (crying.isPresent()) {
			crying.get().light(level);
		} else if (fire.canSurvive(level, pos)) {
			level.setBlock(pos, fire, Block.UPDATE_ALL_IMMEDIATE);
		} else {
			return false;
		}
		return true;
	}

	/** What it does in a dispenser. Whatever else a flint and steel lights is left to vanilla's behaviour, which comes after this one. */
	public static final class Dispensed implements DispenseBehavior {
		private static final MapCodec<Dispensed> CODEC = MapCodec.unit(new Dispensed());
		static final ResourceKey<List<DispenseBehavior>> KEY = ResourceKey.create(Registries.DISPENSE_BEHAVIOR, SuperAwesomeCraft.id("soul_flint_and_steel"));

		private Dispensed() {
		}

		static void init() {
			Registry.register(BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE, SuperAwesomeCraft.id("light_soul_fire"), CODEC);
		}

		@Override
		public DispenseResult execute(BlockSource source, ItemStack stack) {
			ServerLevel level = source.level();
			Direction facing = source.state().getValue(DispenserBlock.FACING);
			BlockPos pos = source.pos().relative(facing);
			Direction.Axis axis = facing.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
			boolean explosive = !level.getEntitiesOfClass(SulfurCube.class, new AABB(pos), SulfurCube::canExplode).isEmpty();
			if (explosive || !level.getBlockState(pos).isAir() || !light(level, pos, axis)) {
				return DispenseResult.failure();
			}
			level.gameEvent(null, GameEvent.BLOCK_PLACE, pos);
			stack.hurtAndBreak(1, level, null, broken -> { });
			return DispenseResult.success(stack);
		}

		@Override
		public void playSuccessSound(BlockSource source) {
			playSound(source.level(), source.pos().relative(source.state().getValue(DispenserBlock.FACING)), SoundSource.BLOCKS);
		}

		@Override
		public MapCodec<Dispensed> codec() {
			return CODEC;
		}
	}
}
