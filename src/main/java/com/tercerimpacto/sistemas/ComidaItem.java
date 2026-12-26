package com.tercerimpacto.sistemas;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Comida del invernadero: sin lavar arrastra trazas de Campo L. */
public class ComidaItem extends Item {
    private final boolean sucia;

    public ComidaItem(Properties propiedades, boolean sucia) {
        super(propiedades);
        this.sucia = sucia;
    }

    public boolean sucia() {
        return sucia;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack pila, Level nivel, LivingEntity quien) {
        ItemStack resto = super.finishUsingItem(pila, nivel, quien);
        if (sucia && quien instanceof ServerPlayer j) {
            j.addEffect(new MobEffectInstance(MobEffects.POISON, 160, 0));
            j.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
            j.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600, 1));
            j.displayClientMessage(Component.literal("§cSabe a metal. Eso había que lavarlo."), false);
        }
        if (!sucia && quien instanceof ServerPlayer j) com.tercerimpacto.progreso.Diario.evento(j, "comer", 1);
        return resto;
    }
}
