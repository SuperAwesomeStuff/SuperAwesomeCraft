package com.superawesomestuff.craft.client.stronghold;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.stronghold.HexCircle;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** What the necromancer hurts people with. {@code tools/necromancer/magic.py} draws the textures. */
final class NecromancerMagic {
	private static final int WHITE = 0xFFFFFFFF, FULL_BRIGHT = 15728880;

	private NecromancerMagic() {
	}

	/** In the order they're drawn, each over those before it. Without one, the game goes by hash codes, which differ between launches. */
	private enum Layer {
		FILL("hex_fill"), RETURN_FILL("return_fill"), HEX("hex"), LAST_HEX("last_hex"), RETURN_HEX("return"), LIGHT("hex_light"), RETURN_LIGHT("return_light"),
		SIGIL("sigil"), BEAM("beam"), CORE("beam_core"), RAYS(RenderTypes.dragonRays());

		private final RenderType type;

		Layer(String texture) {
			this(RenderTypes.entityTranslucentEmissive(SuperAwesomeCraft.id("textures/entity/necromancer_magic/" + texture + ".png")));
		}

		Layer(RenderType type) {
			this.type = type;
		}

		private void submit(PoseStack poseStack, SubmitNodeCollector collector, SubmitNodeCollector.CustomGeometryRenderer geometry) {
			collector.order(this.ordinal()).submitCustomGeometry(poseStack, this.type, geometry);
		}
	}

	// ---- The hex

	static final class CircleState extends EntityRenderState {
		private float ticks, radius, height, fuse, blast;
		private HexCircle.Kind kind;
	}

	/** Two circles that turn against each other, a disc that fills them up, and a low wall of light, so that it shows on steps too. */
	static final class CircleRenderer extends EntityRenderer<HexCircle, CircleState> {
		CircleRenderer(EntityRendererProvider.Context context) {
			super(context);
		}

		@Override
		public CircleState createRenderState() {
			return new CircleState();
		}

		@Override
		public void extractRenderState(HexCircle hex, CircleState state, float partialTicks) {
			super.extractRenderState(hex, state, partialTicks);
			state.ticks = hex.tickCount + partialTicks;
			state.radius = hex.size(partialTicks);
			state.height = hex.height(partialTicks);
			state.blast = hex.blast();
			state.fuse = hex.fuse();
			state.kind = hex.kind();
		}

		@Override
		protected AABB getBoundingBoxForCulling(HexCircle hex, float partialTicks) {
			float r = hex.size(partialTicks) * 1.3F;
			return super.getBoundingBoxForCulling(hex, partialTicks).inflate(r, hex.kind() == HexCircle.Kind.ORDINARY ? 7 : 32, r);
		}

