package com.example.gateguardian.client;

import com.example.gateguardian.GateGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;

/** Ali di luce, aureola e lama infuocata. */
public class HolyLayer extends RenderLayer<GateGuardianEntity, GateGuardianModel> {
    private static final int WHITE = 0xFFF6D8;

    public HolyLayer(RenderLayerParent<GateGuardianEntity, GateGuardianModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light,
                       GateGuardianEntity entity, float limbSwing, float limbAmount,
                       float partial, float age, float headYaw, float headPitch) {
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        int color = entity.phaseColor();
        for (int pair = 0; pair < entity.getPhase(); pair++) {
            wing(vc, pose, 1, pair, age, color);
            wing(vc, pose, -1, pair, age, color);
        }
        halo(vc, pose, age, color);
        blade(vc, pose, age, color, entity.getPhase());
    }

    private void wing(VertexConsumer vc, PoseStack pose, int side, int pair,
                      float age, int color) {
        pose.pushPose();
        pose.translate(side * 0.12F, 0.25F + pair * 0.12F, 0.2F);
        float flap = Mth.sin(age * 0.09F - pair * 0.6F) * 14F;
        pose.mulPose(Axis.YP.rotationDegrees(-side * (22F + flap)));
        int feathers = 9;
        for (int i = 0; i < feathers; i++) {
            float f = i / (float) (feathers - 1);
            float a = (62F - pair * 38F - f * 75F) * Mth.DEG_TO_RAD;
            float length = (1.9F - f * 0.9F) * (1F - pair * 0.12F);
            float x = Mth.cos(a);
            float y = -Mth.sin(a);
            float z = i * 0.012F;
            feather(vc, pose, side, x, y, z, 0.09F, length, color, 190, 15);
            feather(vc, pose, side, x, y, z - 0.01F, 0.027F, length * 0.8F, WHITE, 220, 0);
        }
        pose.popPose();
    }

    private void feather(VertexConsumer vc, PoseStack pose, int side, float x, float y, float z,
                         float width, float length, int color, int alpha0, int alpha1) {
        float px = -y * width;
        float py = x * width;
        float bx = x * 0.12F;
        float by = y * 0.12F;
        float ex = x * length;
        float ey = y * length;
        FxRender.quad(vc, pose,
                new float[]{side * (bx - px), by - py, z},
                new float[]{side * (bx + px), by + py, z},
                new float[]{side * (ex + px * 0.5F), ey + py * 0.5F, z + 0.08F},
                new float[]{side * (ex - px * 0.5F), ey - py * 0.5F, z + 0.08F},
                color, alpha0, alpha1);
    }

    private void halo(VertexConsumer vc, PoseStack pose, float age, int color) {
        pose.pushPose();
        pose.translate(0, -0.72F + Mth.sin(age * 0.08F) * 0.02F, 0);
        pose.mulPose(Axis.YP.rotationDegrees(age * 2F));
        FxRender.tube(vc, pose, 0.32F, 0.38F, 0, 0, 24, WHITE, 230, 230);
        FxRender.tube(vc, pose, 0.38F, 0.52F, 0, 0, 24, color, 150, 0);
        for (int i = 0; i < 8; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 45F));
            FxRender.quad(vc, pose,
                    new float[]{0.4F, 0, -0.025F}, new float[]{0.4F, 0, 0.025F},
                    new float[]{0.62F, 0, 0.005F}, new float[]{0.62F, 0, -0.005F},
                    WHITE, 230, 60);
            pose.popPose();
        }
        pose.popPose();
    }

    private void blade(VertexConsumer vc, PoseStack pose, float age, int color, int phase) {
        pose.pushPose();
        getParentModel().rightArm.translateAndRotate(pose);
        pose.translate(-1F / 16F, 10F / 16F, -5F / 16F);
        pose.mulPose(Axis.XP.rotationDegrees(-90F));
        float length = 1.7F + phase * 0.2F;
        float flicker = Mth.sin(age * 0.9F) * 0.015F;
        FxRender.tube(vc, pose, 0.05F, 0.01F, 0, length, 4, WHITE, 255, 200);
        FxRender.tube(vc, pose, 0.10F + flicker, 0.03F, 0, length * 1.05F, 6, color, 170, 40);
        // Lingue di fuoco che scorrono lungo la lama
        for (int i = 0; i < 7; i++) {
            float p = (age * 0.04F + i / 7F) % 1F;
            pose.pushPose();
            pose.translate(0, p * length, 0);
            pose.mulPose(Axis.YP.rotationDegrees(i * 97F + age * 6F));
            FxRender.tube(vc, pose, 0.13F * (1 - p * 0.6F), 0, 0, 0.3F, 5,
                    color, (int) (130 * (1 - p)), 0);
            pose.popPose();
        }
        pose.popPose();
    }
}
