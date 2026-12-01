package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.village.build.Builders;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While the Builder is turned off (config), no Villager looks for a Builder's Bench as a job site. Jobless Villagers
 * search with the acquirable-job-site tag, which data packs can't switch at runtime, so the check is here.
 */
@Mixin(VillagerProfession.class)
public class BuilderJobSiteMixin {
	@Inject(method = "acquirableJobSite", at = @At("RETURN"), cancellable = true)
	private void superawesomecraft$skipBenchWhileBuilderIsOff(CallbackInfoReturnable<Predicate<Holder<PoiType>>> cir) {
		Predicate<Holder<PoiType>> vanilla = cir.getReturnValue();
		cir.setReturnValue(poi -> vanilla.test(poi) && (Builders.enabled() || !poi.is(Builders.POI)));
	}
}
