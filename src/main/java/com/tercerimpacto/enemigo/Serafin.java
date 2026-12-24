package com.tercerimpacto.enemigo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Resto Alado: planea en lo alto y cae en picado. */
public class Serafin extends Volador {
    public Serafin(EntityType<? extends Monster> tipo, Level nivel) {
        super(tipo, nivel);
    }

    @Override
    protected void combatir(ServerLevel nivel, Player p) {
        int fase = (reloj + getId() * 23) % 160;
        if (fase < 110) {
            double a = (reloj + getId() * 37) * 0.05;
            volar(p.position().add(Math.cos(a) * 8, 9, Math.sin(a) * 8), 0.45);
            carga(0);
        } else if (fase < 130) {
            if (fase == 110) sonar(SoundEvents.PHANTOM_SWOOP, 2.0F, 1.4F);
            volar(position(), 0);
            carga(fase - 109);
        } else {
            volar(p.getEyePosition(), 0.9);
            if (distanceToSqr(p) < 3) doHurtTarget(nivel, p);
        }
    }
}
