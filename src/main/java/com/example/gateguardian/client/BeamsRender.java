package com.example.gateguardian.client;

import com.example.gateguardian.GateGuardianEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Raggi rotanti del "Giudizio": 3 fasci rotanti con base piu' larga. */
public class BeamsRender {
    private BeamsRender() { }

    public static void render(PoseStack pose, MultiBufferSource buffers,
                              GateGuardianEntity entity, float partial) {
        float time = entity.attackTime + partial;
        if (time < GateGuardianEntity.BEAM_START || time >= GateGuardianEntity.BEAM_END) return;

        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        int color = entity.phaseColor();
        pose.pushPose();
        pose.translate(0, 0.4F, 0);
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(
                    GateGuardianEntity.beamAngle(time, i))));
            // Il fascio si apre verso l'esterno: y0 = base, y1 = punta
            FxRender.tube(vc, pose, 0.9F, 0.05F, 0, GateGuardianEntity.BEAM_LENGTH, 6,
                    color, 150, 10);
            FxRender.tube(vc, pose, 0.45F, 0.02F, 0, GateGuardianEntity.BEAM_LENGTH, 5,
                    0xFFF6D8, 230, 0);
            pose.popPose();
        }
        pose.popPose();
    }
}
