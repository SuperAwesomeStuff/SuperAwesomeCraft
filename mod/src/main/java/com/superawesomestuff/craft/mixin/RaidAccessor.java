package com.superawesomestuff.craft.mixin;

import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.raid.Raid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Who helped win a raid, for Village standing. */
@Mixin(Raid.class)
public interface RaidAccessor {
	@Accessor("heroesOfTheVillage")
	Set<UUID> superawesomecraft$heroes();
}
