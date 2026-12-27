package com.superawesomestuff.craft.stronghold;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Someone the necromancer attacks, and how they move. It can also be a bare spot, for a player that {@code /arena players} makes up. */
final class Quarry {
	private final @Nullable LivingEntity who;
	/** Where they were a tick ago, and how they have been moving. */
	private Vec3 at, moves = Vec3.ZERO;

	private Quarry(@Nullable LivingEntity who, Vec3 at) {
		this.who = who;
		this.at = at;
	}

	static Quarry of(LivingEntity who) {
		return new Quarry(who, who.position());
	}

	static Quarry madeUp(Vec3 spot) {
		return new Quarry(null, spot);
	}

	/** Null for one that's made up. */
	@Nullable LivingEntity who() {
		return this.who;
	}

	Vec3 feet() {
		return this.who == null ? this.at : this.who.position();
	}

	Vec3 middle() {
		return this.who == null ? this.at.add(0, 0.9, 0) : this.who.getBoundingBox().getCenter();
	}

	/** Where they'll be in this many ticks if they keep going. */
	Vec3 ahead(int ticks) {
		return this.middle().add(this.moves.scale(ticks));
	}

	/** Call it once a tick. */
	void follow() {
		Vec3 now = this.feet(), moved = now.subtract(this.at).multiply(1, 0, 1);
		this.at = now;
		// Nobody runs that fast, so it was a teleport.
		this.moves = moved.length() > 1.5 ? Vec3.ZERO : this.moves.lerp(moved, 0.3);
	}
}
