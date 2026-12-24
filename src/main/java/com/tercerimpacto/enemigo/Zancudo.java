package com.tercerimpacto.enemigo;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Zancudo blindado: su pisotón se avisa y deja el núcleo expuesto. */
public class Zancudo extends Enemigo {
    private final ServerBossEvent barra;
    private int reloj;

    public Zancudo(EntityType<? extends Monster> tipo, Level nivel) {
        super(tipo, nivel);
        barra = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        setPersistenceRequired();
        xpReward = 100;
    }

    @Override
    protected float campoMaximo() {
        return 60;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    /** Blindado, salvo mientras prepara el pisotón. */
    @Override
    protected float vulnerabilidad() {
        return carga() > 0 ? 2.0F : 0.5F;
    }

    @Override
    protected void customServerAiStep(ServerLevel nivel) {
        super.customServerAiStep(nivel);
        barra.setProgress(getHealth() / getMaxHealth());
        barra.setName(campo() > 0 ? Component.empty().append(getDisplayName()).append(" · Campo A.T.") : getDisplayName());
        var objetivo = getTarget();
        if (objetivo == null) {
            carga(0);
            return;
        }
        int fase = ++reloj % 140;
        if (fase < 100) return;
        getNavigation().stop();
        carga(fase - 99);
        if (fase == 100) {
            sonar(SoundEvents.RAVAGER_ROAR, 3.0F, 0.6F);
            if (objetivo instanceof Player p) p.displayClientMessage(Component.translatable("aviso.tercerimpacto.pisoton"), true);
        }
        if (fase % 4 == 0) {
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20;
                nivel.sendParticles(ROJO, getX() + Math.cos(a) * 7, getY() + 0.2, getZ() + Math.sin(a) * 7, 1, 0, 0, 0, 0);
            }
        }
        if (fase == 139) {
            sonar(SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.5F);
            nivel.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.3, getZ(), 30, 4, 0.2, 4, 0);
            for (Player p : nivel.players()) {
                // La onda va a ras de suelo: saltar o alejarse la evita.
                if (distanceToSqr(p) < 49 && p.onGround()) {
                    p.hurtServer(nivel, nivel.damageSources().mobAttack(this), 12);
                    p.push(0, 0.5, 0);
                    p.hurtMarked = true;
                }
            }
            carga(0);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer j) {
        super.startSeenByPlayer(j);
        barra.addPlayer(j);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer j) {
        super.stopSeenByPlayer(j);
        barra.removePlayer(j);
    }

    @Override
    protected ItemStack botin() {
        return new ItemStack(Enemigos.NUCLEO.get());
    }

    public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder atributos() {
        return base(120, 0.24, 10).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 1.5);
    }
}
