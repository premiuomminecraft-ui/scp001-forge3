package com.example.gateguardian.client;

import com.example.gateguardian.GateGuardianEntity;
import com.example.gateguardian.GateGuardianMod;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class GateGuardianModel extends HierarchicalModel<GateGuardianEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            new ResourceLocation(GateGuardianMod.MODID, "gate_guardian"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart skirt;
    public final ModelPart rightArm;
    private final ModelPart leftArm;

    public GateGuardianModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.skirt = root.getChild("skirt");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // Texture: meta' superiore = veste avorio, meta' inferiore = oro
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8)
                .texOffs(0, 64).addBox(-4.5F, -9, -4.5F, 9, 2, 9)
                .texOffs(0, 64).addBox(-3, -5, -4.3F, 2, 1, 1)
                .texOffs(0, 64).addBox(1, -5, -4.3F, 2, 1, 1), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, 0, -2.5F, 9, 13, 5)
                .texOffs(0, 64).addBox(-5, 1, -3, 10, 6, 6)
                .texOffs(0, 64).addBox(-5, 11, -3, 10, 2, 6), PartPose.ZERO);
        root.addOrReplaceChild("skirt", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, 0, -3, 10, 11, 6)
                .texOffs(0, 64).addBox(-1.5F, 0, -3.3F, 3, 10, 1),
                PartPose.offset(0, 13, 0));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3, -2, -2, 4, 13, 4)
                .texOffs(0, 64).addBox(-4, -3, -3, 6, 4, 6)
                .texOffs(0, 64).addBox(-1.75F, 9.25F, -4, 1.5F, 1.5F, 8)
                .texOffs(0, 64).addBox(-4.5F, 9, -5, 7, 2, 1.5F),
                PartPose.offset(-5.5F, 2, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1, -2, -2, 4, 13, 4)
                .texOffs(0, 64).addBox(-2, -3, -3, 6, 4, 6),
                PartPose.offset(5.5F, 2, 0));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() { return root; }

    private static float progress(float time, float start, float end) {
        float p = Mth.clamp((time - start) / (end - start), 0F, 1F);
        return p * p * (3 - 2 * p);
    }

    @Override
    public void setupAnim(GateGuardianEntity entity, float limbSwing, float limbAmount,
                          float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float breath = Mth.sin(age * 0.07F);
        rightArm.xRot = -0.35F + breath * 0.04F;
        rightArm.zRot = 0.12F;
        leftArm.xRot = breath * 0.05F;
        leftArm.zRot = -0.12F - breath * 0.03F;
        skirt.xRot = limbAmount * 0.25F + Mth.sin(age * 0.09F) * 0.04F;

        float t = entity.attackTime + (age - entity.tickCount);
        switch (entity.getAttack()) {
            case GateGuardianEntity.SWEEP -> {
                float raise = progress(t, 0, 11);
                float hit = progress(t, 12, 17);
                rightArm.xRot = Mth.lerp(hit, Mth.lerp(raise, -0.35F, -2.4F), -0.6F);
                rightArm.yRot = Mth.lerp(hit, raise * 0.8F, -0.9F);
                if (entity.getPhase() >= 2 && t > 19) {
                    rightArm.yRot = Mth.lerp(progress(t, 20, 26), -0.9F, 1F);
                    rightArm.xRot = -1.3F;
                }
                body.yRot = rightArm.yRot * 0.25F;
            }
            case GateGuardianEntity.FIRE_WAVE -> {
                float arm = Mth.lerp(progress(t, 16, 20),
                        -0.35F - 2.5F * progress(t, 0, 15), -0.2F);
                rightArm.xRot = arm;
                leftArm.xRot = arm;
            }
            case GateGuardianEntity.DASH -> {
                rightArm.xRot = Mth.lerp(progress(t, 16, 21), 0.9F, -0.7F);
                leftArm.xRot = 0.8F;
                skirt.xRot = 0.6F * progress(t, 16, 22);
            }
            case GateGuardianEntity.PILLARS -> {
                leftArm.xRot = -2.8F * progress(t, 0, 14);
                head.xRot = -0.4F;
            }
            case GateGuardianEntity.JUDGEMENT, GateGuardianEntity.NOVA -> {
                float open = progress(t, 0, 30);
                rightArm.zRot = 1.45F * open;
                leftArm.zRot = -1.45F * open;
                head.xRot = -0.5F * open;
            }
            case GateGuardianEntity.TRANSITION -> {
                float open = progress(t, 47, 51);
                float close = progress(t, 0, 40) * (1 - open);
                rightArm.xRot = -1.3F * close;
                leftArm.xRot = -1.3F * close;
                rightArm.zRot = 1.8F * open;
                leftArm.zRot = -1.8F * open;
                head.xRot = 0.6F * close - 0.6F * open;
            }
            default -> { }
        }
        if (entity.deathTime > 0) {
            float open = progress(entity.deathTime, 0, 40);
            rightArm.zRot = 1.5F * open;
            leftArm.zRot = -1.5F * open;
            head.xRot = -0.7F * open;
        }
    }
}
