package com.superawesomestuff.craft.client.grave;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.superawesomestuff.craft.client.mixin.EntityRenderDispatcherAccessor;
import com.superawesomestuff.craft.grave.GraveBlockEntity;
import com.superawesomestuff.craft.grave.GraveBody;
import com.superawesomestuff.craft.grave.GraveCause;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.bee.BeeStingerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.projectile.ArrowModel;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws a grave as the dead player's body (docs/season-1/graves/README.md#what-it-looks-like): their skin, lying where
 * they died, posed by how they died, wearing their armour and holding what they held, with limbs drooping over ledges
 * as the server worked out ({@link com.superawesomestuff.craft.grave.GraveDroop}). The body's layout comes from
 * {@link GraveBody}, which the server uses too. Visible from 128 blocks, and drawn even when its chunk section isn't,
 * since the body reaches into the next blocks.
 */
public class GraveRenderer implements BlockEntityRenderer<GraveBlockEntity, GraveRenderState> {
	private static final Identifier STINGER_TEXTURE = Identifier.withDefaultNamespace("textures/entity/bee/bee_stinger.png");
	/** How far outside the skin armour sits, in model pixels. */
	private static final float ARMOUR_GAP = 1.1F;
	private static final int CACTUS_GREEN = 0xFF4FB043, BERRY_RED = 0xFFB0302A;
	private static final Identifier SOOT = com.superawesomestuff.craft.SuperAwesomeCraft.id("textures/entity/grave/grave_soot.png");
	private static final Identifier THORN = com.superawesomestuff.craft.SuperAwesomeCraft.id("textures/entity/grave/grave_thorn.png");
	private static final Identifier FROST = com.superawesomestuff.craft.SuperAwesomeCraft.id("textures/entity/grave/grave_frost.png");

	private final GraveHumanoidModel wide;
	private final GraveHumanoidModel slim;
	/** A shell just outside armour, for soot, frost and withering over everything the body wears. */
	private final GraveHumanoidModel shell;
	private final ArmorModelSet<GraveHumanoidModel> armour;
	private final ArmorModelSet<GraveHumanoidModel> slimArmour;
	private final ArrowModel arrowModel;
	private final ArrowRenderState arrowState = new ArrowRenderState();
	private final BeeStingerModel stingerModel;
	private final PlayerSkinRenderCache skins;
	private final ItemModelResolver items;
	private final BlockEntityRendererProvider.Context context;
	private @Nullable EquipmentLayerRenderer equipment;

