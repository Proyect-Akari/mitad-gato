package com.tercerimpacto.enemigo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import com.tercerimpacto.cordura.Cordura;

/** Dron de anomalía: anillo que drena cordura y ciega los Pilares Anti-L. */
public class Dron extends Volador {
    private int cerca;

    public Dron(EntityType<? extends Monster> tipo, Level nivel) {
        super(tipo, nivel);
    }

    @Override
    protected void combatir(ServerLevel nivel, Player p) {
        double a = (reloj + getId() * 53) * 0.03;
        volar(p.position().add(Math.cos(a) * 5, 3.5, Math.sin(a) * 5), 0.25);
        cerca = distanceToSqr(p) < 100 ? cerca + 1 : 0;
        // Tras 3 segundos cerca empieza a drenar: 1 punto cada 2 segundos.
        if (cerca > 60 && cerca % 40 == 0 && p instanceof ServerPlayer j) {
            Cordura.sumar(j, -1);
            sonar(SoundEvents.BEACON_AMBIENT, 2.0F, 1.9F);
            particulas(nivel, ROJO, 20, 1);
        }
        carga(cerca > 60 ? 1 : 0);
    }
}
