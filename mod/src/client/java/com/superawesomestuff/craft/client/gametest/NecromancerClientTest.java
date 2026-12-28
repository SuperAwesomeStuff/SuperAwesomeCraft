package com.superawesomestuff.craft.client.gametest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.superawesomestuff.craft.stronghold.HordeMobs;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.Act;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.Cast;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.Stance;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The piglin necromancer on his own, in front of blackstone: every pose from the front and from the side, with his head inside his hitbox. */
public class NecromancerClientTest implements FabricClientGameTest {
	/** His eye, the lantern and the shield. */
	private static final Pixels.Colour SOUL = (r, g, b) -> g > 110 && b > 110 && r < g * 0.75;
	/** The robe where light falls on it. Blackstone is darker, and the sky has more green than red. */
	private static final Pixels.Colour ROBE = (r, g, b) -> b > 60 && b > g * 1.3 && r > g * 1.1;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(720, 720);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			for (String command : List.of("gamemode spectator @a", "gamerule spawn_monsters false", "time set noon",
				"fill -8 99 -8 8 99 8 minecraft:polished_blackstone_bricks", "fill -8 100 -8 8 108 -8 minecraft:blackstone", "fill 8 100 -8 8 108 8 minecraft:blackstone")) {
				game.getServer().runCommand(command);
			}
			context.runOnClient(client -> {
				if (!client.gui.hud.isHidden()) {
					client.gui.hud.toggle();
				}
			});
			for (Act act : List.of(new Act(Stance.FIGHTING, Cast.NONE), new Act(Stance.FIGHTING, Cast.HEX),
				new Act(Stance.FIGHTING, Cast.BEAM), new Act(Stance.FIGHTING, Cast.RAISE), new Act(Stance.STUNNED, Cast.NONE),
				new Act(Stance.WITHDRAWN, Cast.NONE), new Act(Stance.SHIELDED, Cast.NONE))) {
				String name = "necromancer-" + (act.cast() == Cast.NONE ? act.stance().name() : act.cast().name()).toLowerCase(Locale.ROOT);
				boolean shielded = act.stance().flies();
				game.getServer().computeOnServer(server -> {
					ServerLevel level = server.overworld();
					level.getEntitiesOfClass(PiglinNecromancer.class, new AABB(-9, 90, -9, 9, 120, 9)).forEach(PiglinNecromancer::discard);
					PiglinNecromancer boss = new PiglinNecromancer(HordeMobs.NECROMANCER, level);
					boss.setNoAi(true);
					boss.setNoGravity(true);
					boss.snapTo(0.5, 100, 0.5, 0, 0);
					boss.yHeadRot = boss.yBodyRot = 0;
					level.addFreshEntity(boss);
					boss.show(act);
					return true;
				});
				game.getServer().runCommand("tp @a 2 100.6 6.1 facing 0.4 101.6 0.5");
				context.waitTicks(20);
				context.runOnClient(client -> headIsInHitbox(client, name));
				Pixels.shoot(context, name).shows("his eye or the lantern", 60, SOUL).shows("his robe", 4000, ROBE)
					.shows("the shield", shielded ? 1500 : 0, SOUL);
				game.getServer().runCommand("tp @a -5.6 100.6 0.9 facing 0.5 101.6 0.7");
				context.waitTicks(5);
				context.takeScreenshot(name + "-side");
			}
		}
	}

	/** Whoever aims at the middle of his head hits him, from any side. */
	@SuppressWarnings("unchecked")
	private static void headIsInHitbox(Minecraft client, String name) {
		PiglinNecromancer boss = client.level.getEntitiesOfClass(PiglinNecromancer.class, new AABB(-9, 90, -9, 9, 120, 9)).getFirst();
		var renderer = (LivingEntityRenderer<PiglinNecromancer, LivingEntityRenderState, EntityModel<LivingEntityRenderState>>) (Object) client.getEntityRenderDispatcher().getRenderer(boss);
		LivingEntityRenderState state = renderer.createRenderState(boss, 1);
		EntityModel<LivingEntityRenderState> model = renderer.getModel();
		model.setupAnim(state);
		// As LivingEntityRenderer places it.
		PoseStack pose = new PoseStack();
		pose.scale(state.scale, state.scale, state.scale);
		pose.rotateDegrees(Axis.YP, 180 - state.bodyRot);
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501F, 0);
		List<Vec3> corners = new ArrayList<>();
		model.root().visit(pose, (at, path, index, cube) -> {
			if (path.endsWith("/head")) {
				for (ModelPart.Polygon polygon : cube.polygons) {
					for (ModelPart.Vertex corner : polygon.vertices()) {
						corners.add(new Vec3(at.pose().transformPosition(corner.worldX(), corner.worldY(), corner.worldZ(), new Vector3f())));
					}
				}
			}
		});
		Vec3 middle = corners.stream().map(corner -> new AABB(corner, corner)).reduce(AABB::minmax).orElseThrow().getCenter();
		AABB hitbox = boss.getBoundingBox().move(boss.position().scale(-1));
		if (!hitbox.contains(middle)) {
			throw new AssertionError(name + ": the middle of his head, " + middle + ", should be in his hitbox, " + hitbox);
		}
	}
}
