package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.DisarmCooldowns;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers which cooldowns came from a Bulwark disarm. */
@Mixin(ItemCooldowns.class)
public abstract class ItemCooldownsMixin implements DisarmCooldowns {
	/** Can hold groups whose cooldown is over, so only read it together with {@link #isOnCooldown}. */
	@Unique
	private final Set<Identifier> superawesomecraft$disarmed = new HashSet<>();

	@Shadow
	public abstract boolean isOnCooldown(ItemStack item);

	@Shadow
	public abstract Identifier getCooldownGroup(ItemStack item);

	@Shadow
	public abstract void addCooldown(Identifier cooldownGroup, int time);

	@Override
	public void superawesomecraft$disarm(ItemStack weapon, int ticks) {
		Identifier group = getCooldownGroup(weapon);
		addCooldown(group, ticks);
		superawesomecraft$disarmed.add(group);
	}

	@Override
	public boolean superawesomecraft$isDisarmed(ItemStack weapon) {
		return isOnCooldown(weapon) && superawesomecraft$disarmed.contains(getCooldownGroup(weapon));
	}

	/** A new cooldown replaces the old one, so it's only a disarm if {@link #superawesomecraft$disarm} says so. */
	@Inject(method = "addCooldown(Lnet/minecraft/resources/Identifier;I)V", at = @At("HEAD"))
	private void superawesomecraft$forgetDisarm(Identifier cooldownGroup, int time, CallbackInfo ci) {
		superawesomecraft$disarmed.remove(cooldownGroup);
	}
}
