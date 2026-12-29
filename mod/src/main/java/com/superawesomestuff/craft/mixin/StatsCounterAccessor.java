package com.superawesomestuff.craft.mixin;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatsCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the playtest log see every vanilla stat a player has. */
@Mixin(StatsCounter.class)
public interface StatsCounterAccessor {
	@Accessor("stats")
	Object2IntMap<Stat<?>> superawesomecraft$stats();
}
