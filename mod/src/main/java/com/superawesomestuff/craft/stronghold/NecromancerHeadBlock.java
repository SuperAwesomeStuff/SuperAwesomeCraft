package com.superawesomestuff.craft.stronghold;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The trophy for beating the necromancer. It stands on a floor or hangs on a wall. {@code tools/necromancer/head.py} makes its models from his. */
public class NecromancerHeadBlock extends Block {
	/** Where he looks. */
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty HANGING = BooleanProperty.create("hanging");
	private static final VoxelShape STANDING = Block.box(2, 0, 2, 14, 11, 14);

	public NecromancerHeadBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HANGING, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, HANGING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		return face.getAxis().isHorizontal() ? this.defaultBlockState().setValue(FACING, face).setValue(HANGING, true)
			: this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (!state.getValue(HANGING)) {
			return STANDING;
		}
		return switch (state.getValue(FACING)) {
			case SOUTH -> Block.box(2, 3, 0, 14, 14, 12);
			case WEST -> Block.box(4, 3, 2, 16, 14, 14);
			case EAST -> Block.box(0, 3, 2, 12, 14, 14);
			default -> Block.box(2, 3, 4, 14, 14, 16);
		};
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