	public GraveRenderer(BlockEntityRendererProvider.Context context) {
		this.context = context;
		this.wide = new GraveHumanoidModel(context.bakeLayer(ModelLayers.PLAYER));
		this.slim = new GraveHumanoidModel(context.bakeLayer(ModelLayers.PLAYER_SLIM));
		this.shell = new GraveHumanoidModel(net.minecraft.client.model.geom.builders.LayerDefinition.create(
			net.minecraft.client.model.HumanoidModel.createMesh(new net.minecraft.client.model.geom.builders.CubeDeformation(1.15F), 0.0F), 64, 32).bakeRoot());
		this.armour = ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.entityModelSet(), GraveHumanoidModel::new);
		this.slimArmour = ArmorModelSet.bake(ModelLayers.PLAYER_SLIM_ARMOR, context.entityModelSet(), GraveHumanoidModel::new);
		this.arrowModel = new ArrowModel(context.bakeLayer(ModelLayers.ARROW));
		this.stingerModel = new BeeStingerModel(context.bakeLayer(ModelLayers.BEE_STINGER));
		this.skins = context.playerSkinRenderCache();
		this.items = context.itemModelResolver();
	}

	private EquipmentLayerRenderer equipment() {
		if (this.equipment == null) {
			this.equipment = new EquipmentLayerRenderer(((EntityRenderDispatcherAccessor) this.context.entityRenderer()).superawesomecraft$equipmentAssets(),
				Minecraft.getInstance().getPalettedTextureManager());
		}
		return this.equipment;
	}

	@Override
	public GraveRenderState createRenderState() {
		return new GraveRenderState();
	}

	@Override
	public void extractRenderState(GraveBlockEntity grave, GraveRenderState state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(grave, state, partialTicks, cameraPosition, breakProgress);
		var skin = grave.profile() == null ? null : this.skins.getOrDefault(grave.profile());
		state.skinRenderType = skin == null ? PlayerSkinRenderCache.DEFAULT_PLAYER_SKIN_RENDER_TYPE : skin.renderType();
		state.slim = skin != null && skin.playerSkin().model() == PlayerModelType.SLIM;
		state.yaw = grave.yaw();
		state.onBack = grave.onBack();
		state.lowered = grave.lowered();
		state.cause = grave.cause();
		state.seed = grave.seed();
		state.inSnow = grave.inSnow();
		state.arrows = Math.max(grave.arrows(), grave.cause() == GraveCause.ARROW ? 3 : 0);
		state.stingers = Math.max(grave.stingers(), grave.cause() == GraveCause.STING ? 3 : 0);
		state.tint = switch (grave.cause()) {
			case FIRE -> 0xFF4A3F3A;
			case WITHER -> 0xFF5C5C5C;
			case FREEZE -> 0xFFC9E6FF;
			case DROWN -> 0xFFC3D3E3;
			default -> -1;
		};
		for (int i = 0; i < GraveBlockEntity.WORN; i++) {
			state.worn[i] = grave.worn(i);
		}
		this.items.updateForTopItem(state.rightHand, grave.worn(GraveBlockEntity.WORN_MAINHAND), ItemDisplayContext.GROUND,
			grave.getLevel(), null, (int) grave.seed());
		this.items.updateForTopItem(state.leftHand, grave.worn(GraveBlockEntity.WORN_OFFHAND), ItemDisplayContext.GROUND,
			grave.getLevel(), null, (int) grave.seed() + 1);
		RandomSource dropped = RandomSource.create(grave.seed() ^ 0x2545F4914F6CDD1DL);
		dropSpot(state.rightSpot, grave, true, dropped);
		dropSpot(state.leftSpot, grave, false, dropped);
		ItemStack stuck = switch (grave.cause()) {
			case DRIPSTONE -> new ItemStack(Items.POINTED_DRIPSTONE);
			case SLIME -> new ItemStack(Items.SLIME_BLOCK);
			case MAGMA -> new ItemStack(Items.MAGMA_BLOCK);
			default -> ItemStack.EMPTY;
		};
		this.items.updateForTopItem(state.stuck, stuck, ItemDisplayContext.NONE, grave.getLevel(), null, 0);
		this.items.updateForTopItem(state.snow, grave.inSnow() ? new ItemStack(Items.SNOW) : ItemStack.EMPTY, ItemDisplayContext.NONE, grave.getLevel(), null, 0);
		pose(state.pose, grave);
	}

	/** Works out every part's angle from the cause, the grave's own random splay, and the droop the server saved. */
	static void pose(GravePose pose, GraveBlockEntity grave) {
		float[] splay = GraveBody.splay(grave.cause(), grave.seed());
		// Droop tilts a part toward the floor: for a body on its back that's the back side (+z in the model).
		float down = grave.onBack() ? 1 : -1;
		float rad = Mth.DEG_TO_RAD;
		RandomSource random = RandomSource.create(grave.seed() ^ 0x5DEECE66DL);
		pose.headX = -down * grave.droop(GraveBlockEntity.HEAD) * rad;
		pose.headY = (random.nextFloat() - 0.5F) * 70 * rad;
		pose.headZ = 0;
		pose.headLift = grave.onBack() ? -2 : 2;
		pose.rightArmZ = splay[GraveBlockEntity.RIGHT_ARM] * rad;
		pose.leftArmZ = -splay[GraveBlockEntity.LEFT_ARM] * rad;
		pose.rightLegZ = splay[GraveBlockEntity.RIGHT_LEG] * rad;
		pose.leftLegZ = -splay[GraveBlockEntity.LEFT_LEG] * rad;
		pose.rightArmX = down * grave.droop(GraveBlockEntity.RIGHT_ARM) * rad;
		pose.leftArmX = down * grave.droop(GraveBlockEntity.LEFT_ARM) * rad;
		pose.rightLegX = down * grave.droop(GraveBlockEntity.RIGHT_LEG) * rad;
		pose.leftLegX = down * grave.droop(GraveBlockEntity.LEFT_LEG) * rad;
		pose.headZ = (random.nextFloat() - 0.5F) * 30 * rad;
		float up = -down;
		boolean free = grave.cause() != GraveCause.FREEZE && grave.cause() != GraveCause.DROWN;
		if (free) {
			// Every body lies a little differently: maybe an arm across the chest or flung up past the head, a knee drawn
			// up, or the legs crossed.
			switch (random.nextInt(6)) {
				case 0 -> {
					pose.rightArmZ = -40 * rad;
					pose.rightArmX += up * 28 * rad;
				}
				case 1 -> {
					pose.leftArmZ = 40 * rad;
					pose.leftArmX += up * 28 * rad;
				}
				case 2 -> pose.rightArmZ = (150 + random.nextFloat() * 25) * rad;
				case 3 -> pose.leftArmZ = -(150 + random.nextFloat() * 25) * rad;
				default -> {
				}
			}
			switch (random.nextInt(5)) {
				case 0 -> pose.rightLegX += up * (15 + random.nextFloat() * 15) * rad;
				case 1 -> pose.leftLegX += up * (15 + random.nextFloat() * 15) * rad;
				case 2 -> {
					pose.rightLegZ = -10 * rad;
					pose.leftLegZ = 4 * rad;
					pose.rightLegX += up * 8 * rad;
				}
				default -> {
				}
			}
		}
		pose.roll = (random.nextFloat() - 0.5F) * 22;
		if (grave.cause() == GraveCause.FREEZE) {
			// Curled up against the cold: knees and arms drawn in toward the chest, which faces up or down.
			pose.rightLegX += up * 35 * rad;
			pose.leftLegX += up * 40 * rad;
			pose.rightArmX += up * 70 * rad;
			pose.leftArmX += up * 65 * rad;
		}
	}

	@Override
	public void submit(GraveRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		GraveHumanoidModel body = state.slim ? this.slim : this.wide;
		poseStack.pushPose();
		// Lay a standing body down: the torso in this block, the head toward yaw, the back (or front) on the floor.
		poseStack.translate(0.5F, (float) (GraveBody.JOINT_HEIGHT - state.lowered), 0.5F);
		poseStack.rotateDegrees(Axis.YP, -state.yaw);
		// A little onto one side.
		poseStack.rotateDegrees(Axis.ZP, state.pose.roll);
		poseStack.translate(0.0F, 0.0F, -1.125F);
		poseStack.rotateDegrees(Axis.XP, 90.0F);
		if (!state.onBack) {
			poseStack.rotateDegrees(Axis.YP, 180.0F);
		}
		// Entity model space: y down, feet 24 pixels below the origin.
		poseStack.scale(-1.0F, -1.0F, 1.0F);
		poseStack.translate(0.0F, -1.501F, 0.0F);

		collector.submitModel(body, state.pose, poseStack, state.skinRenderType, state.lightCoords, OverlayTexture.NO_OVERLAY, state.tint, null, 0);
		if (state.breakProgress != null) {
			collector.order(1).submitCrumblingOverlay(body, state.pose, poseStack, state.skinRenderType, state.lightCoords, OverlayTexture.NO_OVERLAY, -1,
				state.breakProgress);
		}
		this.submitArmour(state, poseStack, collector);
		Identifier overlay = switch (state.cause) {
			case FIRE, WITHER -> SOOT;
			case FREEZE -> FROST;
			default -> null;
		};
		if (overlay != null) {
			int colour = state.cause == GraveCause.WITHER ? 0xC0606060 : -1;
			collector.submitModel(this.shell, state.pose, poseStack, net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(overlay),
				state.lightCoords, OverlayTexture.NO_OVERLAY, colour, null, 0);
		}
		// Pose the shared model now too, to find the hands and body parts below.
		body.setupAnim(state.pose);
		RandomSource random = RandomSource.create(state.seed);
		this.submitStuck(body, random, state.arrows, poseStack, collector, state.lightCoords, (pose, light) ->
			collector.submitModel(this.arrowModel, this.arrowState, pose, TippableArrowRenderer.NORMAL_ARROW_LOCATION, light, OverlayTexture.NO_OVERLAY, 0), true);
		this.submitStuck(body, random, state.stingers, poseStack, collector, state.lightCoords, (pose, light) ->
			collector.submitModel(this.stingerModel, Unit.INSTANCE, pose, this.stingerModel.renderType(STINGER_TEXTURE), light, OverlayTexture.NO_OVERLAY, -1, null, 0), false);
		if (state.cause == GraveCause.CACTUS || state.cause == GraveCause.BERRY) {
			int colour = state.cause == GraveCause.CACTUS ? CACTUS_GREEN : BERRY_RED;
			this.submitStuck(body, random, 12, poseStack, collector, state.lightCoords, (pose, light) -> {
				pose.scale(3.0F, 3.0F, 3.0F);
				collector.submitModel(this.stingerModel, Unit.INSTANCE, pose, this.stingerModel.renderType(THORN), light, OverlayTexture.NO_OVERLAY, colour, null, 0);
			}, false);
		}
		if (!state.stuck.isEmpty()) {
			int count = state.cause == GraveCause.DRIPSTONE ? 1 : 3;
			this.submitStuck(body, random, count, poseStack, collector, state.lightCoords, (pose, light) -> {
				float size = state.cause == GraveCause.DRIPSTONE ? 0.7F : 0.3F;
				pose.scale(size, size, size);
				state.stuck.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
			}, false);
		}
		poseStack.popPose();

		submitDropped(state.rightHand, state.rightSpot, poseStack, collector, state.lightCoords);
		submitDropped(state.leftHand, state.leftSpot, poseStack, collector, state.lightCoords);

		if (!state.snow.isEmpty()) {
			// A drift of snow over the body.
			poseStack.pushPose();
			poseStack.translate(0.5F, (float) (0.06 - state.lowered), 0.5F);
			poseStack.rotateDegrees(Axis.YP, -state.yaw);
			for (float along : new float[] {0.0F, -0.8F}) {
				poseStack.pushPose();
				poseStack.translate(0.0F, 0.0F, along);
				poseStack.scale(0.9F, 0.9F, 0.9F);
				state.snow.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
				poseStack.popPose();
			}
			poseStack.popPose();
		}
	}

	private void submitArmour(GraveRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
		ArmorModelSet<GraveHumanoidModel> set = state.slim ? this.slimArmour : this.armour;
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (int i = 0; i < slots.length; i++) {
			ItemStack stack = state.worn[i];
			Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
			if (equippable == null || equippable.slot() != slots[i] || equippable.assetId().isEmpty()) {
				continue;
			}
			EquipmentClientInfo.LayerType layer = slots[i] == EquipmentSlot.LEGS ? EquipmentClientInfo.LayerType.HUMANOID_LEGGINGS : EquipmentClientInfo.LayerType.HUMANOID;
			this.equipment().renderLayers(layer, equippable.assetId().get(), set.get(slots[i]), state.pose, stack, poseStack, collector, state.lightCoords, 0);
		}
	}

	/**
	 * Where a held item fell: on the floor beside its hand, a random way out from the body and spun at random, resting on
	 * whatever is below (or level with the body if there's nothing, as over the void).
	 */
	private static void dropSpot(GraveRenderState.Spot spot, GraveBlockEntity grave, boolean right, RandomSource random) {
		Vec3 forward = GraveBody.forward(grave.yaw());
		Vec3 side = GraveBody.right(grave.yaw(), grave.onBack()).scale(right ? 1 : -1);
		double along = -0.75 + random.nextFloat() * 1.0;
		double out = 0.6 + random.nextFloat() * 0.5;
		Vec3 at = forward.scale(along).add(side.scale(out));
		net.minecraft.core.BlockPos pos = grave.getBlockPos();
		double floor = pos.getY() - grave.lowered();
		var level = grave.getLevel();
		if (level != null) {
			// Not inside a wall: pull it in toward the body until there's room.
			for (int i = 0; i < 4 && solid(level, new Vec3(pos.getX() + 0.5 + at.x, floor + 0.05, pos.getZ() + 0.5 + at.z)); i++) {
				at = at.scale(0.7);
			}
			floor = restingY(level, pos.getX() + 0.5 + at.x, floor, pos.getZ() + 0.5 + at.z);
		}
		spot.x = (float) at.x;
		spot.z = (float) at.z;
		spot.y = (float) (floor - pos.getY());
		spot.spin = random.nextFloat() * 360;
		spot.tilt = (random.nextFloat() - 0.5F) * 10;
	}

	private static boolean solid(net.minecraft.world.level.Level level, Vec3 point) {
		net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(point);
		var shape = level.getBlockState(at).getCollisionShape(level, at);
		if (shape.isEmpty()) {
			return false;
		}
		Vec3 local = point.subtract(at.getX(), at.getY(), at.getZ());
		for (var box : shape.toAabbs()) {
			if (box.contains(local)) {
				return true;
			}
		}
		return false;
	}

	/** The top of whatever is under a point, looking down up to three blocks; {@code from} if there's nothing. */
	private static double restingY(net.minecraft.world.level.Level level, double x, double from, double z) {
		int startY = Mth.floor(from + 0.01);
		for (int y = startY; y > startY - 4; y--) {
			net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(x, y, z);
			var shape = level.getBlockState(at).getCollisionShape(level, at);
			double lx = x - at.getX(), lz = z - at.getZ();
			double top = Double.NEGATIVE_INFINITY;
			for (var box : shape.toAabbs()) {
				double boxTop = at.getY() + box.maxY;
				if (lx >= box.minX && lx <= box.maxX && lz >= box.minZ && lz <= box.maxZ && boxTop <= from + 0.01) {
					top = Math.max(top, boxTop);
				}
			}
			if (top > Double.NEGATIVE_INFINITY) {
				return top;
			}
		}
		return from;
	}

	private static void submitDropped(ItemStackRenderState item, GraveRenderState.Spot spot, PoseStack poseStack, SubmitNodeCollector collector, int light) {
		if (item.isEmpty()) {
			return;
		}
		net.minecraft.world.phys.AABB box = item.getModelBoundingBox();
		poseStack.pushPose();
		poseStack.translate(0.5F + spot.x, spot.y, 0.5F + spot.z);
		poseStack.rotateDegrees(Axis.YP, spot.spin);
		// Thin things (tools, flat items, shields) lie flat; chunky ones (blocks, lanterns) sit upright.
		boolean thin = box.getZsize() <= 0.0625 || box.getZsize() < 0.3 * Math.max(box.getXsize(), box.getYsize());
		if (!thin) {
			// A block or a chunky 3D item sits on the floor.
			poseStack.rotateDegrees(Axis.XP, spot.tilt);
			poseStack.translate(0.0F, (float) -box.minY, 0.0F);
		} else {
			// Lying flat.
			poseStack.translate(0.0F, (float) box.maxZ + 0.005F, 0.0F);
			poseStack.rotateDegrees(Axis.XP, 90.0F);
			poseStack.translate(0.0F, (float) -(box.minY + box.maxY) / 2, 0.0F);
		}
		item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}

	private interface StuckThing {
		void submit(PoseStack pose, int light);
	}

	/** Things stuck in the body at random points, like vanilla's arrows in a player: inside a part, or on its surface. */
	private void submitStuck(GraveHumanoidModel body, RandomSource random, int count, PoseStack poseStack, SubmitNodeCollector collector, int light,
		StuckThing thing, boolean inside) {
		for (int i = 0; i < count; i++) {
			poseStack.pushPose();
			ModelPart part = body.part(random.nextInt(6));
			ModelPart.Cube cube = part.getRandomCube(random);
			body.root().translateAndRotate(poseStack);
			part.translateAndRotate(poseStack);
			float x = random.nextFloat(), y = random.nextFloat(), z = random.nextFloat();
			// On the surface, push it out past where armour sits, so armour doesn't hide it.
			float ox = 0, oy = 0, oz = 0;
			if (!inside) {
				switch (random.nextInt(3)) {
					case 0 -> {
						x = x > 0.5F ? 1.0F : 0.0F;
						ox = x > 0.5F ? ARMOUR_GAP : -ARMOUR_GAP;
					}
					case 1 -> {
						y = y > 0.5F ? 1.0F : 0.0F;
						oy = y > 0.5F ? ARMOUR_GAP : -ARMOUR_GAP;
					}
					default -> {
						z = z > 0.5F ? 1.0F : 0.0F;
						oz = z > 0.5F ? ARMOUR_GAP : -ARMOUR_GAP;
					}
				}
			}
			poseStack.translate((Mth.lerp(x, cube.minX, cube.maxX) + ox) / 16.0F, (Mth.lerp(y, cube.minY, cube.maxY) + oy) / 16.0F,
				(Mth.lerp(z, cube.minZ, cube.maxZ) + oz) / 16.0F);
			float dx = -(x * 2 - 1), dy = -(y * 2 - 1), dz = -(z * 2 - 1);
			float flat = Mth.sqrt(dx * dx + dz * dz);
			poseStack.rotateDegrees(Axis.YP, (float) (Math.atan2(dx, dz) * Mth.RAD_TO_DEG) - 90.0F);
			poseStack.rotateDegrees(Axis.ZP, (float) (Math.atan2(dy, flat) * Mth.RAD_TO_DEG));
			thing.submit(poseStack, light);
			poseStack.popPose();
		}
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public int getViewDistance() {
		return 128;
	}
}
