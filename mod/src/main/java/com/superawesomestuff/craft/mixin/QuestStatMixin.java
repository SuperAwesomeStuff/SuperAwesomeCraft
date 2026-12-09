package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.quest.QuestBoard;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Stat quests (fish caught, blocks ridden) count the vanilla statistic as it goes up (see {@link QuestBoard#onStat}). */
@Mixin(ServerPlayer.class)
public abstract class QuestStatMixin {
	@Inject(method = "awardStat", at = @At("HEAD"))
	private void superawesomecraft$statQuest(Stat<?> stat, int count, CallbackInfo ci) {
		if (stat.getType() == Stats.CUSTOM && stat.getValue() instanceof Identifier id) {
			QuestBoard.onStat((ServerPlayer) (Object) this, id, count);
		}
	}
}
