package com.tercerimpacto.progreso;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.tercerimpacto.campo.CampoL;
import com.tercerimpacto.cordura.Cordura;

/** Una solución bebible: cada una hace algo distinto. */
public class SolucionItem extends Item {
    private final String id;

    public SolucionItem(Properties propiedades, String id) {
        super(propiedades);
        this.id = id;
    }

    private static void efecto(ServerPlayer j, Holder<MobEffect> e, int segundos, int nivel) {
        j.addEffect(new MobEffectInstance(e, segundos * 20, nivel));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack pila, Level nivel, LivingEntity quien) {
        if (quien instanceof ServerPlayer j) {
            switch (id) {
                case "solucion_anti_l" -> CampoL.sumar(j, -60);
                case "calmante" -> Cordura.sumar(j, 35);
                case "suero_regenerativo" -> efecto(j, MobEffects.REGENERATION, 20, 1);
                case "estimulante_felino" -> {
                    efecto(j, MobEffects.SPEED, 180, 1);
                    efecto(j, MobEffects.JUMP_BOOST, 180, 1);
                }
                case "gotas_nocturnas" -> efecto(j, MobEffects.NIGHT_VISION, 300, 0);
                case "coagulante" -> efecto(j, MobEffects.RESISTANCE, 180, 0);
                case "gel_ignifugo" -> efecto(j, MobEffects.FIRE_RESISTANCE, 300, 0);
                case "lcl_purificado" -> {
                    efecto(j, MobEffects.WATER_BREATHING, 300, 0);
                    j.heal(8);
                }
                case "tonico_de_fuerza" -> efecto(j, MobEffects.STRENGTH, 180, 0);
                case "antidoto" -> {
                    j.removeEffect(MobEffects.POISON);
                    j.removeEffect(MobEffects.WITHER);
                    j.removeEffect(MobEffects.DARKNESS);
                    j.removeEffect(MobEffects.HUNGER);
                    j.removeEffect(MobEffects.WEAKNESS);
                    j.removeEffect(MobEffects.SLOWNESS);
                }
                case "suero_barrera" -> efecto(j, MobEffects.ABSORPTION, 300, 1);
                case "gotas_de_pluma" -> efecto(j, MobEffects.SLOW_FALLING, 300, 0);
                case "disruptor_at" -> Progreso.poner(j, "disruptor", Progreso.segundos(j) + 90);
                case "suero_de_sincronia" -> Progreso.poner(j, "sincro", Math.min(100, Progreso.ver(j, "sincro") + 3));
                default -> { }
            }
        }
        return super.finishUsingItem(pila, nivel, quien);
    }
}
