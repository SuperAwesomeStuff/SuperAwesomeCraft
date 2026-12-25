package com.superawesomestuff.craft.stronghold;

import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The necromancer's hex: a circle on the floor that fills up and then goes off, with whatever players built in it. His last one,
 * under him as he dies, keeps growing until it does.
 */
public class HexCircle extends Entity {
	public static final int FUSE = 52, LAST_FUSE = 160;
	/** How long the blast shows. */
	private static final int BLAST = 8, LAST_BLAST = 24;
	private static final double DOWN = 3, UP = 4;
	private static final float DAMAGE = 14;
	/** The last one starts and ends this big. Its edge is about as fast as someone walking, so they have to run. */
	public static final float LAST_FROM = 3, LAST_RADIUS = 36;
	/** In its middle, and at its edge. */
	private static final float LAST_DAMAGE = 28, LAST_LEAST_DAMAGE = 10;
	/** The bright parts of crying obsidian. */
	private static final DustParticleOptions PURPLE = new DustParticleOptions(0x8308E4, 2);
	private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(HexCircle.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Boolean> LAST = SynchedEntityData.defineId(HexCircle.class, EntityDataSerializers.BOOLEAN);

	private @Nullable PiglinNecromancer owner;
	private @Nullable HordeFight fight;

	public HexCircle(EntityType<? extends HexCircle> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	/** Bigger in every wave, so there's further to run in the same time. */
	public static float radius(int wave) {
		return 3.5F + wave;
	}

	/** At this point between two ticks. */
	public float size(float partialTicks) {
		float full = this.entityData.get(RADIUS);
		return this.isLast() ? Mth.lerp(Math.min(1, (this.tickCount + partialTicks) / LAST_FUSE), LAST_FROM, full) : full;
	}

	public boolean isLast() {
		return this.entityData.get(LAST);
	}

	public int fuse() {
		return this.isLast() ? LAST_FUSE : FUSE;
	}

	public int blast() {
		return this.isLast() ? LAST_BLAST : BLAST;
	}

	static void place(PiglinNecromancer owner, HordeFight fight, Vec3 at) {
		place(owner, fight, at, radius(fight.wave()), false);
		HordeSounds.HEX_FUSE.play((ServerLevel) owner.level(), at);
	}

	/** The one he dies in. */
	static void placeLast(PiglinNecromancer owner, HordeFight fight, Vec3 at) {
		place(owner, fight, at, LAST_RADIUS, true);
		HordeSounds.LAST_FUSE.play((ServerLevel) owner.level(), at);
	}

	private static void place(PiglinNecromancer owner, HordeFight fight, Vec3 at, float radius, boolean last) {
		HexCircle hex = new HexCircle(HordeMobs.HEX, owner.level());
		hex.owner = owner;
		hex.fight = fight;
		hex.entityData.set(RADIUS, radius);
		hex.entityData.set(LAST, last);
		hex.snapTo(at);
		owner.level().addFreshEntity(hex);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel level) {
			int left = this.fuse() - this.tickCount;
			if (left >= 0 && (this.owner == null || this.owner.isRemoved() || !this.isLast() && this.owner.isDeadOrDying())) {
				HordeSounds.HEX_FUSE.stop(level);
				HordeSounds.LAST_FUSE.stop(level);
				this.discard();
			} else if (left < -this.blast()) {
				this.discard();
			} else if (left == 0) {
				this.goOff(level, this.owner);
			} else if (left == FUSE && this.isLast()) {
				// From here it sounds like any other, so that everyone knows how long they have.
				HordeSounds.HEX_FUSE.play(level, this.position());
			}
		}
	}

	/** Whether one of this size hurts someone who is this far from its middle. */
	public static boolean reaches(Vec3 way, float radius) {
		return way.horizontalDistance() <= radius + 0.3 && way.y >= -DOWN && way.y <= UP;
	}

	private void goOff(ServerLevel level, PiglinNecromancer owner) {
		Vec3 at = this.position();
		float radius = this.size(0);
		boolean last = this.isLast();
		level.sendParticles(last ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, true, false, at.x, at.y + 1, at.z, last ? 30 : 6, radius * 0.4, 0.6, radius * 0.4, 0);
		level.sendParticles(PURPLE, true, false, at.x, at.y + 1, at.z, last ? 1500 : 120, radius * 0.45, last ? 3 : 1, radius * 0.45, 0);
		(last ? HordeSounds.LAST_BLAST : HordeSounds.HEX_BLAST).play(level, at);
		DamageSource source = this.damageSources().explosion(this, owner);
		List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius, UP, radius), mob -> !HordeMobs.isHorde(mob));
		for (LivingEntity mob : inside) {
			Vec3 way = mob.position().subtract(at);
			float damage = last ? Mth.lerp((float) Math.min(1, way.horizontalDistance() / radius), LAST_DAMAGE, LAST_LEAST_DAMAGE) : DAMAGE;
			if (reaches(way, radius) && mob.hurtServer(level, source, damage)) {
				Vec3 out = way.multiply(1, 0, 1).normalize();
				mob.push(out.x * 0.5, 0.5, out.z * 0.5);
				mob.syncVelocity = true;
			}
		}
		this.fight.shatter(at, radius, DOWN, UP);
	}

	/** The game goes by how big something is, and this is far bigger than its box. */
	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 128 * 128;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		data.define(RADIUS, radius(1));
		data.define(LAST, false);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
