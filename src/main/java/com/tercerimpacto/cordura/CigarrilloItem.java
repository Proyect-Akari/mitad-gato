package com.tercerimpacto.cordura;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.tercerimpacto.Datos;

/** Se fuma: brasa, humo al exhalar y la cordura vuelve a la normalidad. */
public class CigarrilloItem extends Item {
    public CigarrilloItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public void onUseTick(Level nivel, LivingEntity quien, ItemStack pila, int restante) {
        if (nivel instanceof ServerLevel servidor) {
            Vec3 mira = quien.getLookAngle();
            Vec3 boca = quien.getEyePosition().add(mira.scale(0.35)).add(0, -0.2, 0);
            if (restante % 6 == 0) {
                servidor.sendParticles(ParticleTypes.SMALL_FLAME, boca.x + mira.x * 0.25, boca.y, boca.z + mira.z * 0.25,
                        1, 0.0, 0.0, 0.0, 0.0);
            }
            if (restante % 20 < 6) { // exhalar
                servidor.sendParticles(ParticleTypes.SMOKE, boca.x, boca.y, boca.z, 3, 0.04, 0.04, 0.04, 0.01);
            }
        }
        super.onUseTick(nivel, quien, pila, restante);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack pila, Level nivel, LivingEntity quien) {
        if (quien instanceof ServerPlayer jugadora) {
            jugadora.setData(Datos.ALIVIO, 100);
            Vec3 boca = jugadora.getEyePosition().add(jugadora.getLookAngle().scale(0.5));
            ((ServerLevel) nivel).sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    boca.x, boca.y - 0.2, boca.z, 6, 0.08, 0.05, 0.08, 0.008);
        }
        return super.finishUsingItem(pila, nivel, quien);
    }
}
