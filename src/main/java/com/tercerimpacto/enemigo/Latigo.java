package com.tercerimpacto.enemigo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Látigo aéreo: ágil, a media altura, golpea de cerca tras avisar. */
public class Latigo extends Angel {
    private static final double ALCANCE = 7;
    private Vec3 direccion;

    public Latigo(EntityType<? extends Monster> tipo, Level nivel) {
        super(tipo, nivel);
    }

    @Override
    protected float campoMaximo() {
        return 40;
    }

    @Override
    protected void combatir(ServerLevel nivel, Player p) {
        int fase = reloj % 70;
        if (fase < 40) {
            double a = reloj * 0.07;
            volar(p.position().add(Math.cos(a) * 4.5, 2.2, Math.sin(a) * 4.5), 0.4);
            carga(0);
        } else if (fase < 62) {
            volar(position(), 0);
            carga(fase - 39);
            if (fase == 40) {
                sonar(SoundEvents.BEE_LOOP_AGGRESSIVE, 2.0F, 0.5F);
                aviso(p, "latigo");
            }
            // La dirección se fija a mitad del aviso: se puede esquivar de costado o alejándose.
            if (fase <= 50) direccion = p.getEyePosition().subtract(origen()).normalize();
            trazo(nivel, ROJO, 1.2);
        } else if (fase == 62 && direccion != null) {
            sonar(SoundEvents.TRIDENT_RIPTIDE_1.value(), 2.0F, 1.5F);
            trazo(nivel, AMBAR, 0.25);
            Vec3 c = p.getBoundingBox().getCenter();
            double a = Math.clamp(c.subtract(origen()).dot(direccion), 0, ALCANCE);
            if (c.distanceTo(origen().add(direccion.scale(a))) < 1.6 && aLaVista(origen(), c)) {
                p.hurtServer(nivel, nivel.damageSources().mobAttack(this), 9);
                p.push(-direccion.x * 0.7, 0.25, -direccion.z * 0.7);
                p.hurtMarked = true;
            }
        }
    }

    private Vec3 origen() {
        return position().add(0, getBbHeight() * 0.6, 0);
    }

    private void trazo(ServerLevel nivel, net.minecraft.core.particles.ParticleOptions tipo, double paso) {
        if (direccion == null || reloj % 2 != 0 && paso > 1) return;
        for (double s = 1; s < ALCANCE; s += paso) {
            Vec3 q = origen().add(direccion.scale(s));
            nivel.sendParticles(tipo, q.x, q.y + Math.sin(s * 1.7 + reloj) * 0.2, q.z, 1, 0, 0, 0, 0);
        }
    }
}
