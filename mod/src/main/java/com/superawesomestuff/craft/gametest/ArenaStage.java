package com.superawesomestuff.craft.gametest;

import com.superawesomestuff.craft.stronghold.Ground;
import com.superawesomestuff.craft.stronghold.Ground.Circle;
import com.superawesomestuff.craft.stronghold.HordeFight;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.Cast;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** A fight on a floor of glass where only he fights, and does nothing by himself unless told to. */
abstract class ArenaStage {
	static final Ground GROUND = new Ground(List.of(circle(14, 0), circle(-14, 0), circle(0, 14), circle(0, -14)), new BlockPos(0, 8, 0), new BlockPos(0, 8, 0),
		List.of(new BlockPos(0, 0, 20)), List.of(), at -> true);

	final GameTestHelper helper;
	final ServerLevel level;
	final BlockPos middle;
	final List<ServerPlayer> players = new ArrayList<>();
	/** He does nothing by himself while this is on. */
	boolean idle = true;

	ArenaStage(GameTestHelper helper, int place) {
		this.helper = helper;
		this.level = helper.getLevel();
		this.middle = ArenaFightTests.floor(this.level, place);
	}

	private static Circle circle(int x, int z) {
		return new Circle(new BlockPos(x, 0, z), 3, new BlockPos(x, 0, z));
	}

	abstract HordeFight fight();

	PiglinNecromancer boss() {
		return this.fight().boss();
	}

	/** Every tick. */
	void calm() {
		this.fight().horde().forEach(Entity::discard);
		if (this.idle && this.boss() != null && !this.boss().isDeadOrDying() && !this.players.isEmpty()) {
			this.boss().test(Cast.NONE, this.players.getFirst());
		}
	}

	Vec3 at(double x, double y, double z) {
		return Vec3.atBottomCenterOf(this.middle).add(x, y, z);
	}

	void done() {
		this.players.stream().filter(player -> !player.hasDisconnected()).forEach(ArenaFightTests::leave);
		this.fight().reset(1);
		this.helper.succeed();
	}
}
