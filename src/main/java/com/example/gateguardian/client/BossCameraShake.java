package com.example.gateguardian.client;

import com.example.gateguardian.GateGuardianEntity;

import java.util.List;

/** Scuote la telecamera durante gli attacchi pesanti del boss. */
public final class BossCameraShake {
    private BossCameraShake() { }

    public static float roll(float playerX, float playerY, float playerZ,
                             float partial, List<GateGuardianEntity> guardians) {
        float amount = 0F;
        for (GateGuardianEntity guardian : guardians) {
            if (guardian.distanceToSqr(playerX, playerY, playerZ) > 1600) continue;
            float fade = 1F - Mth2.clamp((float) Math.sqrt(
                    guardian.distanceToSqr(playerX, playerY, playerZ)) / 40F, 0F, 1F);
            float time = guardian.attackTime + partial;
            switch (guardian.getAttack()) {
                case GateGuardianEntity.DASH -> {
                    if (time >= 20 && time < 34) amount = Math.max(amount, 5F);
                }
                case GateGuardianEntity.JUDGEMENT -> {
                    if (time >= GateGuardianEntity.BEAM_START
                            && time < GateGuardianEntity.BEAM_END) {
                        amount = Math.max(amount, 2F);
                    }
                }
                case GateGuardianEntity.NOVA -> {
                    if (time >= GateGuardianEntity.RING_STARTS[0]
                            && time < GateGuardianEntity.RING_STARTS[2] + 20) {
                        amount = Math.max(amount, 4F);
                    }
                }
                case GateGuardianEntity.TRANSITION -> {
                    if (time >= 48 && time < 56) amount = Math.max(amount, 8F);
                }
                default -> { }
            }
            if (guardian.deathTime >= GateGuardianEntity.DEATH_DURATION) {
                amount = Math.max(amount, 8F);
            }
            amount *= fade;
        }
        if (amount <= 0F) return 0F;
        float t = (float) (System.currentTimeMillis() % 100000L) * 0.06F + partial;
        return (float) Math.sin(t) * amount * 0.25F;
    }

    /** Piccola classe interna per non importare Mth solo per clamp. */
    private static final class Mth2 {
        static float clamp(float value, float min, float max) {
            return value < min ? min : Math.min(value, max);
        }
    }
}
