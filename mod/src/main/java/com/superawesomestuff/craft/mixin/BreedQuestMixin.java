package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.quest.QuestBoard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Breeding counts toward Village animal quests, credited to the player who fed the parents. */
@Mixin(Animal.class)
public abstract class BreedQuestMixin {
	@Inject(method = "finalizeSpawnChildFromBreeding", at = @At("HEAD"))
	private void superawesomecraft$breedQuest(ServerLevel level, Animal partner, @Nullable AgeableMob offspring, CallbackInfo ci) {
		Animal self = (Animal) (Object) this;
		ServerPlayer player = self.getLoveCause() != null ? self.getLoveCause() : partner.getLoveCause();
		if (offspring != null && player != null) {
			QuestBoard.onBreed(level, offspring, player);
			if (offspring instanceof net.minecraft.world.entity.animal.equine.AbstractHorse foal && com.superawesomestuff.craft.mount.MountStats.applies(foal)) {
				com.superawesomestuff.craft.playtest.PlaytestLog.event(player, "mount_bred", com.superawesomestuff.craft.mount.MountStats.describe(foal, self, partner));
			}
		}
	}
}