		@Override
		public void submit(CircleState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
			super.submit(state, poseStack, collector, camera);
			float full = state.ticks / state.fuse, r = state.radius;
			boolean last = state.kind == HexCircle.Kind.LAST, returning = state.kind == HexCircle.Kind.RETURNING;
			// The big ones are seen from much further away.
			float high = last || returning ? 4 : 1, up = last || returning ? 2 : 1;
			Layer circle = returning ? Layer.RETURN_HEX : last ? Layer.LAST_HEX : Layer.HEX;
			Layer filled = returning ? Layer.RETURN_FILL : Layer.FILL, light = returning ? Layer.RETURN_LIGHT : Layer.LIGHT;
			poseStack.pushPose();
			poseStack.translate(0, state.height, 0);
			// The returning one has no blast. It's gone once it has closed.
			if (full >= 1 && !returning) {
				// The blast: a wall of light that shoots up and fades.
				float t = Math.clamp((state.ticks - state.fuse) / state.blast, 0, 1);
				disc(poseStack, collector, circle, r * (1 + t * 0.3F), 0.08F * up, 0, fade(1 - t));
				wall(poseStack, collector, light, r * (1 - t * 0.2F), (1 + t * 5) * high, fade((1 - t) * 0.9F));
				wall(poseStack, collector, light, r * 0.5F, (1 + t * 7) * high, fade((1 - t) * 0.9F));
				if (last) {
					// A pillar where he was, and a ring that races out from it.
					float out = 1 - (1 - t) * (1 - t);
					disc(poseStack, collector, Layer.FILL, r * 1.2F, 0.05F * up, 0, fade(1 - t));
					wall(poseStack, collector, light, r * out * 1.3F, 5 * (1 - t), fade(1 - t));
					wall(poseStack, collector, light, 3.5F * (1 - t), 30, fade((1 - t) * 0.9F));
					wall(poseStack, collector, light, 2 * (1 - t), 30, fade(1 - t));
				}
			} else {
				float opens = Math.min(1, state.ticks / 4), blink = full > 0.75F && (int) state.ticks / 2 % 2 == 0 ? 1 : 0.8F;
				float turn = state.ticks * (returning ? -1 : last ? 1 : 2.5F);
				// The fill shrinks as the returning circle does.
				disc(poseStack, collector, filled, r * (returning ? 1 - full : full), 0.04F * up, 0, WHITE);
				disc(poseStack, collector, circle, r * opens, 0.07F * up, turn, fade(blink));
				disc(poseStack, collector, circle, r * opens * 0.55F, 0.1F * up, turn * -2, fade(blink * 0.7F));
				wall(poseStack, collector, light, r * opens, (0.35F + full * 0.6F) * high, fade(0.5F + full * 0.4F));
			}
			poseStack.popPose();
		}
	}

	private static int fade(float alpha) {
		return ARGB.color(Math.round(Math.clamp(alpha, 0, 1) * 255), 255, 255, 255);
	}

	private static void disc(PoseStack poseStack, SubmitNodeCollector collector, Layer layer, float r, float up, float turn, int colour) {
		poseStack.pushPose();
		poseStack.rotateDegrees(Axis.YP, turn);
		layer.submit(poseStack, collector, (pose, buffer) -> {
			vertex(buffer, pose, -r, up, -r, colour, 0, 0);
			vertex(buffer, pose, -r, up, r, colour, 0, 1);
			vertex(buffer, pose, r, up, r, colour, 1, 1);
			vertex(buffer, pose, r, up, -r, colour, 1, 0);
		});
		poseStack.popPose();
	}

	/** Round the edge, fading out towards the top. */
	private static void wall(PoseStack poseStack, SubmitNodeCollector collector, Layer light, float r, float high, int colour) {
		int sides = Math.max(24, (int) (r * 4)), top = ARGB.color(0, colour);
		light.submit(poseStack, collector, (pose, buffer) -> {
			for (int i = 0; i < sides; i++) {
				float a = i * Mth.TWO_PI / sides, b = (i + 1) * Mth.TWO_PI / sides;
				float ax = Mth.cos(a) * r, az = Mth.sin(a) * r, bx = Mth.cos(b) * r, bz = Mth.sin(b) * r;
				vertex(buffer, pose, ax, 0, az, colour, 0, 0.5F);
				vertex(buffer, pose, bx, 0, bz, colour, 1, 0.5F);
				vertex(buffer, pose, bx, high, bz, top, 1, 0);
				vertex(buffer, pose, ax, high, az, top, 0, 0);
			}
		});
	}

	// ---- The beam

	/**
	 * @param from,to counted from where he stands
	 * @param windUp how many of its ticks it shows before it fires
	 * @param lasts  how many it burns for after that
	 * @param aimed  whether he casts it, with a sigil in front of him. The ones that burst out of him as he dies have none
	 */
	record Beam(Vec3 from, Vec3 to, float ticks, float windUp, float lasts, boolean aimed) {
	}

