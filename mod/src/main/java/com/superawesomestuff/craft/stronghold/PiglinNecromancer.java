package com.superawesomestuff.craft.stronghold;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * The horde's leader. {@link HordeFight} decides his stance, and he picks his own attacks. Every attack shows for a second or so
 * before it lands. Only the hex breaks blocks, and only ones that players put there.
 */
public class PiglinNecromancer extends Monster {
	public enum Stance {
		/** In the air behind his worshippers' shield, attacking. */
		SHIELDED,
		/** On the ground just after it broke. */
		STUNNED,
		/** On foot, attacking, and open to any hit. */
		FIGHTING,
		/** In the air between two waves. Nothing hurts him, and he does nothing. */
		WITHDRAWN,
		/** Coming apart over his last hex. */
		DYING;

		public boolean flies() {
			return this == SHIELDED || this == WITHDRAWN;
		}
	}

	/**
	 * What he casts. Each shows for {@code windUp} ticks and then takes {@code lasts} more.
	 */
	public enum Cast {
		NONE(0, 0),
		/** A circle on the floor under them that goes off. It's bigger in every wave, and later ones go for more players at once. */
		HEX(14, 10),
		/**
		 * A thick red beam at where they stood when he started, which then drags slowly after whoever is nearest to it. In later
		 * waves he follows it with one or two quick ones ({@link #QUICK}), aimed ahead of whoever runs.
		 */
		BEAM(34, 28),
		/** The dead get up. */
		RAISE(34, 0);

		public final int windUp, lasts;

		Cast(int windUp, int lasts) {
			this.windUp = windUp;
			this.lasts = lasts;
		}
	}

	/** What he's doing, which is all his model needs to know. */
	public record Act(Stance stance, Cast cast) {
	}

	/**
	 * One of the beams that burst out of him as he dies.
	 *
	 * @param ticks since it first showed
	 */
	public record SkyBeam(Vec3 from, Vec3 to, float ticks) {
		/** How long each shows before it fires, and burns after that. */
		public static final int WIND_UP = 8, LASTS = 14;
		/** From one to the next, so that there are about three at once. */
		private static final int EVERY = 7;
	}

	/** How long he rises before he casts his last hex, and how long he takes to die in all. */
	public static final int LAST_HEX = 40, DEATH = LAST_HEX + HexCircle.LAST_FUSE + 1;
	private static final double RISES = 2.5;
	private static final DustParticleOptions RED = new DustParticleOptions(0xFF2A1C, 1.6F);
	private static final int STUN = 70;
	/** How long he takes to come down once his shield breaks. */
	private static final int FALL = 18;
	/** How far he leans out from his seat, to see whoever he's after past what's round him. */
	private static final double LEAN = 4;
	private static final double BEAM_REACH = 60;
	/** From its middle to its edge. */
	public static final float BEAM_RADIUS = 1.75F;
	/** Every half second. Armour doesn't help, but standing in it to the end leaves you just alive. */
	private static final float BEAM_DAMAGE = 6;
	/** How long each beam after the first shows before it fires. */
	public static final int QUICK = 16;
	/** How far ahead of them he aims those, in ticks. */
	private static final int LEAD = QUICK + 5;
	/** How far the beam moves each tick where it's level with whoever it's after. Walking is faster. */
	private static final double DRAG = 0.15;
	/** He casts this many other things between two beams on foot, and one from his seat. */
	private static final int BETWEEN_BEAMS = 2;
	private static final EntityDataAccessor<Integer> STANCE = SynchedEntityData.defineId(PiglinNecromancer.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> CAST = SynchedEntityData.defineId(PiglinNecromancer.class, EntityDataSerializers.INT);
	/** How many beams he has fired in this cast before this one. */
	private static final EntityDataAccessor<Integer> SHOT = SynchedEntityData.defineId(PiglinNecromancer.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Vector3fc> BEAM_END = SynchedEntityData.defineId(PiglinNecromancer.class, EntityDataSerializers.VECTOR3);

	private @Nullable HordeFight fight;
	private Vec3 perch = Vec3.ZERO, lean = Vec3.ZERO, fallsFrom = Vec3.ZERO, fallsTo = Vec3.ZERO;
	private int falling;
	private float leastHealth;
	private int stunned, casting, rest = 60, outOfReach, sinceBeam;
	private Cast last = Cast.NONE;
	private @Nullable LivingEntity prey;
	/** Where the dead he's calling get up. */
	private List<Vec3> graves = List.of();
	/** For drawing him: what he does now, what he did before that, and the tick it changed. */
	private Act act = new Act(Stance.FIGHTING, Cast.NONE), actBefore = this.act;
	private int actSince, shotSince;
	/** For drawing the beam: where it ends, and where it did a tick ago. */
	private Vec3 end = Vec3.ZERO, endBefore = Vec3.ZERO;
	/** Where his prey was a tick ago, and how it has been moving. */
	private Vec3 preyAt = Vec3.ZERO, preyMoves = Vec3.ZERO;

	public PiglinNecromancer(EntityType<? extends PiglinNecromancer> type, Level level) {
		super(type, level);
		this.xpReward = 0;
		this.setPersistenceRequired();
	}

	static AttributeSupplier.Builder attributes() {
		return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.ARMOR, 6)
			.add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 96).add(Attributes.SCALE, 1.35).add(Attributes.STEP_HEIGHT, 1.1);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(STANCE, Stance.FIGHTING.ordinal());
		data.define(CAST, 0);
		data.define(SHOT, 0);
		data.define(BEAM_END, new Vector3f());
	}

