package com.tercerimpacto.cordura;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.tercerimpacto.Datos;

/** Comida o bebida que devuelve cordura. */
public class RemedioItem extends Item {
    private final int cordura;
    private final int calmaTicks;

    public RemedioItem(Properties propiedades, int cordura, int calmaTicks) {
        super(propiedades);
        this.cordura = cordura;
        this.calmaTicks = calmaTicks;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack pila, Level nivel, LivingEntity quien) {
        if (quien instanceof ServerPlayer jugadora) {
            ServerLevel servidor = (ServerLevel) nivel;
            Cordura.sumar(jugadora, cordura);
            if (calmaTicks > 0) {
                // El té: silencia las voces pero deja el cuerpo pesado.
                jugadora.setData(Datos.CALMA_HASTA, servidor.getGameTime() + calmaTicks);
                jugadora.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 1200, 0));
            } else if (cordura < 10) {
                // El cigarrillo deja humo visible.
                servidor.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        jugadora.getX(), jugadora.getEyeY(), jugadora.getZ(), 8, 0.1, 0.1, 0.1, 0.01);
            }
        }
        return super.finishUsingItem(pila, nivel, quien);
    }
}