	/**
	 * A thin line while he aims, with a sigil growing at both ends. Then a hot core inside three layers of red glow, with lightning
	 * crawling round it.
	 */
	static void beam(PoseStack poseStack, SubmitNodeCollector collector, Beam beam) {
		Vec3 way = beam.to.subtract(beam.from);
		float length = (float) way.length(), ticks = beam.ticks, windUp = beam.windUp, fires = ticks - windUp;
		poseStack.pushPose();
		poseStack.translate(beam.from.x, beam.from.y, beam.from.z);
		// From here on, up is along the beam.
		poseStack.rotateDegrees(Axis.YP, 90 - (float) Math.toDegrees(Math.atan2(way.z, way.x)));
		poseStack.rotateDegrees(Axis.XP, (float) Math.toDegrees(Math.acos(way.y / length)));
		float r = PiglinNecromancer.BEAM_RADIUS;
		if (fires < 0) {
			float ready = ticks / windUp;
			boolean last = fires > -8 && (int) ticks % 2 == 0;
			tube(poseStack, collector, Layer.BEAM, 4, 0.03F + ready * 0.05F + (last ? 0.05F : 0), length, ticks * -0.02F, fade(0.45F + ready * 0.5F));
			if (beam.aimed) {
				disc(poseStack, collector, Layer.SIGIL, r * 1.3F * ready, 0, ticks * (4 + ready * 10), WHITE);
			}
			disc(poseStack, collector, Layer.SIGIL, r * 1.3F * ready, length - 0.1F, ticks * -4, fade(0.4F + ready * 0.6F));
		} else {
			float left = beam.lasts - fires, kick = (float) Math.exp(-fires * 0.45F);
			// It bursts out half as wide again, settles, and thins out at the end. On a slow server it burns on past that, back at its usual width.
			float wide = Math.min(1, Math.min((fires + 0.6F) / 1.2F, Math.abs(left) / 4)) * (1 + kick * 0.5F);
			float pulse = wide * (1 + Mth.sin(ticks * 1.7F) * 0.05F);
			tube(poseStack, collector, Layer.CORE, 8, r * 0.28F * pulse, length, ticks * -0.09F, WHITE);
			tube(poseStack, collector, Layer.BEAM, 8, r * 0.45F * pulse, length, ticks * -0.07F, fade(0.4F));
			tube(poseStack, collector, Layer.BEAM, 10, r * 0.7F * pulse, length, ticks * -0.05F, fade(0.3F));
			tube(poseStack, collector, Layer.BEAM, 12, r * pulse, length, ticks * -0.04F, fade(0.22F));
			lightning(poseStack, collector, length, r * pulse, (int) ticks / 2);
			// Shock waves that run down it as it fires.
			for (int i = 0; i < 4; i++) {
				float at = (fires - i * 1.5F) * 6;
				if (at > (beam.aimed ? 0 : 8) && at < length) {
					disc(poseStack, collector, Layer.SIGIL, r * (1.6F + at * 0.04F), at, ticks * 10, fade(1 - at / 60));
				}
			}
			if (beam.aimed) {
				disc(poseStack, collector, Layer.SIGIL, r * 1.9F * wide, 0, ticks * 14, WHITE);
			}
			disc(poseStack, collector, Layer.SIGIL, r * 2.2F * wide, length - 0.15F, ticks * -10, WHITE);
		}
		poseStack.popPose();
	}

