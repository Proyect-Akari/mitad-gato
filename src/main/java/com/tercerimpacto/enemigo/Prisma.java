package com.tercerimpacto.enemigo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Octaedro flotante: carga un rayo durante 5 segundos; cualquier muro lo detiene. */
public class Prisma extends Angel {
    private static final int PAUSA = 100, CARGA = 100;
    private Vec3 blanco;

    public Prisma(EntityType<? extends Monster> tipo, Level nivel) {
        super(tipo, nivel);
    }

    @Override
    protected float campoMaximo() {
        return 60;
    }

    private Vec3 centro() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    @Override
    protected void combatir(ServerLevel nivel, Player p) {
        int fase = reloj % (PAUSA + CARGA);
        if (fase < PAUSA) {
            Vec3 lejos = position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(18);
            volar(p.position().add(lejos.x, 9, lejos.z), 0.08);
            if (fase % 30 == 0) sonar(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.5F, 0.7F);
            carga(0);
            return;
        }
        int t = fase - PAUSA;
        volar(position(), 0);
        carga(t + 1);
        // Los primeros 4 segundos sigue al objetivo; el último, la mira queda fija.
        if (t < CARGA - 20 || blanco == null) blanco = p.getEyePosition().add(0, -0.4, 0);
        if (t % 10 == 0) {
            sonar(SoundEvents.NOTE_BLOCK_CHIME.value(), 3.0F, 0.6F + t / 80.0F);
            aviso(p, t < CARGA - 20 ? "rayo" : "rayo_ya");
        }
        if (t % 3 == 0) {
            linea(nivel, centro(), blanco, t < CARGA - 20 ? ROJO : AMBAR, 1.5);
            particulas(nivel, AMBAR, 6, 1.5);
        }
        if (t == CARGA - 1) disparar(nivel, p);
    }

    private void disparar(ServerLevel nivel, Player p) {
        Vec3 origen = centro(), dir = blanco.subtract(origen).normalize();
        Vec3 fin = origen.add(dir.scale(48));
        var choque = nivel.clip(new net.minecraft.world.level.ClipContext(origen, fin,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        fin = choque.getLocation();
        linea(nivel, origen, fin, net.minecraft.core.particles.ParticleTypes.END_ROD, 0.4);
        sonar(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 1.3F);
        for (Player j : nivel.players()) {
            Vec3 c = j.getBoundingBox().getCenter();
            double a = Math.clamp(c.subtract(origen).dot(dir), 0, fin.distanceTo(origen));
            if (c.distanceTo(origen.add(dir.scale(a))) < 1.2 && aLaVista(origen, c)) {
                j.hurtServer(nivel, nivel.damageSources().indirectMagic(this, this), 14);
            }
        }
    }

    private void linea(ServerLevel nivel, Vec3 a, Vec3 b, net.minecraft.core.particles.ParticleOptions tipo, double paso) {
        Vec3 d = b.subtract(a);
        double largo = d.length();
        for (double s = 1.5; s < largo; s += paso) {
            Vec3 q = a.add(d.scale(s / largo));
            nivel.sendParticles(tipo, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
    }
}
