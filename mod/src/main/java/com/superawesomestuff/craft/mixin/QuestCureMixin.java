package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.quest.QuestBoard;
import com.superawesomestuff.craft.village.quest.QuestTemplate;
import net.minecraft.advancements.triggers.CuredZombieVillagerTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Curing a Zombie Villager (the vanilla advancement trigger) counts for a cure quest. */
@Mixin(CuredZombieVillagerTrigger.class)
public abstract class QuestCureMixin {
	@Inject(method = "trigger", at = @At("HEAD"))
	private void superawesomecraft$cureQuest(ServerPlayer player, Zombie zombie, Villager villager, CallbackInfo ci) {
		QuestBoard.onDeed(player, villager.blockPosition(), QuestTemplate.Kind.CURE);
	}
}