	/** Jagged bolts that wind round the beam, new ones for every {@code seed}. */
	private static void lightning(PoseStack poseStack, SubmitNodeCollector collector, float length, float r, int seed) {
		RandomSource random = RandomSource.create(seed * 7919L);
		float thick = 0.04F;
		Layer.BEAM.submit(poseStack, collector, (pose, buffer) -> {
			for (int bolt = 0; bolt < 3; bolt++) {
				float turn = random.nextFloat() * Mth.TWO_PI, x = 0, z = 0;
				for (float at = 0; at < length; at += 1.5F) {
					turn += random.nextFloat() * 1.6F - 0.4F;
					float out = r * (0.95F + random.nextFloat() * 0.5F), nextX = Mth.cos(turn) * out, nextZ = Mth.sin(turn) * out, next = Math.min(length, at + 1.5F);
					vertex(buffer, pose, x - thick, at, z, WHITE, 0, 0);
					vertex(buffer, pose, x + thick, at, z, WHITE, 1, 0);
					vertex(buffer, pose, nextX + thick, next, nextZ, WHITE, 1, 0.1F);
					vertex(buffer, pose, nextX - thick, next, nextZ, WHITE, 0, 0.1F);
					vertex(buffer, pose, x, at, z - thick, WHITE, 0, 0);
					vertex(buffer, pose, x, at, z + thick, WHITE, 1, 0);
					vertex(buffer, pose, nextX, next, nextZ + thick, WHITE, 1, 0.1F);
					vertex(buffer, pose, nextX, next, nextZ - thick, WHITE, 0, 0.1F);
					x = nextX;
					z = nextZ;
				}
			}
		});
	}

	// ---- His death

	/**
	 * Shafts of light that break out of him, more and more of them, after the Dragon's. They're the colours of his hex and his beam.
	 *
	 * @param dying from 0 to 1
	 */
	static void rays(PoseStack poseStack, SubmitNodeCollector collector, float dying) {
		Layer.RAYS.submit(poseStack, collector, (pose, buffer) -> {
			RandomSource random = RandomSource.create(432);
			Quaternionf turn = new Quaternionf();
			float burst = Math.max(0, (dying - 0.85F) / 0.15F);
			for (int i = 0; i < (dying + dying * dying) * 28; i++) {
				turn.rotationXYZ(random.nextFloat() * Mth.TWO_PI + dying * 2, random.nextFloat() * Mth.TWO_PI, random.nextFloat() * Mth.TWO_PI + dying * 3);
				pose.rotate(turn);
				float length = 3 + random.nextFloat() * 6 + dying * 5 + burst * 8, wide = length * (0.07F + random.nextFloat() * 0.08F);
				int hot = i % 2 == 0 ? 0xFFE6C8FF : 0xFFFFD2A0, cold = i % 2 == 0 ? 0x008308E4 : 0x00FF2A1C;
				for (int side = 0; side < 3; side++) {
					float a = side * Mth.TWO_PI / 3, b = (side + 1) * Mth.TWO_PI / 3;
					buffer.addVertex(pose, 0, 0, 0).setColor(hot);
					buffer.addVertex(pose, Mth.cos(a) * wide, length, Mth.sin(a) * wide).setColor(cold);
					buffer.addVertex(pose, Mth.cos(b) * wide, length, Mth.sin(b) * wide).setColor(cold);
				}
			}
		});
	}

	/** A long prism with {@code sides} sides. Its texture runs along it. */
	private static void tube(PoseStack poseStack, SubmitNodeCollector collector, Layer layer, int sides, float r, float length, float scroll, int colour) {
		layer.submit(poseStack, collector, (pose, buffer) -> {
			for (int i = 0; i < sides; i++) {
				float a = i * Mth.TWO_PI / sides, b = (i + 1) * Mth.TWO_PI / sides, v0 = scroll, v1 = length / 8 + scroll;
				float u0 = (float) i / sides, u1 = (float) (i + 1) / sides;
				vertex(buffer, pose, Mth.cos(a) * r, 0, Mth.sin(a) * r, colour, u0, v0);
				vertex(buffer, pose, Mth.cos(b) * r, 0, Mth.sin(b) * r, colour, u1, v0);
				vertex(buffer, pose, Mth.cos(b) * r, length, Mth.sin(b) * r, colour, u1, v1);
				vertex(buffer, pose, Mth.cos(a) * r, length, Mth.sin(a) * r, colour, u0, v1);
			}
		});
	}

	/** Its side always counts as facing up, however it's turned. Otherwise the game shades it like a block. */
	private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, int colour, float u, float v) {
		buffer.addVertex(pose, x, y, z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(0, 1, 0);
	}
}
