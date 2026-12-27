package com.tercerimpacto.enemigo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Ángel volador con barra de jefe. */
public abstract class Angel extends Volador {
    private final ServerBossEvent barra;

    protected Angel(EntityType<? extends Monster> tipo, Level nivel) {
        super(tipo, nivel);
        barra = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        setPersistenceRequired();
        xpReward = 80;
    }

    /** Según dónde pegue: la máscara recibe más; las patas lo frenan. */
    @Override
    public boolean hurtServer(ServerLevel nivel, net.minecraft.world.damagesource.DamageSource fuente, float cantidad) {
        if (fuente.getEntity() instanceof ServerPlayer j && fuente.getDirectEntity() != null) {
            var directo = fuente.getDirectEntity();
            double y = directo == j ? getBoundingBox().inflate(0.3)
                    .clip(j.getEyePosition(), j.getEyePosition().add(j.getLookAngle().scale(8)))
                    .map(v -> v.y).orElse(getY() + getBbHeight() / 2) : directo.getY();
            double alto = (y - getY()) / getBbHeight();
            if (alto > 0.66) {
                cantidad *= 1.4F;
                j.displayClientMessage(Component.literal("§cGolpe a la máscara."), true);
            } else if (alto < 0.33) {
                addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 80, 2));
                j.displayClientMessage(Component.literal("§eLe fallan los apoyos."), true);
            }
        }
        return super.hurtServer(nivel, fuente, cantidad);
    }

    @Override
    protected void customServerAiStep(ServerLevel nivel) {
        super.customServerAiStep(nivel);
        barra.setProgress(getHealth() / getMaxHealth());
        barra.setName(campo() > 0 ? Component.empty().append(getDisplayName()).append(" · Campo A.T.") : getDisplayName());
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

    protected void aviso(Player p, String clave) {
        p.displayClientMessage(Component.translatable("aviso.tercerimpacto." + clave), true);
    }
}
