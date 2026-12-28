package com.superawesomestuff.craft.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.portal.PortalShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PortalShape.class)
public interface PortalShapeAccessor {
	@Accessor("axis")
	Direction.Axis superawesomecraft$axis();

	@Accessor("rightDir")
	Direction superawesomecraft$rightDir();

	@Accessor("numPortalBlocks")
	int superawesomecraft$numPortalBlocks();

	@Accessor("bottomLeft")
	BlockPos superawesomecraft$bottomLeft();

	@Accessor("width")
	int superawesomecraft$width();

	@Accessor("height")
	int superawesomecraft$height();
}
