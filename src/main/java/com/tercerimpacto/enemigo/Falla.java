package com.tercerimpacto.enemigo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Fallas del Infinito que caminan: Errante de Núcleo y Rastrero de Túnel. */
public class Falla extends Enemigo {
    public Falla(EntityType<? extends Monster> tipo, Level nivel) {
        super(tipo, nivel);
    }

    private boolean rastrero() {
        return getType() == Enemigos.RASTRERO.get();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.45F));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // El rastrero espera inmóvil en la oscuridad hasta que alguien se acerca.
        if (!level().isClientSide() && rastrero() && getTarget() != null && distanceToSqr(getTarget()) > 144
                && getLastHurtByMob() == null) {
            setTarget(null);
            getNavigation().stop();
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel nivel, Entity objetivo) {
        boolean dio = super.doHurtTarget(nivel, objetivo);
        if (dio && rastrero() && objetivo instanceof LivingEntity v) {
            v.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
        }
        return dio;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }
}
