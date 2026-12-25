package com.superawesomestuff.craft.client.stronghold;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The piglin necromancer's boxes. tools/necromancer/build.py writes this file and his texture together, so change him there. */
final class NecromancerMesh {
	private NecromancerMesh() {
	}

	static LayerDefinition body() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create(), PartPose.offset(0F, 10F, 0.5F));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create()
			.texOffs(48, 34).addBox(-2.5F, -0.5F, -2.5F, 5F, 8F, 5F)
			.texOffs(0, 34).addBox(-3F, 6F, -3.5F, 5F, 8F, 7F, new CubeDeformation(0.3F))
			.texOffs(12, 73).addBox(-1.5F, 11.8F, -3F, 3F, 2F, 5F), PartPose.offset(-2.5F, 10F, 0.5F));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create()
			.texOffs(68, 34).addBox(-2.5F, -0.5F, -2.5F, 5F, 8F, 5F)
			.texOffs(24, 34).addBox(-2.5F, 6F, -3.5F, 5F, 8F, 7F, new CubeDeformation(0.3F))
			.texOffs(28, 73).addBox(-1.5F, 11.8F, -3F, 3F, 2F, 5F), PartPose.offset(2.5F, 10F, 0.5F));
		PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create()
			.texOffs(48, 0).addBox(-4F, -12F, -2.5F, 8F, 13F, 5F), PartPose.offset(0F, 0F, 0F));
		hips.addOrReplaceChild("sash", CubeListBuilder.create()
			.texOffs(88, 34).addBox(-1.5F, -1F, -0.5F, 3F, 12F, 1F), PartPose.offsetAndRotation(0F, 0F, -2.9F, -0.09F, 0F, 0F));
		torso.addOrReplaceChild("mantle", CubeListBuilder.create()
			.texOffs(0, 49).addBox(-6F, -0.5F, -3.5F, 12F, 6F, 7F)
			.texOffs(38, 49).addBox(-5F, -2F, -4F, 10F, 4F, 8F, new CubeDeformation(0.2F)), PartPose.offset(0F, -12F, 0F));
		PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create()
			.texOffs(74, 0).addBox(-5F, -8F, -4F, 10F, 8F, 8F)
			.texOffs(84, 73).addBox(-2F, -4F, -6F, 4F, 4F, 2F)
			.texOffs(0, 81).addBox(2F, -3F, -6F, 1F, 3F, 1F)
			.texOffs(4, 81).addBox(-3F, -3F, -6F, 1F, 3F, 1F)
			.texOffs(4, 0).addBox(-6F, -9F, -4F, 12F, 9F, 10F, new CubeDeformation(0.15F))
			.texOffs(8, 81).addBox(-6F, -9.6F, -6F, 12F, 2F, 2F)
			.texOffs(30, 62).addBox(-6.2F, -7.6F, -5.5F, 1F, 8F, 2F)
			.texOffs(36, 62).addBox(5.2F, -7.6F, -5.5F, 1F, 8F, 2F)
			.texOffs(44, 73).addBox(-3.5F, -10.6F, -5F, 7F, 1F, 6F), PartPose.offset(0F, -12F, -2.5F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create()
			.texOffs(20, 62).addBox(-1F, 0F, -2F, 1F, 6F, 4F), PartPose.offsetAndRotation(-4.8F, -6F, 0F, 0F, 0F, 0.5585F));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create()
			.texOffs(74, 62).addBox(0F, 0F, -2F, 1F, 4F, 4F), PartPose.offsetAndRotation(4.8F, -6F, 0F, 0F, 0F, -0.4538F));
		head.addOrReplaceChild("hood", CubeListBuilder.create()
			.texOffs(84, 62).addBox(-4F, 0F, 0F, 8F, 5F, 3F)
			.texOffs(70, 73).addBox(-2.5F, 4F, 0.8F, 5F, 5F, 2F)
			.texOffs(120, 73).addBox(-1F, 8F, 1F, 2F, 4F, 1F), PartPose.offsetAndRotation(0F, -9F, 5F, 0.5F, 0F, 0F));
		PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create()
			.texOffs(106, 62).addBox(-1.5F, 6F, -1.5F, 3F, 5F, 3F)
			.texOffs(42, 62).addBox(-2F, -1.5F, -2F, 4F, 5F, 4F)
			.texOffs(74, 49).addBox(-2.5F, 3F, -2.5F, 5F, 6F, 5F)
			.texOffs(96, 73).addBox(-1.5F, 10.5F, -1.5F, 3F, 3F, 3F), PartPose.offset(-6F, -10F, 0F));
		torso.addOrReplaceChild("left_arm", CubeListBuilder.create()
			.texOffs(0, 73).addBox(-1.5F, 6F, -1.5F, 3F, 5F, 3F)
			.texOffs(58, 62).addBox(-2F, -1.5F, -2F, 4F, 5F, 4F)
			.texOffs(94, 49).addBox(-2.5F, 3F, -2.5F, 5F, 6F, 5F)
			.texOffs(108, 73).addBox(-1.5F, 10.5F, -1.5F, 3F, 3F, 3F), PartPose.offset(6F, -10F, 0F));
		PartDefinition crook = rightArm.addOrReplaceChild("crook", CubeListBuilder.create()
			.texOffs(0, 0).addBox(-0.5F, -21F, -0.5F, 1F, 33F, 1F, new CubeDeformation(0.25F))
			.texOffs(36, 81).addBox(-1.5F, -23F, -0.5F, 1F, 3F, 1F, new CubeDeformation(0.25F))
			.texOffs(60, 81).addBox(-3.5F, -24F, -0.5F, 3F, 1F, 1F, new CubeDeformation(0.25F))
			.texOffs(68, 81).addBox(-6.5F, -25F, -0.5F, 4F, 1F, 1F, new CubeDeformation(0.25F))
			.texOffs(40, 81).addBox(-7.5F, -24F, -0.5F, 1F, 3F, 1F, new CubeDeformation(0.25F))
			.texOffs(78, 81).addBox(-6.5F, -22F, -0.5F, 1F, 1F, 1F, new CubeDeformation(0.25F)), PartPose.offset(0F, 12F, -0.5F));
		crook.addOrReplaceChild("lantern", CubeListBuilder.create()
			.texOffs(56, 81).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F)
			.texOffs(44, 81).addBox(-1.5F, 2F, -1.5F, 3F, 1F, 3F)
			.texOffs(0, 62).addBox(-2.5F, 3F, -2.5F, 5F, 6F, 5F), PartPose.offset(-7F, -20.5F, 0F));
		return LayerDefinition.create(mesh, 128, 96);
	}

	/** Only his outline, a little further out. */
	static LayerDefinition shield() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create(), PartPose.offset(0F, 10F, 0.5F));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create()
			.texOffs(0, 34).addBox(-3F, 6F, -3.5F, 5F, 8F, 7F, new CubeDeformation(1.2F)), PartPose.offset(-2.5F, 10F, 0.5F));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create()
			.texOffs(24, 34).addBox(-2.5F, 6F, -3.5F, 5F, 8F, 7F, new CubeDeformation(1.2F)), PartPose.offset(2.5F, 10F, 0.5F));
		PartDefinition torso = hips.addOrReplaceChild("torso", CubeListBuilder.create()
			.texOffs(48, 0).addBox(-4F, -12F, -2.5F, 8F, 13F, 5F, new CubeDeformation(0.9F)), PartPose.offset(0F, 0F, 0F));
		hips.addOrReplaceChild("sash", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, 0F, -2.9F, -0.09F, 0F, 0F));
		torso.addOrReplaceChild("mantle", CubeListBuilder.create()
			.texOffs(0, 49).addBox(-6F, -0.5F, -3.5F, 12F, 6F, 7F, new CubeDeformation(0.9F)), PartPose.offset(0F, -12F, 0F));
		PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create()
			.texOffs(4, 0).addBox(-6F, -9F, -4F, 12F, 9F, 10F, new CubeDeformation(1.05F)), PartPose.offset(0F, -12F, -2.5F));
		head.addOrReplaceChild("right_ear", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.8F, -6F, 0F, 0F, 0F, 0.5585F));
		head.addOrReplaceChild("left_ear", CubeListBuilder.create(), PartPose.offsetAndRotation(4.8F, -6F, 0F, 0F, 0F, -0.4538F));
		head.addOrReplaceChild("hood", CubeListBuilder.create(), PartPose.offsetAndRotation(0F, -9F, 5F, 0.5F, 0F, 0F));
		PartDefinition rightArm = torso.addOrReplaceChild("right_arm", CubeListBuilder.create()
			.texOffs(74, 49).addBox(-2.5F, 3F, -2.5F, 5F, 6F, 5F, new CubeDeformation(0.9F)), PartPose.offset(-6F, -10F, 0F));
		torso.addOrReplaceChild("left_arm", CubeListBuilder.create()
			.texOffs(94, 49).addBox(-2.5F, 3F, -2.5F, 5F, 6F, 5F, new CubeDeformation(0.9F)), PartPose.offset(6F, -10F, 0F));
		PartDefinition crook = rightArm.addOrReplaceChild("crook", CubeListBuilder.create(), PartPose.offset(0F, 12F, -0.5F));
		crook.addOrReplaceChild("lantern", CubeListBuilder.create(), PartPose.offset(-7F, -20.5F, 0F));
		return LayerDefinition.create(mesh, 64, 32);
	}
}
