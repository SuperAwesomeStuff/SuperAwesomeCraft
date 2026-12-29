package com.superawesomestuff.craft.mixin;

import com.superawesomestuff.craft.enchanting.Grapple;
import com.superawesomestuff.craft.enchanting.GrappleRider;
import com.superawesomestuff.craft.enchanting.GrappleRope;
import com.superawesomestuff.craft.fishing.RodCast;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every fishing rod is cast like a bow: hold use to charge, let go to cast (see {@link RodCast}). With a hook out, use
 * reels it in as vanilla does, or lets go of a Grapple rope (docs/season-1/getting-around/README.md).
 */
@Mixin(FishingRodItem.class)
public abstract class FishingRodCastMixin extends Item {
	private FishingRodCastMixin(Item.Properties properties) {
		super(properties);
	}

	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void superawesomecraft$chargeOrLetGo(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		FishingHook hook = player.fishing;
		if (hook == null) {
			if (((GrappleRider) player).superawesomecraft$roped() && Grapple.level(level.registryAccess(), player.getItemInHand(hand)) > 0) {
				cir.setReturnValue(InteractionResult.FAIL);
				return;
			}
			player.startUsingItem(hand);
			cir.setReturnValue(InteractionResult.CONSUME);
			return;
		}
		GrappleRope rope = (GrappleRope) hook;
		if (GrappleRope.holding(hook) != null) {
			rope.superawesomecraft$letGo();
		} else if (!rope.superawesomecraft$loose()) {
			return;
		} else if (!Grapple.grounded(player)) {
			cir.setReturnValue(InteractionResult.FAIL);
			return;
		} else if (!level.isClientSide()) {
			// Taken back without vanilla's reel-in, which would wear the rod again.
			hook.discard();
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.NEUTRAL,
			1.0F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
		player.getItemInHand(hand).causeUseVibration(player, GameEvent.ITEM_INTERACT_FINISH);
		cir.setReturnValue(InteractionResult.SUCCESS);
	}

	@Override
	public boolean releaseUsing(ItemStack rod, Level level, LivingEntity entity, int remainingTime) {
		if (!(entity instanceof Player player) || player.fishing != null) {
			return false;
		}
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL,
			0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
		if (level instanceof ServerLevel serverLevel) {
			int lureSpeed = (int) (EnchantmentHelper.getFishingTimeReduction(serverLevel, rod, player) * 20.0F);
			int luck = EnchantmentHelper.getFishingLuckBonus(serverLevel, rod, player);
			int grapple = Grapple.level(serverLevel.registryAccess(), rod);
			double reach = RodCast.reach(this.getUseDuration(rod, player) - remainingTime, grapple);
			// Set before the hook joins the level, so clients are sent this flight and not vanilla's random one.
			Projectile.spawnProjectile(new FishingHook(player, level, luck, lureSpeed), serverLevel, rod, hook -> {
				Vec3 velocity = RodCast.velocity(player.getLookAngle(), reach);
				hook.setDeltaMovement(velocity);
				((GrappleRope) hook).superawesomecraft$setGrappleLevel(grapple);
			});
		}
		player.awardStat(Stats.ITEM_USED.get(this));
		rod.causeUseVibration(player, GameEvent.ITEM_INTERACT_START);
		player.swing(player.getUsedItemHand(), rod.getInteractAnimation(), false);
		return true;
	}

	@Override
	public int getUseDuration(ItemStack rod, LivingEntity user) {
		return 72000;
	}
}
