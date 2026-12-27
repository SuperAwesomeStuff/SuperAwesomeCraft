package com.superawesomestuff.craft.client.stronghold;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.superawesomestuff.craft.stronghold.HexCircle;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Shakes the view while the necromancer's beam burns, hardest as it fires and close to it, and more and more while he dies. The game's
 * Damage Tilt setting turns it down.
 */
public final class BeamShake {
	/** In degrees, at its worst. */
	private static final float MOST = 1.6F;
	/** How far from the beam it's still felt. */
	private static final float REACH = 40;
	private static float before, now;
	private static int ticks;

	private BeamShake() {
	}

	static void init() {
		ClientTickEvents.END_CLIENT_TICK.register(BeamShake::tick);
	}

	private static void tick(Minecraft client) {
		float wanted = 0;
		if (client.level != null && client.player != null) {
			for (Entity entity : client.level.entitiesForRendering()) {
				if (entity instanceof PiglinNecromancer mob && mob.isAlive() && mob.isBurning()) {
					Vec3 from = mob.position(), at = client.player.position().subtract(from);
					// Only the closest one counts, so several at once shake no harder than one.
					for (Vec3 end : mob.beamEnds()) {
						Vec3 way = end.subtract(from);
						double along = Math.clamp(at.dot(way) / Math.max(0.01, way.lengthSqr()), 0, 1);
						float close = 1 - (float) Math.min(1, at.distanceTo(way.scale(along)) / REACH);
						wanted = Math.max(wanted, close * (mob.beamTicks() - mob.beamWindUp() < 5 ? 1 : 0.4F));
					}
				} else if (entity instanceof PiglinNecromancer mob && mob.stance() == PiglinNecromancer.Stance.DYING) {
					wanted = Math.max(wanted, close(client.player, mob) * (0.2F + 0.4F * mob.deathTime / PiglinNecromancer.DEATH));
				} else if (entity instanceof HexCircle hex && hex.isLast() && hex.tickCount >= hex.fuse()) {
					wanted = Math.max(wanted, 0.4F + close(client.player, hex));
				}
			}
		}
		ticks++;
		before = now;
		now = wanted > now ? wanted : Mth.lerp(0.35F, now, wanted);
		if (now < 0.01F) {
			now = 0;
		}
	}

	private static float close(Entity player, Entity to) {
		return 1 - Math.min(1, player.distanceTo(to) / REACH);
	}

	/** From 0, usually up to 1. */
	public static float strength() {
		return now;
	}

	public static void apply(PoseStack poseStack, float partialTicks, float setting) {
		float much = Mth.lerp(partialTicks, before, now) * MOST * setting, at = ticks + partialTicks;
		if (much > 0) {
			poseStack.rotateDegrees(Axis.XP, Mth.sin(at * 2.9F) * much);
			poseStack.rotateDegrees(Axis.YP, Mth.sin(at * 2.3F + 1) * much * 0.7F);
			poseStack.rotateDegrees(Axis.ZP, Mth.sin(at * 3.7F + 2) * much * 0.8F);
		}
	}
}