	public Stance stance() {
		return Stance.values()[this.entityData.get(STANCE)];
	}

	public Cast cast() {
		return Cast.values()[this.entityData.get(CAST)];
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
		super.onSyncedDataUpdated(data);
		if (CAST.equals(data) || SHOT.equals(data)) {
			this.shotSince = this.tickCount;
		}
		if (STANCE.equals(data) || CAST.equals(data)) {
			// Both can change in one tick, which is still one change.
			if (this.actSince != this.tickCount) {
				this.actBefore = this.act;
				this.actSince = this.tickCount;
			}
			this.act = new Act(this.stance(), this.cast());
		}
	}

	public Act act() {
		return this.act;
	}

	public Act actBefore() {
		return this.actBefore;
	}

	/** Where the beam starts if it ends there, just past the crook he holds out. */
	public Vec3 beamStart(Vec3 end) {
		Vec3 eye = this.crook();
		return eye.add(end.subtract(eye).normalize().scale(1.5));
	}

	private Vec3 crook() {
		return this.getEyePosition().add(0, -0.4, 0);
	}

	/** Which beam of this cast he's at, from 0. */
	public int shot() {
		return this.entityData.get(SHOT);
	}

	/** How long this beam shows before it fires. */
	public int beamWindUp() {
		return this.shot() > 0 ? QUICK : Cast.BEAM.windUp;
	}

	/** Since he started on this beam. */
	public int beamTicks() {
		return this.tickCount - this.shotSince;
	}

	public boolean isBurning() {
		return this.cast() == Cast.BEAM && this.beamTicks() >= this.beamWindUp();
	}

