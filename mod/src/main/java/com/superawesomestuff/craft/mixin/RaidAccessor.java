package com.superawesomestuff.craft.mixin;

import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.raid.Raid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Who helped win a raid, for Village standing; and the wave count, for shorter level-up raids. */
@Mixin(Raid.class)
public interface RaidAccessor {
	@Accessor("heroesOfTheVillage")
	Set<UUID> superawesomecraft$heroes();

	@Accessor("numGroups")
	int superawesomecraft$numGroups();

	@Mutable
	@Accessor("numGroups")
	void superawesomecraft$setNumGroups(int numGroups);
}
