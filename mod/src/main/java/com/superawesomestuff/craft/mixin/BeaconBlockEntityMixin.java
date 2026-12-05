package com.superawesomestuff.craft.mixin;

import com.google.gson.JsonObject;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Codec;
import com.superawesomestuff.craft.beacon.BeaconConfig;
import com.superawesomestuff.craft.beacon.BeaconPower;
import com.superawesomestuff.craft.beacon.PowerBeacon;
import com.superawesomestuff.craft.beacon.PowerBeaconMenu;
import com.superawesomestuff.craft.playtest.PlaytestLog;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.LockCode;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The power beacon (docs/season-1/beacons/README.md) on the vanilla beacon block entity. The pyramid check counts up to
 * {@code max_layers} layers and adds up their power; applying effects gives every effect in the setup that the power pays
 * for, at its level, within the range the leftover power buys. The vanilla primary and secondary effects are only read once,
 * to turn an old beacon's setup into steps. Opening it shows {@link PowerBeaconMenu}, with no payment slot.
 */
@Mixin(BeaconBlockEntity.class)
public abstract class BeaconBlockEntityMixin extends BlockEntity implements PowerBeacon {
	@Unique
	private static final String STEPS_TAG = "superawesomecraft:beacon_steps";
	@Unique
	private static final String POWER_TAG = "superawesomecraft:beacon_power";
	@Unique
	private static final String PLACER_TAG = "superawesomecraft:beacon_placer";

	@Shadow
	private @Nullable Holder<MobEffect> primaryPower;
	@Shadow
	private @Nullable Holder<MobEffect> secondaryPower;
	@Shadow
	private LockCode lockKey;
	@Shadow
	private int levels;

	@Unique
	private final List<Integer> superawesomecraft$steps = new ArrayList<>();
	@Unique
	private int superawesomecraft$power;
	@Unique
	private java.util.@Nullable UUID superawesomecraft$placer;

	@Override
	public java.util.@Nullable UUID superawesomecraft$placer() {
		return superawesomecraft$placer;
	}

	@Override
	public void superawesomecraft$setPlacer(java.util.UUID placer) {
		this.superawesomecraft$placer = placer;
		this.setChanged();
	}

	protected BeaconBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public int superawesomecraft$power() {
		return superawesomecraft$power;
	}

	@Override
	public int superawesomecraft$layers() {
		return levels;
	}

	@Override
	public List<Integer> superawesomecraft$steps() {
		return superawesomecraft$steps;
	}

	@Override
	public void superawesomecraft$setPyramid(int layers, int power) {
		this.levels = layers;
		this.superawesomecraft$power = power;
	}

	@Override
	public boolean superawesomecraft$click(ServerPlayer player, int effect, boolean add) {
		boolean changed = add
			? BeaconPower.add(superawesomecraft$steps, effect, superawesomecraft$power, BeaconConfig.get().stepCost)
			: BeaconPower.remove(superawesomecraft$steps, effect);
		if (!changed) {
			return false;
		}
		this.setChanged();
		if (this.level != null) {
			BeaconBlockEntity.playSound(this.level, this.worldPosition, SoundEvents.BEACON_POWER_SELECT);
		}
		JsonObject data = superawesomecraft$describe();
		data.addProperty("effect", BuiltInRegistries.MOB_EFFECT.getKey(BeaconPower.EFFECTS.get(effect).value()).toString());
		data.addProperty("added", add);
		PlaytestLog.event(player, "beacon_changed", data);
		return true;
	}

	@Unique
	private JsonObject superawesomecraft$describe() {
		BeaconConfig.Settings settings = BeaconConfig.get();
		int running = BeaconPower.affordable(superawesomecraft$steps, superawesomecraft$power, settings.stepCost);
		JsonObject data = new JsonObject();
		data.addProperty("x", this.worldPosition.getX());
		data.addProperty("y", this.worldPosition.getY());
		data.addProperty("z", this.worldPosition.getZ());
		if (this.level != null) {
			data.addProperty("dimension", this.level.dimension().identifier().toString());
		}
		if (superawesomecraft$placer != null) {
			data.addProperty("placer", superawesomecraft$placer.toString());
		}
		data.addProperty("layers", levels);
		data.addProperty("power", superawesomecraft$power);
		data.addProperty("range", BeaconPower.range(superawesomecraft$power, running, settings.baseRange, settings.stepCost));
		JsonObject effects = new JsonObject();
		int[] set = BeaconPower.levels(superawesomecraft$steps, running);
		for (int i = 0; i < set.length; i++) {
			if (set[i] > 0) {
				effects.addProperty(BuiltInRegistries.MOB_EFFECT.getKey(BeaconPower.EFFECTS.get(i).value()).toString(), set[i]);
			}
		}
		data.add("effects", effects);
		return data;
	}

