package com.tercerimpacto.enemigo;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Orbe orbital: marca el suelo, suelta una onda de choque y de vez en cuando baja. */
public class Orbe extends Angel {
    private static final double RADIO = 6;
    private Vec3 marca;

    public Orbe(EntityType<? extends Monster> tipo, Level nivel) {
        super(tipo, nivel);
    }

    @Override
    protected float campoMaximo() {
        return 50;
    }

    @Override
    protected void combatir(ServerLevel nivel, Player p) {
        int fase = reloj % 120, ciclo = (reloj / 120) % 4;
        if (ciclo == 3) {
            // Baja a cargar energía: es la ventana para golpearlo cuerpo a cuerpo.
            volar(p.position().add(4, 1.5, 4), 0.3);
            carga(0);
            if (fase == 0) {
                sonar(SoundEvents.BEACON_DEACTIVATE, 3.0F, 0.6F);
                aviso(p, "orbe_baja");
            }
            return;
        }
        volar(p.position().add(0, 26, 0), 0.25);
        if (fase == 20) {
            int y = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ());
            marca = new Vec3(p.getX(), Math.min(y, p.getY()), p.getZ());
            sonar(SoundEvents.ELDER_GUARDIAN_CURSE, 1.0F, 0.6F);
            aviso(p, "marca");
        }
        if (marca == null) return;
        if (fase >= 20 && fase < 90) {
            carga(fase - 19);
            if (fase % 4 == 0) {
                double r = RADIO * Math.min(1, (fase - 20) / 30.0);
                for (int i = 0; i < 36; i++) {
                    double a = i * Math.PI / 18;
                    nivel.sendParticles(ROJO, marca.x + Math.cos(a) * r, marca.y + 0.2, marca.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
                nivel.sendParticles(ROJO, marca.x, marca.y + 0.2, marca.z, 12, 1.5, 0, 1.5, 0);
            }
        } else if (fase == 90) {
            nivel.sendParticles(ParticleTypes.EXPLOSION, marca.x, marca.y + 0.5, marca.z, 24, 3, 0.5, 3, 0);
            nivel.playSound(null, marca.x, marca.y, marca.z, SoundEvents.GENERIC_EXPLODE.value(),
                    net.minecraft.sounds.SoundSource.HOSTILE, 4.0F, 0.6F);
            for (Player j : nivel.players()) {
                if (j.position().distanceTo(marca) < RADIO && aLaVista(marca.add(0, 1, 0), j.getEyePosition())) {
                    j.hurtServer(nivel, nivel.damageSources().indirectMagic(this, this), 12);
                    j.push(0, 0.6, 0);
                    j.hurtMarked = true;
                }
            }
            carga(0);
            marca = null;
        }
    }
}
