package com.example.gateguardian;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class GateGuardianEntity extends Monster {
    public static final int NONE = 0;
    public static final int SWEEP = 1;
    public static final int FIRE_WAVE = 2;
    public static final int DASH = 3;
    public static final int PILLARS = 4;
    public static final int JUDGEMENT = 5;
    public static final int NOVA = 6;
    public static final int TRANSITION = 7;

    // Valori condivisi con il rendering
    public static final int BEAM_START = 40;
    public static final int BEAM_END = 130;
    public static final float BEAM_LENGTH = 24F;
    public static final int[] RING_STARTS = {50, 62, 74};
    public static final float RING_SPEED = 0.7F;
    public static final float RING_MAX = 24F;
    public static final int DEATH_DURATION = 100;

    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(GateGuardianEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK =
            SynchedEntityData.defineId(GateGuardianEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.gateguardian.gate_guardian"),
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_12);

    public int attackTime;
    private int cooldown = 40;
    private int lastAttack = NONE;
    private int nextPhase = 1;
    private boolean introDone;
    private float lockedYaw;
    private Vec3 dashDirection = Vec3.ZERO;

    public GateGuardianEntity(EntityType<? extends GateGuardianEntity> type, Level level) {
        super(type, level);
        this.xpReward = 500;
        this.setMaxUpStep(1.5F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 600)
                .add(Attributes.ATTACK_DAMAGE, 14)
                .add(Attributes.ARMOR, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void registerGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2,
                new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 1);
        this.entityData.define(DATA_ATTACK, NONE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ATTACK.equals(key)) this.attackTime = 0;
    }

    public int getPhase() { return this.entityData.get(DATA_PHASE); }
    public int getAttack() { return this.entityData.get(DATA_ATTACK); }

    private void setAttack(int attack) {
        this.entityData.set(DATA_ATTACK, attack);
        this.attackTime = 0;
    }

    private void setPhase(int phase) {
        this.entityData.set(DATA_PHASE, phase);
        this.setNoGravity(phase >= 2);
        this.bossEvent.setColor(phase == 3
                ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
        this.bossEvent.setDarkenScreen(phase == 3);
    }

    public int phaseColor() {
        return switch (getPhase()) {
            case 2 -> 0xFF9A3C;
            case 3 -> 0xFF4526;
            default -> 0xFFD27A;
        };
    }

    public static double beamAngle(float time, int index) {
        return Math.toRadians(time * 0.9F + index * 90F);
    }

    // ---------------------------------------------------------------- TICK

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        if (getAttack() != NONE) attackTime++;
        for (int i = 0; i <= getPhase(); i++) {
            level().addParticle(
                    getPhase() == 3 ? ParticleTypes.FLAME : ParticleTypes.END_ROD,
                    getRandomX(1.6), getY() + random.nextDouble() * 5.5, getRandomZ(1.6),
                    0, 0.03, 0);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        float hp = getHealth() / getMaxHealth();
        bossEvent.setProgress(hp);

        if (getAttack() != TRANSITION) {
            int wanted = hp > 0.66F ? 1 : hp > 0.33F ? 2 : 3;
            if (wanted > getPhase()) {
                nextPhase = getPhase() + 1;
                setAttack(TRANSITION);
            }
        }

        LivingEntity target = getTarget();
        if (getAttack() != NONE) {
            attackTime++;
            tickAttack(target);
            return;
        }
        if (target == null || !target.isAlive()) {
            if (getPhase() >= 2) setDeltaMovement(getDeltaMovement().scale(0.8));
            return;
        }
        if (!introDone) {
            introDone = true;
            title("SCP-001", "Il Guardiano del Cancello", ChatFormatting.GOLD);
            sound(SoundEvents.BELL_RESONATE, 0.6F);
        }
        moveAround(target);

        // In fase 3 il cielo colpisce anche tra un attacco e l'altro
        if (getPhase() == 3 && tickCount % 25 == 0) {
            spawnPillar(target.getX() + random.nextGaussian() * 5,
                    target.getZ() + random.nextGaussian() * 5, target.getY(), 25, 2F, 8F);
        }
        if (--cooldown <= 0) chooseAttack(target);
    }

    private void moveAround(LivingEntity target) {
        face(target, 12F);
        if (getPhase() == 1) {
            if (distanceTo(target) > 4F) {
                if (tickCount % 5 == 0) getNavigation().moveTo(target, 1.1);
            } else {
                getNavigation().stop();
            }
            return;
        }
        getNavigation().stop();
        double angle = tickCount * 0.03;
        Vec3 goal = target.position().add(Math.cos(angle) * 5, 1.5, Math.sin(angle) * 5);
        Vec3 velocity = goal.subtract(position()).scale(0.08);
        if (velocity.length() > 0.38) velocity = velocity.normalize().scale(0.38);
        setDeltaMovement(getDeltaMovement().lerp(velocity, 0.2));
    }

    private void chooseAttack(LivingEntity target) {
        List<Integer> options = new ArrayList<>();
        options.add(FIRE_WAVE);
        if (distanceTo(target) < 8F) {
            options.add(SWEEP);
            options.add(SWEEP);
        }
        if (getPhase() >= 2) {
            options.add(DASH);
            options.add(PILLARS);
        }
        if (getPhase() == 3) {
            options.add(JUDGEMENT);
            options.add(NOVA);
        }
        if (options.stream().anyMatch(a -> a != lastAttack)) {
            options.removeIf(a -> a == lastAttack);
        }
        lastAttack = options.get(random.nextInt(options.size()));
        getNavigation().stop();
        setAttack(lastAttack);
    }

    private void finishAttack() {
        setAttack(NONE);
        cooldown = getPhase() == 1 ? 40 : getPhase() == 2 ? 28 : 18;
    }

    // ------------------------------------------------------------- ATTACCHI

    private void tickAttack(LivingEntity target) {
        if (getPhase() >= 2 && getAttack() != DASH) {
            setDeltaMovement(getDeltaMovement().scale(0.8));
        }
        switch (getAttack()) {
            case SWEEP -> tickSweep(target);
            case FIRE_WAVE -> tickFireWave(target);
            case DASH -> tickDash(target);
            case PILLARS -> tickPillars(target);
            case JUDGEMENT -> tickJudgement();
            case NOVA -> tickNova();
            case TRANSITION -> tickTransition();
            default -> finishAttack();
        }
    }

    private void tickSweep(LivingEntity target) {
        if (attackTime == 1) sound(SoundEvents.BLAZE_SHOOT, 0.5F);
        if (target != null && attackTime < 12) {
            face(target, 15F);
            if (distanceTo(target) > 4F) {
                Vec3 push = target.position().subtract(position()).normalize().scale(0.25);
                setDeltaMovement(push.x, getDeltaMovement().y, push.z);
            }
        }
        if (attackTime == 14 || (getPhase() >= 2 && attackTime == 24)) sweepHit();
        if (attackTime >= 34) finishAttack();
    }

    private void sweepHit() {
        Vec3 forward = Vec3.directionFromRotation(0, getYRot());
        sound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F);
        sound(SoundEvents.FIRECHARGE_USE, 0.7F);
        for (int deg = -70; deg <= 70; deg += 5) {
            Vec3 dir = Vec3.directionFromRotation(0, getYRot() + deg);
            for (double r = 3; r <= 7; r += 1.3) {
                fx(ParticleTypes.FLAME, getX() + dir.x * r, getY() + 1.4,
                        getZ() + dir.z * r, 2, 0.1, 0.2, 0.1, 0.03);
            }
        }
        for (LivingEntity entity : victims(7.5)) {
            Vec3 to = entity.position().subtract(position()).multiply(1, 0, 1);
            boolean inside = to.length() < 7.5 && Math.abs(entity.getY() - getY()) < 5;
            if (inside && (to.length() < 1.5 || to.normalize().dot(forward) > 0.34)) {
                damage(entity, (float) getAttributeValue(Attributes.ATTACK_DAMAGE), 4);
                entity.knockback(1.2, getX() - entity.getX(), getZ() - entity.getZ());
            }
        }
    }

    private void tickFireWave(LivingEntity target) {
        if (target != null && attackTime < 16) face(target, 15F);
        if (attackTime == 1) sound(SoundEvents.BEACON_ACTIVATE, 0.6F);
        if (attackTime == 16) lockedYaw = getYRot();
        if (attackTime == 20) {
            sound(SoundEvents.GENERIC_EXPLODE, 0.6F);
            fx(ParticleTypes.LAVA, getX(), getY() + 0.3, getZ(), 40, 1.5, 0.2, 1.5, 0.1);
        }
        if (attackTime >= 20 && attackTime <= 44 && attackTime % 2 == 0) {
            double distance = 3 + (attackTime - 20) * 0.8;
            int lines = getPhase() == 1 ? 3 : getPhase() == 2 ? 5 : 8;
            for (int i = 0; i < lines; i++) {
                float yaw = getPhase() == 3 ? lockedYaw + i * 45F
                        : lockedYaw + (i - (lines - 1) / 2F) * 25F;
                Vec3 dir = Vec3.directionFromRotation(0, yaw);
                spawnPillar(getX() + dir.x * distance, getZ() + dir.z * distance,
                        getY(), 8, 1.1F, 9F);
            }
        }
        if (attackTime >= 56) finishAttack();
    }

    private void tickDash(LivingEntity target) {
        if (attackTime == 1) sound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.5F);
        if (attackTime <= 14) {
            setDeltaMovement(getDeltaMovement().scale(0.6));
            if (target != null) {
                face(target, 25F);
                dashDirection = target.position().subtract(position()).normalize();
            }
        }
        if (attackTime >= 6 && attackTime < 20) {
            for (int i = 0; i < 20; i++) {
                Vec3 p = position().add(dashDirection.scale(i));
                fx(ParticleTypes.END_ROD, p.x, p.y + 1, p.z, 1, 0.1, 0.1, 0.1, 0);
            }
        }
        if (attackTime == 20) sound(SoundEvents.TRIDENT_THUNDER, 1.2F);
        if (attackTime >= 20 && attackTime < 33) {
            setDeltaMovement(dashDirection.scale(1.4));
            fx(ParticleTypes.FLAME, getX(), getY() + 2, getZ(), 25, 0.7, 1.5, 0.7, 0.05);
            for (LivingEntity entity : victims(1.5)) {
                damage(entity, 16F, 5);
                entity.knockback(1.5, -dashDirection.x, -dashDirection.z);
            }
        }
        if (attackTime >= 33) setDeltaMovement(getDeltaMovement().scale(0.5));
        if (attackTime >= 45) finishAttack();
    }

    private void tickPillars(LivingEntity target) {
        if (target != null) face(target, 8F);
        if (attackTime == 1) sound(SoundEvents.BELL_RESONATE, 0.8F);
        if (attackTime >= 15 && attackTime <= 71 && attackTime % 8 == 0) {
            for (Player player : level().players()) {
                if (player.isAlive() && !player.isCreative() && !player.isSpectator()
                        && distanceTo(player) < 40F) {
                    spawnPillar(player.getX(), player.getZ(), player.getY(), 24, 2.5F, 12F);
                }
            }
            for (int i = 0; i < getPhase() * 2; i++) {
                spawnPillar(getX() + (random.nextDouble() - 0.5) * 32,
                        getZ() + (random.nextDouble() - 0.5) * 32, getY(), 24, 2.5F, 12F);
            }
        }
        if (attackTime >= 90) finishAttack();
    }

    private void tickJudgement() {
        descend();
        if (attackTime == 1) {
            title("GIUDIZIO", "Muoviti con la luce", ChatFormatting.RED);
            sound(SoundEvents.BEACON_POWER_SELECT, 0.5F);
        }
        if (attackTime == BEAM_START) sound(SoundEvents.WARDEN_SONIC_BOOM, 0.7F);
        if (attackTime >= BEAM_START && attackTime < BEAM_END) {
            if (attackTime % 15 == 0) sound(SoundEvents.BLAZE_SHOOT, 0.4F);
            for (LivingEntity entity : victims(BEAM_LENGTH)) {
                double dx = entity.getX() - getX();
                double dz = entity.getZ() - getZ();
                double dy = entity.getY() - getY();
                if (dy < -3 || dy > 5) continue;
                for (int i = 0; i < 4; i++) {
                    double a = beamAngle(attackTime, i);
                    double along = dx * Math.cos(a) + dz * Math.sin(a);
                    double side = Math.abs(-dx * Math.sin(a) + dz * Math.cos(a));
                    if (along > 0.5 && along < BEAM_LENGTH && side < 0.7) {
                        damage(entity, 12F, 4);
                        break;
                    }
                }
            }
        }
        if (attackTime >= 145) finishAttack();
    }

    private void tickNova() {
        descend();
        if (attackTime == 1) sound(SoundEvents.WARDEN_SONIC_CHARGE, 0.5F);
        if (attackTime < RING_STARTS[0]) {
            double radius = 8 * (1 - attackTime / 50.0) + 1;
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + attackTime * 0.15;
                fx(ParticleTypes.SOUL_FIRE_FLAME, getX() + Math.cos(a) * radius, getY() + 2,
                        getZ() + Math.sin(a) * radius, 1, 0, 0, 0, 0);
            }
            for (LivingEntity entity : victims(18)) {
                if (!(entity instanceof Player player) || player.isCreative()
                        || player.isSpectator()) continue;
                Vec3 pull = position().subtract(entity.position()).multiply(1, 0, 1);
                if (pull.length() > 4) {
                    pull = pull.normalize().scale(0.035);
                    entity.push(pull.x, 0, pull.z);
                    entity.hurtMarked = true;
                }
            }
        }
        for (int start : RING_STARTS) {
            if (attackTime == start) {
                sound(SoundEvents.GENERIC_EXPLODE, 0.5F);
                fx(ParticleTypes.EXPLOSION, getX(), getY() + 1, getZ(), 8, 1.5, 0.5, 1.5, 0);
            }
            float radius = (attackTime - start) * RING_SPEED;
            if (attackTime < start || radius > RING_MAX) continue;
            for (LivingEntity entity : victims(RING_MAX)) {
                double dx = entity.getX() - getX();
                double dz = entity.getZ() - getZ();
                double height = entity.getY() - getY();
                if (Math.abs(Math.sqrt(dx * dx + dz * dz) - radius) < 0.8
                        && height < 0.8 && height > -3) {
                    damage(entity, 15F, 3);
                }
            }
        }
        if (attackTime >= 112) finishAttack();
    }

    private void tickTransition() {
        getNavigation().stop();
        if (attackTime == 1) {
            sound(SoundEvents.WITHER_SPAWN, 0.6F);
            if (nextPhase == 2) title("FASE II", "L'Ascensione", ChatFormatting.GOLD);
            else title("FASE III", "Il Giudizio Finale", ChatFormatting.DARK_RED);
        }
        if (attackTime < 50) {
            double radius = 4 - attackTime * 0.05;
            for (int i = 0; i < 6; i++) {
                double a = attackTime * 0.35 + i * Math.PI / 3;
                fx(ParticleTypes.FLAME, getX() + Math.cos(a) * radius,
                        getY() + attackTime * 0.12, getZ() + Math.sin(a) * radius,
                        3, 0.05, 0.05, 0.05, 0.01);
            }
        }
        if (attackTime == 50) {
            setPhase(nextPhase);
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.7F);
            sound(SoundEvents.GENERIC_EXPLODE, 0.4F);
            fx(ParticleTypes.FLASH, getX(), getY() + 3, getZ(), 3, 1, 1, 1, 0);
            fx(ParticleTypes.END_ROD, getX(), getY() + 3, getZ(), 250, 0.5, 1, 0.5, 0.6);
            for (LivingEntity entity : victims(12)) {
                damage(entity, 6F, 2);
                entity.knockback(2.5, getX() - entity.getX(), getZ() - entity.getZ());
            }
        }
        if (attackTime >= 75) finishAttack();
    }

    // --------------------------------------------------------------- UTILITY

    private void descend() {
        setDeltaMovement(0, onGround() ? 0 : -0.3, 0);
    }

    private void face(LivingEntity target, float maxTurn) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        float wanted = (float) Math.toDegrees(Mth.atan2(dz, dx)) - 90F;
        float yaw = Mth.approachDegrees(getYRot(), wanted, maxTurn);
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    private List<LivingEntity> victims(double range) {
        AABB area = getBoundingBox().inflate(range);
        return level().getEntitiesOfClass(LivingEntity.class, area,
                e -> e != this && e.isAlive() && !(e instanceof GateGuardianEntity));
    }

    private void damage(LivingEntity entity, float amount, int fireSeconds) {
        if (entity.hurt(damageSources().mobAttack(this), amount)) {
            entity.setSecondsOnFire(fireSeconds);
        }
    }

    private void spawnPillar(double x, double z, double y, int delay, float radius, float dmg) {
        HolyPillarEntity.spawn(level(), this, x, groundY(x, y, z), z, delay, radius, dmg);
    }

    private double groundY(double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(
                Mth.floor(x), Mth.floor(y) + 3, Mth.floor(z));
        for (int i = 0; i < 18; i++) {
            if (!level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()) {
                return pos.getY() + 1;
            }
            pos.move(0, -1, 0);
        }
        return y;
    }

    private void fx(ParticleOptions particle, double x, double y, double z,
                    int count, double dx, double dy, double dz, double speed) {
        if (level() instanceof ServerLevel server) {
            for (ServerPlayer player : server.players()) {
                server.sendParticles(player, particle, true,
                        x, y, z, count, dx, dy, dz, speed);
            }
        }
    }

    private void sound(SoundEvent sound, float pitch) {
        level().playSound(null, blockPosition(), sound, getSoundSource(), 4F, pitch);
    }

    private void title(String title, String subtitle, ChatFormatting color) {
        if (!(level() instanceof ServerLevel server)) return;
        for (ServerPlayer player : server.players()) {
            if (distanceTo(player) > 64F) continue;
            player.connection.send(new ClientboundSetTitlesAnimationPacket(8, 40, 15));
            player.connection.send(new ClientboundSetSubtitleTextPacket(
                    Component.literal(subtitle).withStyle(ChatFormatting.WHITE)));
            player.connection.send(new ClientboundSetTitleTextPacket(
                    Component.literal(title).withStyle(color, ChatFormatting.BOLD)));
        }
    }

    // ---------------------------------------------------------- DANNO E MORTE

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (getAttack() == TRANSITION || source.getEntity() == this) return false;
        // Il limite impedisce di saltare una fase con un solo colpo
        return super.hurt(source, Math.min(amount, 40F));
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        setDeltaMovement(0, 0.04, 0);
        if (level().isClientSide) return;
        bossEvent.setProgress(0);
        if (deathTime == 1) {
            setAttack(NONE);
            title("IL CANCELLO \u00C8 APERTO", "", ChatFormatting.GOLD);
            sound(SoundEvents.BELL_RESONATE, 0.5F);
        }
        if (deathTime % 10 == 0) sound(SoundEvents.BEACON_DEACTIVATE, 0.5F + deathTime / 100F);
        fx(ParticleTypes.END_ROD, getX(), getY() + 3, getZ(),
                4 + deathTime / 6, 0.6, 1.5, 0.6, 0.12);
        if (deathTime >= DEATH_DURATION && !isRemoved()) {
            sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5F);
            fx(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 3, getZ(), 3, 1, 1, 1, 0);
            fx(ParticleTypes.END_ROD, getX(), getY() + 3, getZ(), 400, 0.5, 1, 0.5, 0.8);
            remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(GateGuardianMod.FLAMING_SWORD.get());
    }

    // --------------------------------------------------------- BOSS BAR E NBT

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Phase", getPhase());
        tag.putBoolean("IntroDone", introDone);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Phase")) setPhase(Mth.clamp(tag.getInt("Phase"), 1, 3));
        introDone = tag.getBoolean("IntroDone");
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public boolean canChangeDimensions() { return false; }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) { return false; }

    @Override
    public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(26); }
}