	/** The pyramid check: up to {@code max_layers} layers, and their power. */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;updateBase(Lnet/minecraft/world/level/Level;III)I"))
	private static int superawesomecraft$scan(Level level, int x, int y, int z, Operation<Integer> original,
		@Local(argsOnly = true) BeaconBlockEntity entity) {
		BeaconPower.Pyramid pyramid = BeaconPower.scan(level, x, y, z);
		BeaconBlockEntityMixin self = (BeaconBlockEntityMixin) (Object) entity;
		int before = self.superawesomecraft$power;
		self.superawesomecraft$power = pyramid.power();
		if (before != pyramid.power() && !level.isClientSide()) {
			self.setChanged();
			self.levels = pyramid.layers();
			PlaytestLog.worldEvent("beacon_power", self.superawesomecraft$describe());
		}
		return pyramid.layers();
	}

	/** Gives every effect the power pays for, at its level, to players within the range. */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;applyEffects(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;ILnet/minecraft/core/Holder;Lnet/minecraft/core/Holder;)V"))
	private static void superawesomecraft$apply(Level level, BlockPos pos, int layers, Holder<MobEffect> primary, Holder<MobEffect> secondary,
		Operation<Void> original, @Local(argsOnly = true) BeaconBlockEntity entity) {
		if (level.isClientSide()) {
			return;
		}
		BeaconBlockEntityMixin self = (BeaconBlockEntityMixin) (Object) entity;
		BeaconConfig.Settings settings = BeaconConfig.get();
		List<Integer> steps = self.superawesomecraft$steps;
		int running = BeaconPower.affordable(steps, self.superawesomecraft$power, settings.stepCost);
		if (running == 0) {
			return;
		}
		int[] effectLevels = BeaconPower.levels(steps, running);
		int range = BeaconPower.range(self.superawesomecraft$power, running, settings.baseRange, settings.stepCost);
		int duration = (9 + layers * 2) * 20;
		for (Player player : level.players()) {
			if (Math.abs(player.getX() - (pos.getX() + 0.5)) > range + 0.5 || Math.abs(player.getZ() - (pos.getZ() + 0.5)) > range + 0.5
				|| player.getY() < pos.getY() - range || player.isSpectator()) {
				continue;
			}
			for (int i = 0; i < effectLevels.length; i++) {
				if (effectLevels[i] > 0) {
					player.addEffect(new MobEffectInstance(BeaconPower.EFFECTS.get(i), duration, Math.min(effectLevels[i], BeaconPower.TOP_LEVEL) - 1, true, true));
				}
			}
			PlaytestLog.count(player, "beacon_seconds", 4);
			if (self.superawesomecraft$placer != null && !self.superawesomecraft$placer.equals(player.getUUID())) {
				PlaytestLog.count(player, "beacon_seconds_others", 4);
			}
		}
	}

	@Inject(method = "createMenu", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$menu(int containerId, Inventory inventory, Player player, CallbackInfoReturnable<AbstractContainerMenu> cir) {
		if (this.lockKey.canUnlock(player) && this.level != null) {
			cir.setReturnValue(new PowerBeaconMenu(containerId, inventory, this, ContainerLevelAccess.create(this.level, this.getBlockPos())));
		}
	}

	@Inject(method = "saveAdditional", at = @At("TAIL"))
	private void superawesomecraft$save(ValueOutput output, CallbackInfo ci) {
		List<String> ids = new ArrayList<>();
		for (int effect : superawesomecraft$steps) {
			ids.add(BuiltInRegistries.MOB_EFFECT.getKey(BeaconPower.EFFECTS.get(effect).value()).toString());
		}
		output.store(STEPS_TAG, Codec.STRING.listOf(), ids);
		output.putInt(POWER_TAG, superawesomecraft$power);
		if (superawesomecraft$placer != null) {
			output.putString(PLACER_TAG, superawesomecraft$placer.toString());
		}
	}

	@Inject(method = "loadAdditional", at = @At("TAIL"))
	private void superawesomecraft$load(ValueInput input, CallbackInfo ci) {
		superawesomecraft$steps.clear();
		superawesomecraft$power = input.getIntOr(POWER_TAG, 0);
		superawesomecraft$placer = input.getString(PLACER_TAG).map(id -> {
			try {
				return java.util.UUID.fromString(id);
			} catch (IllegalArgumentException e) {
				return null;
			}
		}).orElse(null);
		var saved = input.read(STEPS_TAG, Codec.STRING.listOf());
		if (saved.isPresent()) {
			for (String id : saved.get()) {
				Identifier key = Identifier.tryParse(id);
				int effect = key == null ? -1 : BuiltInRegistries.MOB_EFFECT.get(key).map(BeaconPower::index).orElse(-1);
				if (effect >= 0) {
					superawesomecraft$steps.add(effect);
				}
			}
			return;
		}
		// A beacon from before the rework: its primary effect, then its secondary (level II of the primary, or Regeneration).
		if (primaryPower != null && BeaconPower.index(primaryPower) >= 0) {
			superawesomecraft$steps.add(BeaconPower.index(primaryPower));
			if (secondaryPower != null && BeaconPower.index(secondaryPower) >= 0) {
				superawesomecraft$steps.add(BeaconPower.index(Objects.requireNonNull(secondaryPower)));
			}
		}
	}
}
