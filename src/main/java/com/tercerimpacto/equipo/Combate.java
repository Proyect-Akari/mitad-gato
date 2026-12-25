package com.tercerimpacto.equipo;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import com.tercerimpacto.enemigo.Enemigo;
import com.tercerimpacto.enemigo.Enemigos;

/** Bonos de cada arma y cuánto atraviesa el Campo A.T. (de 0 a 1). */
public final class Combate {
    public static float penetracion(ItemStack arma) {
        if (arma.is(Equipo.LANZA.get())) return 0.75F;
        if (arma.is(Equipo.CUCHILLO_2.get())) return CuchilloItem.carga(arma) > 0 ? 0.65F : 0;
        if (arma.is(Enemigos.CUCHILLO.get())) return CuchilloItem.carga(arma) > 0 ? 0.5F : 0;
        if (arma.is(Equipo.CARABINA.get())) return 0.6F;
        if (arma.is(Equipo.PISTOLA.get()) || arma.is(Equipo.CORTADOR.get())) return 0.1F;
        return 0;
    }

    /** Daño de un golpe cuerpo a cuerpo tras los bonos; gasta energía si corresponde. */
    public static float golpe(ServerPlayer j, LivingEntity blanco, float cantidad) {
        ItemStack arma = j.getMainHandItem();
        ServerLevel nivel = (ServerLevel) j.level();
        if (arma.getItem() instanceof CuchilloItem && CuchilloItem.carga(arma) > 0) {
            if (!j.isCreative()) arma.set(Equipo.CARGA.get(), CuchilloItem.carga(arma) - 1);
            nivel.sendParticles(ParticleTypes.ELECTRIC_SPARK, blanco.getX(), blanco.getY(0.6), blanco.getZ(), 10, 0.3, 0.3, 0.3, 0.1);
            return cantidad + 2;
        }
        // Por la espalda, el escalpelo vale el doble.
        if (arma.is(Equipo.ESCALPELO.get())
                && blanco.getLookAngle().multiply(1, 0, 1).normalize()
                        .dot(j.position().subtract(blanco.position()).multiply(1, 0, 1).normalize()) < -0.4) {
            nivel.sendParticles(ParticleTypes.CRIT, blanco.getX(), blanco.getY(0.6), blanco.getZ(), 12, 0.2, 0.3, 0.2, 0.2);
            return cantidad * 2;
        }
        return cantidad;
    }

    /** Criaturas sin Campo A.T.; las que lo tienen lo calculan en Enemigo. */
    public static void dano(LivingIncomingDamageEvent e) {
        if (e.getSource().getDirectEntity() instanceof ServerPlayer j && !(e.getEntity() instanceof Enemigo)) {
            e.setAmount(golpe(j, e.getEntity(), e.getAmount()));
        }
    }

    private Combate() { }
}
