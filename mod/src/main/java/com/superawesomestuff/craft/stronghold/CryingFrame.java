package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.mixin.PortalShapeAccessor;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.portal.PortalShape;
import org.jspecify.annotations.Nullable;

/** A dark frame of crying obsidian that a player can light. The sizes and rules are vanilla's own for an ordinary one. */
public record CryingFrame(Direction.Axis axis, BoundingBox inside) {
	/** The one round here, if there is one. The arena's own doesn't count until he's beaten. */
	public static Optional<CryingFrame> findLightable(Level level, BlockPos pos, Direction.Axis preferred) {
		BlockGetter seen = new AsOrdinary(level);
		return Stream.of(preferred, preferred == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X)
			.map(axis -> PortalShape.findAnyShape(seen, pos, axis))
			.filter(shape -> shape.isValid() && ((PortalShapeAccessor) shape).superawesomecraft$numPortalBlocks() == 0)
			.map(shape -> of((PortalShapeAccessor) shape))
			.filter(frame -> !(level instanceof ServerLevel server && Arenas.isShut(server, frame.inside)))
			.findFirst();
	}

	/** Whether the lit portal here still has its whole frame. */
	static boolean isWhole(BlockGetter level, BlockPos pos, Direction.Axis axis) {
		return PortalShape.findAnyShape(new AsOrdinary(level), pos, axis).isComplete();
	}

	private static CryingFrame of(PortalShapeAccessor shape) {
		BlockPos corner = shape.superawesomecraft$bottomLeft();
		BlockPos opposite = corner.above(shape.superawesomecraft$height() - 1).relative(shape.superawesomecraft$rightDir(), shape.superawesomecraft$width() - 1);
		return new CryingFrame(shape.superawesomecraft$axis(), BoundingBox.fromCorners(corner, opposite));
	}

	void light(Level level) {
		BlockState portal = StrongholdItems.PORTAL.defaultBlockState().setValue(CryingPortalBlock.AXIS, this.axis).setValue(CryingPortalBlock.NEEDS_FRAME, true);
		BlockPos.betweenClosedStream(this.inside).forEach(pos -> level.setBlock(pos, portal, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
	}

	/** The world with crying obsidian and its portals in place of ordinary ones, which count as any other block. {@link PortalShape} only knows those. */
	private record AsOrdinary(BlockGetter level) implements BlockGetter {
		@Override
		public BlockState getBlockState(BlockPos pos) {
			BlockState state = this.level.getBlockState(pos);
			if (state.isAir() || state.is(BlockTags.FIRE)) {
				return state;
			}
			return (state.is(Blocks.CRYING_OBSIDIAN) ? Blocks.OBSIDIAN : state.is(StrongholdItems.PORTAL) ? Blocks.NETHER_PORTAL : Blocks.STONE).defaultBlockState();
		}

		@Override
		public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
			return this.level.getBlockEntity(pos);
		}

		@Override
		public FluidState getFluidState(BlockPos pos) {
			return this.level.getFluidState(pos);
		}

		@Override
		public int getHeight() {
			return this.level.getHeight();
		}

		@Override
		public int getMinY() {
			return this.level.getMinY();
		}
	}
}
