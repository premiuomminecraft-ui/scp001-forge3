package com.example.gateguardian.client;

import com.example.gateguardian.HolyPillarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Cerchio di avviso a terra e colonna di luce che sale al momento del colpo. */
public class HolyPillarRenderer extends EntityRenderer<HolyPillarEntity> {
    public HolyPillarRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(HolyPillarEntity entity) {
        return new ResourceLocation("minecraft", "textures/misc/white.png");
    }

    @Override
    public boolean shouldRender(HolyPillarEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double x, double y, double z) {
        return true;
    }

    @Override
    public void render(HolyPillarEntity entity, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float time = entity.tickCount + partial;
        float delay = entity.getDelay();
        float radius = entity.getRadius();
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        pose.pushPose();
        pose.translate(0, 0.06, 0);

        if (time < delay) {
            // Avviso: cerchio pieno che pulsa, piu' intenso man mano che il colpo si avvicina
            float charge = Mth.clamp(time / delay, 0F, 1F);
            float pulse = 0.6F + 0.4F * Mth.sin(time * 0.9F);
            int alpha = (int) (60 + 120 * charge * pulse);
            FxRender.tube(vc, pose, radius, radius, 0, 0, 28, 0xFF8A20, alpha, alpha);
            FxRender.tube(vc, pose, radius * 0.35F, radius * 0.35F, 0, 0, 20,
                    0xFFE070, (int) (alpha * 0.6F), (int) (alpha * 0.6F));
        } else {
            // Colpo: colonna verso l'alto che si spegne
            float life = Mth.clamp((time - delay) / HolyPillarEntity.ACTIVE_TIME, 0F, 1F);
            int alpha = (int) (230 * (1 - life));
            FxRender.tube(vc, pose, radius, radius * 0.75F, 0, 14, 24, 0xFFD070, alpha, 0);
            FxRender.tube(vc, pose, radius * 0.55F, radius * 0.4F, 0, 16, 20,
                    0xFFF6D8, alpha, 0);
            FxRender.tube(vc, pose, radius, radius, 0, 0, 28,
                    0xFFB040, (int) (alpha * 0.8F), (int) (alpha * 0.8F));
        }
        pose.popPose();
    }
}