	/** Between two ticks, so that it moves smoothly. */
	public Vec3 beamEnd(float partialTicks) {
		return this.endBefore.lerp(this.end, partialTicks);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			this.endBefore = this.end;
			this.end = this.beamEnd();
			// A new beam, or one that slipped off an edge.
			if (this.beamTicks() <= 1 || !this.end.closerThan(this.endBefore, 8)) {
				this.endBefore = this.end;
			}
		}
	}

	public Vec3 beamEnd() {
		return new Vec3(this.entityData.get(BEAM_END));
	}

	/** How long he's been at it. */
	public int actTicks() {
		return this.tickCount - this.actSince;
	}

	// ---- What the fight tells him

	void join(HordeFight fight) {
		this.fight = fight;
	}

	void fly(Stance stance, Vec3 seat) {
		this.stance(stance);
		if (!this.position().closerThan(seat, LEAN * 2)) {
			this.blink(seat);
		}
		this.perch = seat;
		this.lean = seat;
	}

	/** @param leastHealth where this wave ends for him */
	void fall(Vec3 landing, float leastHealth) {
		this.leastHealth = leastHealth;
		this.stance(Stance.STUNNED);
		this.stunned = STUN;
		this.fallsFrom = this.position();
		this.fallsTo = landing;
		this.falling = FALL;
		this.setNoGravity(true);
	}

	/** Stays stunned until someone hits him. */
	void stayDown() {
		this.stunned = Integer.MAX_VALUE;
	}

	private void stance(Stance stance) {
		this.entityData.set(STANCE, stance.ordinal());
		this.noPhysics = stance.flies();
		this.setNoGravity(stance.flies());
		this.setDeltaMovement(Vec3.ZERO);
		this.getNavigation().stop();
		this.stopCasting(40);
		this.outOfReach = 0;
	}

	// ---- What he does

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (this.fight == null) {
			return;
		}
		Stance stance = this.stance();
		if (this.prey == null || !this.fight.isIn(this.prey) || this.cast() == Cast.NONE && this.tickCount % 60 == 0) {
			this.prey = this.pickPrey();
			this.preyMoves = Vec3.ZERO;
			this.preyAt = this.prey == null ? Vec3.ZERO : this.prey.position();
		}
		if (this.prey != null) {
			Vec3 moved = this.prey.position().subtract(this.preyAt).multiply(1, 0, 1);
			this.preyAt = this.prey.position();
			// Nobody runs that fast, so it was a teleport.
			this.preyMoves = moved.length() > 1.5 ? Vec3.ZERO : this.preyMoves.lerp(moved, 0.3);
		}
		boolean beams = this.cast() == Cast.BEAM;
		if (beams) {
			Vec3 at = this.beamEnd();
			this.getLookControl().setLookAt(at.x, at.y, at.z, 30, 60);
			this.face(at);
		} else if (this.prey != null) {
			this.getLookControl().setLookAt(this.prey, 30, 30);
		}
		if (stance.flies() && beams) {
			this.setDeltaMovement(Vec3.ZERO);
		} else if (stance.flies()) {
			if (this.prey != null && this.tickCount % 10 == 0) {
				this.lean = lean(level, this.perch, this.prey);
			}
			Vec3 way = this.lean.add(0, Math.sin(this.tickCount * 0.08) * 0.35, 0).subtract(this.position());
			this.setPos(this.position().add(way.scale(Math.min(1, 0.15 / Math.max(0.01, way.length())))));
			this.setDeltaMovement(Vec3.ZERO);
			this.resetFallDistance();
			if (this.prey != null) {
				this.face(this.prey.position());
			}
		}
		switch (stance) {
			case STUNNED -> {
				if (this.falling > 0) {
					this.comeDown(level);
					return;
				}
				level.sendParticles(ParticleTypes.SOUL, this.getX(), this.getEyeY() + 0.5, this.getZ(), 1, 0.4, 0.1, 0.4, 0.02);
				if (--this.stunned <= 0) {
					this.entityData.set(STANCE, Stance.FIGHTING.ordinal());
				}
			}
			case FIGHTING -> {
				this.walk();
				this.attack(level);
			}
			case SHIELDED -> this.attack(level);
			case WITHDRAWN, DYING -> {
			}
		}
	}

	/** The spot nearest to his seat from which he can see them, or just towards them if there's none. */
	public static Vec3 lean(Level level, Vec3 seat, LivingEntity at) {
		Vec3 way = at.position().subtract(seat).multiply(1, 0, 1), towards = way.scale(LEAN / Math.max(LEAN, way.length()));
		for (int turn : new int[] {0, 45, -45, 90, -90}) {
			Vec3 spot = seat.add(towards.yRot(turn * Mth.DEG_TO_RAD));
			if (level.clip(new ClipContext(spot.add(0, 2, 0), at.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, at)).getType() == HitResult.Type.MISS) {
				return spot;
			}
		}
		return seat.add(towards);
	}

	/** Thrown out from his seat into the yard. */
	private void comeDown(ServerLevel level) {
		float t = 1 - (float) --this.falling / FALL;
		this.setPos(new Vec3(Mth.lerp(t, this.fallsFrom.x, this.fallsTo.x), Mth.lerp(t * t, this.fallsFrom.y, this.fallsTo.y), Mth.lerp(t, this.fallsFrom.z, this.fallsTo.z)));
		this.setDeltaMovement(Vec3.ZERO);
		particles(level, ParticleTypes.SOUL_FIRE_FLAME, this.position().add(0, 1, 0), 4, 0.3, 0.02);
		if (this.falling == 0) {
			this.setNoGravity(false);
			HordeSounds.LAND.play(level, this.position());
			particles(level, ParticleTypes.LARGE_SMOKE, this.position(), 30, 0.9, 0.05);
		}
	}

	private void face(Vec3 at) {
		this.setYRot((float) (Mth.atan2(at.z - this.getZ(), at.x - this.getX()) * Mth.RAD_TO_DEG) - 90);
		this.yBodyRot = this.getYRot();
	}

	private @Nullable LivingEntity pickPrey() {
		List<? extends LivingEntity> players = this.fight.players().stream().filter(p -> p.distanceTo(this) < 48).toList();
		List<? extends LivingEntity> seen = players.stream().filter(this::hasLineOfSight).toList();
		List<? extends LivingEntity> from = seen.isEmpty() ? players : seen;
		return from.isEmpty() ? null : from.get(this.random.nextInt(from.size()));
	}

	/** Closes in, but keeps enough room to cast. Whoever hurts him from where he can't get to makes him step away. */
	private void walk() {
		if (this.isInLava() || !this.fight.contains(this.position())) {
			this.blink(this.fight.landing());
			this.stopCasting(20);
			return;
		}
		if (this.prey == null || this.cast() != Cast.NONE) {
			this.getNavigation().stop();
			return;
		}
		if (this.tickCount % 10 == 0) {
			if (this.distanceTo(this.prey) > 6) {
				this.getNavigation().moveTo(this.prey, 1);
			} else {
				this.getNavigation().stop();
			}
			LivingEntity by = this.getLastHurtByMob();
			boolean hurt = by != null && this.fight.isIn(by) && this.tickCount - this.getLastHurtByMobTimestamp() < 60;
			if (hurt && this.distanceTo(by) > 3) {
				Path path = this.getNavigation().createPath(by, 2);
				this.outOfReach = path == null || !path.canReach() ? this.outOfReach + 10 : 0;
			} else if (!hurt) {
				this.outOfReach = 0;
			}
			if (this.outOfReach >= 60) {
				this.outOfReach = 0;
				this.blink(this.fight.awayFrom(by.position()));
				this.prey = by;
				this.begin(Cast.BEAM);
			}
		}
	}

	private void blink(Vec3 to) {
		ServerLevel level = (ServerLevel) this.level();
		for (Vec3 at : List.of(this.position(), to)) {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1.2, at.z, 40, 0.4, 0.9, 0.4, 0.02);
			HordeSounds.BLINK.play(level, at);
		}
		this.teleportTo(to.x, to.y, to.z);
		this.getNavigation().stop();
	}

	// ---- Attacks

	private void attack(ServerLevel level) {
		Cast cast = this.cast();
		if (cast == Cast.NONE) {
			if (--this.rest <= 0 && this.prey != null) {
				this.begin(this.choose());
			}
			return;
		}
		int landed = this.casting++ - this.windUp(cast);
		if (landed < 0) {
			this.show(level, cast);
		} else {
			this.land(level, cast, landed);
		}
		if (landed >= cast.lasts && cast == Cast.BEAM && this.shot() + 1 < this.fight.wave() && this.prey != null) {
			this.entityData.set(SHOT, this.shot() + 1);
			this.casting = 0;
			this.aim(this.prey.getBoundingBox().getCenter().add(this.preyMoves.scale(LEAD)));
			HordeSounds.BEAM_AGAIN.play(level, this.position());
		} else if (landed >= cast.lasts) {
			this.stopCasting(this.stance() == Stance.SHIELDED ? 70 - this.fight.wave() * 10 : 40 - this.fight.wave() * 5);
		}
	}

	private Cast choose() {
		List<Cast> from = new ArrayList<>(List.of(Cast.HEX, Cast.HEX));
		if (this.fight.canRaise() && this.last != Cast.RAISE) {
			from.add(Cast.RAISE);
		}
		if (this.sinceBeam >= (this.stance() == Stance.SHIELDED ? 1 : BETWEEN_BEAMS) && this.distanceTo(this.prey) > 6 && this.hasLineOfSight(this.prey)) {
			from.add(Cast.BEAM);
			from.add(Cast.BEAM);
		}
		return from.get(this.random.nextInt(from.size()));
	}

	/** For tests: this attack, now, at them. */
	public void test(Cast cast, LivingEntity at) {
		this.prey = at;
		this.begin(cast);
	}

	/** For tests: only the pose. */
	public void show(Act act) {
		this.entityData.set(STANCE, act.stance().ordinal());
		this.entityData.set(CAST, act.cast().ordinal());
	}

	/** Starts winding up. */
	private void begin(Cast cast) {
		this.last = cast;
		this.casting = 0;
		this.sinceBeam = cast == Cast.BEAM ? 0 : this.sinceBeam + 1;
		if (cast == Cast.BEAM) {
			this.entityData.set(SHOT, 0);
			this.aim(this.prey.getBoundingBox().getCenter());
			this.getNavigation().stop();
		} else if (cast == Cast.RAISE) {
			this.graves = this.fight.graves();
		}
		this.entityData.set(CAST, cast.ordinal());
		this.windUpSound(cast).play((ServerLevel) this.level(), this.position());
	}

	private int windUp(Cast cast) {
		return cast == Cast.BEAM ? this.beamWindUp() : cast.windUp;
	}

	/** Points the beam through there, up to whatever is in its way. */
	private void aim(Vec3 at) {
		Vec3 from = this.crook(), way = at.subtract(from).normalize();
		Vec3 end = this.level().clip(new ClipContext(from, from.add(way.scale(BEAM_REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
		this.entityData.set(BEAM_END, end.toVector3f());
		this.face(end);
	}

	/** Drags the burning beam a little towards whoever is nearest to it. */
	private void drag() {
		Vec3 from = this.crook(), way = this.beamEnd().subtract(from).normalize();
		Vec3 nearest = null, on = null;
		for (Player player : this.fight.players()) {
			Vec3 at = player.getBoundingBox().getCenter(), level = from.add(way.scale(Math.max(2, at.distanceTo(from))));
			if (at.closerThan(from, BEAM_REACH) && (nearest == null || at.distanceToSqr(level) < nearest.distanceToSqr(on))) {
				nearest = at;
				on = level;
			}
		}
		if (nearest != null) {
			Vec3 off = nearest.subtract(on);
			this.aim(on.add(off.scale(Math.min(1, DRAG / Math.max(0.01, off.length())))));
		}
	}

	private HordeSounds windUpSound(Cast cast) {
		return switch (cast) {
			case RAISE -> HordeSounds.RAISE;
			case BEAM -> this.shot() > 0 ? HordeSounds.BEAM_AGAIN : HordeSounds.BEAM_CHARGE;
			case HEX, NONE -> HordeSounds.HEX_CAST;
		};
	}

	private void show(ServerLevel level, Cast cast) {
		if (this.casting % 2 == 0) {
			switch (cast) {
				case RAISE -> this.graves.forEach(at -> {
					particles(level, ParticleTypes.SOUL, at.add(0, 0.2, 0), 2, 0.3, 0.03);
					HordeFight.trail(level, this.getEyePosition(), at, 14);
				});
				case BEAM -> particles(level, RED, this.beamStart(this.beamEnd()), 3, 0.4, 0);
				default -> {
				}
			}
		}
	}

	/** @param ticks since it landed */
	private void land(ServerLevel level, Cast cast, int ticks) {
		switch (cast) {
			case HEX -> {
				if (ticks == 0 && this.prey != null) {
					this.fight.targets(this.prey).forEach(player -> this.hex(player.position()));
					this.fight.defence(this.prey.position()).ifPresent(this::hex);
				}
			}
			case BEAM -> {
				if (ticks == 0) {
					HordeSounds.BEAM_FIRE.play(level, this.position());
					HordeSounds.BEAM_HIT.play(level, this.beamEnd());
					particles(level, ParticleTypes.EXPLOSION, this.beamStart(this.beamEnd()), 2, 0.3, 0);
					particles(level, ParticleTypes.EXPLOSION, this.beamEnd(), 6, 1.2, 0);
				} else {
					this.drag();
				}
				this.burn(level, ticks);
			}
			case RAISE -> this.graves.forEach(this.fight::raise);
			case NONE -> {
			}
		}
	}

	private void hex(Vec3 at) {
		Vec3 floor = HordeFight.floor(this.level(), at, 3, 6);
		HexCircle.place(this, this.fight, floor == null ? at : floor);
	}

	private void burn(ServerLevel level, int ticks) {
		Vec3 to = this.beamEnd(), from = this.beamStart(to), way = to.subtract(from).normalize();
		this.scorch(level, from, to);
		particles(level, RED, to, 10, 1, 0);
		particles(level, ParticleTypes.LAVA, to, 3, 0.8, 0);
		if (ticks % 4 == 0) {
			particles(level, ParticleTypes.EXPLOSION, to, 1, 0.8, 0);
			particles(level, ParticleTypes.LARGE_SMOKE, to, 6, 0.9, 0.04);
		}
		BlockState hit = level.getBlockState(BlockPos.containing(to.add(way.scale(0.1))));
		if (!hit.isAir()) {
			particles(level, new BlockParticleOption(ParticleTypes.BLOCK, hit), to, 10, 1, 0.1);
		}
	}

	/** Hurts whoever is in a beam, and shoves them along it. */
	private void scorch(ServerLevel level, Vec3 from, Vec3 to) {
		Vec3 way = to.subtract(from).normalize();
		for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(BEAM_RADIUS), mob -> !HordeMobs.isHorde(mob))) {
			AABB near = mob.getBoundingBox().inflate(BEAM_RADIUS - 0.15);
			boolean inside = near.contains(from) || near.contains(to) || near.clip(from, to).isPresent();
			if (inside && mob.hurtServer(level, this.damageSources().indirectMagic(this, this), BEAM_DAMAGE)) {
				mob.push(way.x * 0.45, 0.12, way.z * 0.45);
				mob.syncVelocity = true;
			}
		}
	}

	private void stopCasting(int rest) {
		Cast cast = this.cast();
		if (cast != Cast.NONE && this.casting < this.windUp(cast) + cast.lasts && this.level() instanceof ServerLevel level) {
			(this.casting <= this.windUp(cast) ? this.windUpSound(cast) : HordeSounds.BEAM_FIRE).stop(level);
		}
		this.entityData.set(CAST, 0);
		this.casting = 0;
		this.rest = rest;
	}

	private static void particles(ServerLevel level, ParticleOptions what, Vec3 at, int count, double spread, double speed) {
		level.sendParticles(what, true, false, at.x, at.y, at.z, count, spread, 0.05, spread, speed);
	}

	// ---- Getting hurt

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			this.leastHealth = 0;
			return super.hurtServer(level, source, damage);
		}
		if (this.stance().flies()) {
			if (source.getEntity() instanceof Player player && this.fight != null) {
				this.fight.shieldHit(player);
			}
			return false;
		}
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && source.getEntity() instanceof ServerPlayer player && this.fight != null) {
			this.fight.hurtBy(player);
		}
		return hurt;
	}

	/** As with the Dragon and the Wither, no boat holds him and no portal takes him away. */
	@Override
	protected boolean canRide(Entity vehicle) {
		return false;
	}

	@Override
	public boolean canUsePortal(boolean ignorePassenger) {
		return false;
	}

	/** One big hit can't skip a wave. */
	@Override
	public void setHealth(float health) {
		super.setHealth(Math.max(health, this.leastHealth));
	}

	@Override
	public void die(DamageSource source) {
		this.stopCasting(0);
		if (this.fight != null && this.level() instanceof ServerLevel level && this.stance() != Stance.DYING) {
			this.stance(Stance.DYING);
			this.setNoGravity(true);
			HordeSounds.DYING.play(level, this.position());
		}
		super.die(source);
	}

	/**
	 * Like the Dragon, he comes apart in the air, bit by bit. Then he casts one last hex on the floor under him, and beams burst out of
	 * him into the sky until it goes off and takes him with it.
	 */
	@Override
	protected void tickDeath() {
		if (this.stance() != Stance.DYING) {
			super.tickDeath();
			return;
		}
		int ticks = ++this.deathTime;
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		this.setDeltaMovement(Vec3.ZERO);
		if (ticks <= LAST_HEX) {
			this.move(MoverType.SELF, new Vec3(0, RISES / LAST_HEX, 0));
		}
		Vec3 middle = this.getBoundingBox().getCenter();
		particles(level, ParticleTypes.SOUL, middle, 1 + ticks / 40, 0.5, 0.06);
		// Few enough that you can still see him.
		if (ticks % 9 == 1) {
			particles(level, ParticleTypes.EXPLOSION, middle.add(0, this.random.nextDouble() * 2 - 1, 0), 1, 1, 0);
		}
		if (ticks < LAST_HEX && ticks % 9 == 1) {
			HordeSounds.BURST.play(level, middle);
		} else if (ticks == LAST_HEX) {
			Vec3 floor = HordeFight.floor(level, this.position(), 1, 30);
			HordeSounds.HEX_CAST.play(level, this.position());
			HexCircle.placeLast(this, this.fight, floor == null ? this.position() : floor);
		} else if (ticks >= DEATH) {
			particles(level, ParticleTypes.EXPLOSION_EMITTER, middle, 3, 1, 0);
			particles(level, ParticleTypes.SOUL, middle, 150, 1.2, 0.25);
			particles(level, ParticleTypes.SOUL_FIRE_FLAME, middle, 80, 0.8, 0.3);
			HordeSounds.FREED.play(level, middle);
			this.remove(RemovalReason.KILLED);
			return;
		}
		for (SkyBeam beam : this.skyBeams(0)) {
			int fired = (int) beam.ticks - SkyBeam.WIND_UP;
			if (fired == 0) {
				HordeSounds.SKY_BEAM.play(level, middle);
				particles(level, ParticleTypes.EXPLOSION, beam.to, 4, 1.2, 0);
			}
			if (fired >= 0) {
				this.scorch(level, beam.from, beam.to);
				particles(level, ParticleTypes.LAVA, beam.to, 2, 0.8, 0);
			}
		}
	}

	/**
	 * The beams that burst out of him now, as he dies. Each sweeps across a part of the sky. The client works out the same ones from
	 * his id and how long he has been dying, so nothing has to be sent.
	 */
	public List<SkyBeam> skyBeams(float partialTicks) {
		if (this.stance() != Stance.DYING) {
			return List.of();
		}
		List<SkyBeam> beams = new ArrayList<>();
		float now = this.deathTime + partialTicks - LAST_HEX;
		int each = SkyBeam.WIND_UP + SkyBeam.LASTS;
		Vec3 from = this.getPosition(partialTicks).add(0, this.getBbHeight() * 0.6, 0);
		for (int i = Math.max(0, Mth.ceil((now - each) / SkyBeam.EVERY)); i * SkyBeam.EVERY <= now && i * SkyBeam.EVERY < HexCircle.LAST_FUSE - SkyBeam.WIND_UP; i++) {
			float ticks = now - i * SkyBeam.EVERY, t = ticks / each;
			RandomSource random = RandomSource.create(this.getId() * 7919L + i * 104729L);
			random.nextFloat();
			// Each goes off about two fifths of a turn on from the last, so that they never bunch up.
			float turn = this.getId() + i * 2.4F + random.nextFloat() * 0.8F + (random.nextFloat() * 2 - 1) * t;
			float up = Mth.lerp(t, 35 + random.nextFloat() * 35, 35 + random.nextFloat() * 35) * Mth.DEG_TO_RAD;
			Vec3 way = new Vec3(Math.cos(turn) * Math.cos(up), Math.sin(up), Math.sin(turn) * Math.cos(up));
			Vec3 to = this.level().clip(new ClipContext(from, from.add(way.scale(BEAM_REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
			beams.add(new SkyBeam(from.add(way.scale(0.8)), to, ticks));
		}
		return beams;
	}

	void leastHealth(float health) {
		this.leastHealth = health;
	}

	@Override
	public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
		return false;
	}

	@Override
	protected boolean considersEntityAsAlly(Entity other) {
		return HordeMobs.isHorde(other) || super.considersEntityAsAlly(other);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return HordeSounds.AMBIENT.main();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HordeSounds.HURT.main();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return HordeSounds.DEATH.main();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		super.playStepSound(pos, state);
		this.playSound(HordeSounds.STEP.main(), 1, 1);
	}

	/** {@code sounds.json} already makes his voice deep. */
	@Override
	public float getVoicePitch() {
		return 0.95F + this.random.nextFloat() * 0.1F;
	}
}
