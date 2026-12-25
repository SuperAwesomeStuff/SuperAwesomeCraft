package com.superawesomestuff.craft.client.stronghold;

import com.superawesomestuff.craft.stronghold.HordeMobs;
import com.superawesomestuff.craft.stronghold.RaisedPiglin;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.piglin.AdultZombifiedPiglinModel;
import net.minecraft.client.model.monster.piglin.ZombifiedPiglinModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.PiglinRenderer;
import net.minecraft.client.renderer.entity.state.ZombifiedPiglinRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** The piglin horde. The necromancer has a model of his own, and the rest look like vanilla's piglins. */
public final class HordeRenderers {
	private static final Identifier ROTTEN = Identifier.withDefaultNamespace("textures/entity/piglin/zombified_piglin.png");

	private HordeRenderers() {
	}

	public static void init() {
		NecromancerRenderer.registerLayers();
		BeamShake.init();
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, HordeMobs.PIGLIN, context -> new PiglinRenderer(context,
			ModelLayers.PIGLIN, ModelLayers.PIGLIN_BABY, ModelLayers.PIGLIN_ARMOR, ModelLayers.PIGLIN_BABY_ARMOR));
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, HordeMobs.RAISED, Rotten::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, HordeMobs.NECROMANCER, NecromancerRenderer::new);
		EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, HordeMobs.HEX, NecromancerMagic.CircleRenderer::new);
	}

	private static final class State extends ZombifiedPiglinRenderState {
		/** From 0 to 1, how far both arms are up. */
		private float armsUp;
		private boolean shaking;
		/** How far it's still in the floor. */
		private float sunk;
	}

	private static final class Model extends AdultZombifiedPiglinModel {
		private Model(ModelPart root) {
			super(root);
		}

		@Override
		public void setupAnim(ZombifiedPiglinRenderState anyState) {
			super.setupAnim(anyState);
			if (anyState instanceof State state && state.armsUp > 0) {
				float sway = Mth.sin(state.ageInTicks * 0.25F) * 0.12F;
				this.rightArm.xRot = Mth.lerp(state.armsUp, this.rightArm.xRot, -2.7F + sway);
				this.leftArm.xRot = Mth.lerp(state.armsUp, this.leftArm.xRot, -2.7F - sway);
				this.rightArm.zRot = 0.3F * state.armsUp;
				this.leftArm.zRot = -0.3F * state.armsUp;
			}
		}
	}

	/** The dead he raises. */
	private static final class Rotten extends HumanoidMobRenderer<RaisedPiglin, ZombifiedPiglinRenderState, ZombifiedPiglinModel> {
		private Rotten(EntityRendererProvider.Context context) {
			super(context, new Model(context.bakeLayer(ModelLayers.ZOMBIFIED_PIGLIN)), 0.5F);
		}

		@Override
		public ZombifiedPiglinRenderState createRenderState() {
			return new State();
		}

		@Override
		public void extractRenderState(RaisedPiglin mob, ZombifiedPiglinRenderState anyState, float partialTicks) {
			super.extractRenderState(mob, anyState, partialTicks);
			State state = (State) anyState;
			state.isAggressive = mob.isAggressive();
			state.shaking = mob.worships();
			state.armsUp = mob.worships() ? 1 : 0;
			state.sunk = mob.worships() ? 0 : Math.max(0, 1 - (mob.tickCount + partialTicks) / RaisedPiglin.RISING) * 2;
		}

		@Override
		protected boolean isShaking(ZombifiedPiglinRenderState state) {
			return super.isShaking(state) || ((State) state).shaking;
		}

		@Override
		protected void scale(ZombifiedPiglinRenderState state, PoseStack poseStack) {
			poseStack.translate(0, ((State) state).sunk, 0);
		}

		@Override
		public Identifier getTextureLocation(ZombifiedPiglinRenderState state) {
			return ROTTEN;
		}
	}
}
