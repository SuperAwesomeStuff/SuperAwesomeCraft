package com.superawesomestuff.craft.stronghold;

import com.superawesomestuff.craft.stronghold.StrongholdLayout.Spike;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/** What shows above ground: a black slab over the way in, and warnings that say to stay away. */
final class StrongholdSurface {
	static final int SLAB_DEPTH = 2;
	private static final int SLAB_RADIUS = 9;
	/** Blocks above the slab that are kept clear. */
	private static final int CLEARED = 14;
	/** A spike's radius at the very end. Any less and its last blocks would only touch at their corners. */
	private static final double TIP = 0.75;

	private StrongholdSurface() {
	}

	static void field(StrongholdCanvas canvas, StrongholdPiece.Part.Field field) {
		BlockPos middle = field.entrance();
		for (int x = -SLAB_RADIUS - 1; x <= SLAB_RADIUS + 1; x++) {
			for (int z = -SLAB_RADIUS - 1; z <= SLAB_RADIUS + 1; z++) {
				BlockPos pos = middle.offset(x, 0, z);
				double out = Math.sqrt(x * x + z * z);
				if (out > SLAB_RADIUS + 0.4) {
					continue;
				}
				for (int up = 1; up <= CLEARED; up++) {
					canvas.set(pos.above(up), Blocks.AIR);
				}
				canvas.set(pos, canvas.blocks.slab(pos, out, SLAB_RADIUS));
				for (int down = 1; down <= 6; down++) {
					canvas.set(pos.below(down), down < SLAB_DEPTH ? Blocks.DEEPSLATE_TILES : Blocks.COBBLED_DEEPSLATE);
				}
			}
		}
		for (Spike spike : field.spikes()) {
			spike(canvas, spike);
		}
	}

	/** Round at right angles to the way it points, whichever way that is. In flat layers it would look like a stack of plates. */
	private static void spike(StrongholdCanvas canvas, Spike spike) {
		Vec3 root = Vec3.atLowerCornerOf(spike.root()), way = Vec3.atLowerCornerOf(spike.tip()).subtract(root);
		canvas.within(box(spike), pos -> {
			Vec3 out = Vec3.atLowerCornerOf(pos).subtract(root);
			double along = Math.clamp(out.dot(way) / way.lengthSqr(), 0, 1);
			if (out.distanceTo(way.scale(along)) <= Mth.lerp(along, spike.radius(), TIP)) {
				canvas.set(pos, canvas.blocks.spike(pos, along));
			}
		});
	}

	/** Nothing may be drawn outside this. */
	static BoundingBox box(StrongholdPiece.Part.Field field) {
		BoundingBox slab = new BoundingBox(field.entrance()).inflatedBy(SLAB_RADIUS, CLEARED, SLAB_RADIUS);
		return Stream.concat(Stream.of(slab), field.spikes().stream().map(StrongholdSurface::box)).reduce(BoundingBox::encapsulating).orElseThrow();
	}

	private static BoundingBox box(Spike spike) {
		return BoundingBox.fromCorners(spike.root(), spike.tip()).inflatedBy(Mth.ceil(spike.radius()));
	}
}
