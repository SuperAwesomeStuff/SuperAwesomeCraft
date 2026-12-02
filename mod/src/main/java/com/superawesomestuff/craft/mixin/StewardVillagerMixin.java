package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.Stewards;
import com.superawesomestuff.craft.village.VillageTrades;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lets unemployed Villagers take a bell and become its Steward, and keeps every Villager's trades at its Village's level. */
@Mixin(Villager.class)
public abstract class StewardVillagerMixin {
	@Inject(method = "customServerAiStep", at = @At("TAIL"))
	private void superawesomecraft$takeBell(ServerLevel level, CallbackInfo ci) {
		Stewards.tick(level, (Villager) (Object) this);
		VillageTrades.tick(level, (Villager) (Object) this);
		com.superawesomestuff.craft.village.build.Builders.tick(level, (Villager) (Object) this);
		com.superawesomestuff.craft.village.Talking.tick(level, (Villager) (Object) this);
	}
}
