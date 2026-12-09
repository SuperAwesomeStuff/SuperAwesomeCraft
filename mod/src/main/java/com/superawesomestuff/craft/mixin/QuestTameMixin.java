package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.quest.QuestBoard;
import com.superawesomestuff.craft.village.quest.QuestTemplate;
import net.minecraft.advancements.triggers.TameAnimalTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Taming any animal (the vanilla advancement trigger) counts for a tame quest. */
@Mixin(TameAnimalTrigger.class)
public abstract class QuestTameMixin {
	@Inject(method = "trigger", at = @At("HEAD"))
	private void superawesomecraft$tameQuest(ServerPlayer player, Animal animal, CallbackInfo ci) {
		QuestBoard.onDeed(player, animal.blockPosition(), QuestTemplate.Kind.TAME);
	}
}
