package com.tercerimpacto.campo;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Datos;
import com.tercerimpacto.Ropa;
import com.tercerimpacto.TercerImpacto;

/** Contaminación: sube en el Páramo y baja cerca de un Pilar Anti-L. */
public final class CampoL {
    public static final ResourceKey<DamageType> DANO =
            ResourceKey.create(Registries.DAMAGE_TYPE, TercerImpacto.id("campo_l"));
    private static final TagKey<Biome> CONTAMINADO =
            TagKey.create(Registries.BIOME, TercerImpacto.id("contaminado"));

    public static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer jugadora)) return;
        if (jugadora.tickCount % 20 != 0 || jugadora.isCreative() || jugadora.isSpectator()) return;

        ServerLevel nivel = (ServerLevel) jugadora.level();
        boolean contaminado = nivel.getBiome(jugadora.blockPosition()).is(CONTAMINADO)
                && !Ropa.trajeCompleto(jugadora)
                && !CampoLData.de(nivel).purificado(jugadora.blockPosition(), nivel.getGameTime());

        int antes = jugadora.getData(Datos.EXPOSICION);
        int ahora = sumar(jugadora, contaminado ? 1 : -5);
        if (ahora == 0 && antes == 0) return;

        jugadora.displayClientMessage(Component.translatable("mensaje.tercerimpacto.exposicion", ahora), true);
        if (ahora >= 60) {
            jugadora.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 0, true, false, true));
            jugadora.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false, true));
        }
        if (ahora >= 100) {
            danar(jugadora, 1.0F);
        }
    }

    public static int sumar(ServerPlayer jugadora, int cantidad) {
        int nuevo = Math.clamp(jugadora.getData(Datos.EXPOSICION) + cantidad, 0, 100);
        jugadora.setData(Datos.EXPOSICION, nuevo);
        return nuevo;
    }

    public static void danar(ServerPlayer jugadora, float cantidad) {
        ServerLevel nivel = (ServerLevel) jugadora.level();
        jugadora.hurtServer(nivel, nivel.damageSources().source(DANO), cantidad);
    }

    private CampoL() { }
}
