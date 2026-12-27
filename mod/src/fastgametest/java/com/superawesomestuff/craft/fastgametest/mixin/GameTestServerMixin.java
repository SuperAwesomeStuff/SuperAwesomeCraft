package com.superawesomestuff.craft.fastgametest.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Arrays;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.GameTestServer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GameTestServer.class)
class GameTestServerMixin {
	/** The filter that build.gradle makes from {@code -Ptests} has a pattern for each class, separated by commas. */
	@WrapMethod(method = "getTestsForSelection")
	private static Stream<Holder.Reference<GameTestInstance>> eachPattern(HolderLookup.Provider registries, String selection, Operation<Stream<Holder.Reference<GameTestInstance>>> original) {
		return Arrays.stream(selection.split(",")).flatMap(pattern -> original.call(registries, pattern));
	}
}
