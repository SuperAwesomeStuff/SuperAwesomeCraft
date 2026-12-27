package com.superawesomestuff.craft.client.stronghold;

import com.mojang.blaze3d.vertex.PoseStack;
import com.superawesomestuff.craft.SuperAwesomeCraft;
import com.superawesomestuff.craft.client.stronghold.NecromancerMagic.Beam;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.Cast;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.SkyBeam;
import com.superawesomestuff.craft.stronghold.PiglinNecromancer.Stance;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

final class NecromancerRenderer extends MobRenderer<PiglinNecromancer, NecromancerModel.State, NecromancerModel> {
	private static final ModelLayerLocation BODY_LAYER = new ModelLayerLocation(SuperAwesomeCraft.id("piglin_necromancer"), "main");
	private static final ModelLayerLocation SHIELD_LAYER = new ModelLayerLocation(SuperAwesomeCraft.id("piglin_necromancer"), "shield");
	private static final Identifier TEXTURE = SuperAwesomeCraft.id("textures/entity/piglin_necromancer/piglin_necromancer.png");
	/** What shines in the dark: his eye and the lantern. */
	private static final RenderType GLOW = RenderTypes.eyes(SuperAwesomeCraft.id("textures/entity/piglin_necromancer/piglin_necromancer_glow.png"));
	private static final Identifier SHIELD = Identifier.withDefaultNamespace("textures/entity/wither/wither_armor.png");
	private static final int SOUL = 0xFF1FC8C0;
	/** Where holes appear in him first. It's the Dragon's. */
	private static final Identifier CRACKS = Identifier.withDefaultNamespace("textures/entity/enderdragon/dragon_exploding.png");
	/** From when on he breaks up. */
	private static final float BREAKS_UP = 0.45F;
	/** How many ticks he takes from one pose to the next. */
	private static final float CHANGE = 6;

	NecromancerRenderer(EntityRendererProvider.Context context) {
		super(context, new NecromancerModel(context.bakeLayer(BODY_LAYER)), 0.5F);
		this.addLayer(new EyesLayer<>(this) {
			@Override
			public RenderType renderType() {
				return GLOW;
			}
		});
		NecromancerModel shield = new NecromancerModel(context.bakeLayer(SHIELD_LAYER));
		// Like the Wither's, but in the colour of souls.
		this.addLayer(new RenderLayer<>(this) {
			@Override
			public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, NecromancerModel.State state, float yRot, float xRot) {
				if (state.shielded) {
					float turn = state.ageInTicks * 0.01F % 1;
					collector.order(1).submitModel(shield, state, poseStack, RenderTypes.energySwirl(SHIELD, turn, turn), light, OverlayTexture.NO_OVERLAY, SOUL, null, state.outlineColor);
				}
			}
		});
	}

	static void registerLayers() {
		ModelLayerRegistry.registerModelLayer(BODY_LAYER, NecromancerMesh::body);
		ModelLayerRegistry.registerModelLayer(SHIELD_LAYER, NecromancerMesh::shield);
	}

	@Override
	public NecromancerModel.State createRenderState() {
		return new NecromancerModel.State();
	}

	@Override
	public void extractRenderState(PiglinNecromancer mob, NecromancerModel.State state, float partialTicks) {
		super.extractRenderState(mob, state, partialTicks);
		PiglinNecromancer.Act before = mob.actBefore(), now = mob.act();
		float changed = Math.clamp((mob.actTicks() + partialTicks) / CHANGE, 0, 1), eased = changed * changed * (3 - 2 * changed);
		state.pose = NecromancerModel.Pose.of(before).to(NecromancerModel.Pose.of(now), eased);
		state.flying = Mth.lerp(eased, before.stance().flies() ? 1 : 0, now.stance().flies() ? 1 : 0);
		state.shielded = now.stance().flies();
		Vec3 at = mob.getPosition(partialTicks), move = at.subtract(mob.position());
		state.dying = now.stance() == Stance.DYING ? Math.min(1, (mob.deathTime + partialTicks) / PiglinNecromancer.DEATH) : 0;
		if (state.dying > 0) {
			// He doesn't fall over and turn red like other mobs.
			state.deathTime = 0;
			state.hasRedOverlay = false;
			state.beams = mob.skyBeams(partialTicks).stream().map(beam -> new Beam(beam.from().subtract(at), beam.to().subtract(at), beam.ticks(), SkyBeam.WIND_UP, SkyBeam.LASTS, false)).toList();
		} else {
			state.beams = now.cast() != Cast.BEAM ? List.of()
				: mob.beamEnds(partialTicks).stream().map(end -> new Beam(mob.beamStart(end).add(move).subtract(at), end.subtract(at), mob.beamTicks() + partialTicks, mob.beamWindUp(), Cast.BEAM.lasts, true)).toList();
		}
	}

	@Override
	protected @Nullable RenderType getRenderType(NecromancerModel.State state, boolean visible, boolean transparent, boolean glowing) {
		return state.dying > BREAKS_UP ? RenderTypes.entityCutoutDissolve(TEXTURE, CRACKS) : super.getRenderType(state, visible, transparent, glowing);
	}

	@Override
	protected int getModelTint(NecromancerModel.State state) {
		return ARGB.white(1 - 0.85F * Math.max(0, (state.dying - BREAKS_UP) / (1 - BREAKS_UP)));
	}

	/** He flashes faster and faster, like a Creeper. */
	@Override
	protected float getWhiteOverlayProgress(NecromancerModel.State state) {
		return state.dying > 0 && (int) (state.dying * state.dying * 50) % 2 == 1 ? 0.6F : 0;
	}

	@Override
	protected boolean isShaking(NecromancerModel.State state) {
		return state.dying > 0 || super.isShaking(state);
	}

	@Override
	public void submit(NecromancerModel.State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		state.beams.forEach(beam -> NecromancerMagic.beam(poseStack, collector, beam));
		if (state.dying > 0) {
			poseStack.pushPose();
			poseStack.translate(0, state.boundingBoxHeight * 0.6F, 0);
			NecromancerMagic.rays(poseStack, collector, state.dying);
			poseStack.popPose();
		}
	}

	/** Room for the crook, which reaches well past his hitbox, and for every beam. */
	@Override
	protected AABB getBoundingBoxForCulling(PiglinNecromancer mob, float partialTicks) {
		AABB box = super.getBoundingBoxForCulling(mob, partialTicks).inflate(2);
		if (mob.stance() == Stance.DYING) {
			return box.inflate(60);
		}
		if (mob.act().cast() == Cast.BEAM) {
			for (Vec3 end : mob.beamEnds()) {
				box = box.minmax(new AABB(mob.position(), end).inflate(PiglinNecromancer.BEAM_RADIUS * 2));
			}
		}
		return box;
	}

	@Override
	public Identifier getTextureLocation(NecromancerModel.State state) {
		return TEXTURE;
	}
}
