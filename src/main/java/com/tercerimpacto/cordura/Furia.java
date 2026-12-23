package com.tercerimpacto.cordura;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Datos;
import com.tercerimpacto.TercerImpacto;

/** Cuanto menos cordura, más rápida y fuerte: el instinto toma el control. */
public final class Furia {
    private static final int UMBRAL = 60;

    public static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer jugadora) || jugadora.tickCount % 10 != 0) return;
        int cordura = jugadora.getData(Datos.CORDURA);
        // 0 en el umbral, 1 con la cordura en 10 o menos.
        double f = Math.clamp((UMBRAL - cordura) / 50.0, 0.0, 1.0);
        boolean antes = tiene(jugadora);
        poner(jugadora, Attributes.MOVEMENT_SPEED, "furia_velocidad", 0.40 * f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        poner(jugadora, Attributes.ATTACK_DAMAGE, "furia_fuerza", 6.0 * f, AttributeModifier.Operation.ADD_VALUE);
        poner(jugadora, Attributes.ATTACK_SPEED, "furia_reflejos", 0.25 * f, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (!antes && f > 0) {
            jugadora.displayClientMessage(Component.translatable("mensaje.tercerimpacto.furia"), true);
        }
    }

    private static boolean tiene(ServerPlayer jugadora) {
        AttributeInstance a = jugadora.getAttribute(Attributes.ATTACK_DAMAGE);
        return a != null && a.getModifier(TercerImpacto.id("furia_fuerza")) != null;
    }

    private static void poner(ServerPlayer jugadora, Holder<Attribute> atributo, String nombre, double cantidad,
            AttributeModifier.Operation operacion) {
        AttributeInstance instancia = jugadora.getAttribute(atributo);
        if (instancia == null) return;
        if (cantidad <= 0) instancia.removeModifier(TercerImpacto.id(nombre));
        else instancia.addOrUpdateTransientModifier(new AttributeModifier(TercerImpacto.id(nombre), cantidad, operacion));
    }

    private Furia() { }
}
