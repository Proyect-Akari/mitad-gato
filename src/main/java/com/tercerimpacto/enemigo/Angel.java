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
