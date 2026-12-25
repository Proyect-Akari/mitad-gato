package com.tercerimpacto.campo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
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

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Datos;
import com.tercerimpacto.Ropa;
import com.tercerimpacto.TercerImpacto;

/** Contaminación: sube en el Páramo y baja cerca de un Pilar Anti-L. */
public final class CampoL {
    public static final ResourceKey<DamageType> DANO =
            ResourceKey.create(Registries.DAMAGE_TYPE, TercerImpacto.id("campo_l"));
    private static final TagKey<Biome> CONTAMINADO =
            TagKey.create(Registries.BIOME, TercerImpacto.id("contaminado"));

    private static final ResourceKey<Biome> NUCLEO =
            ResourceKey.create(Registries.BIOME, TercerImpacto.id("nucleo_vitrificado"));
    private static final ResourceKey<Biome> EMBALSE =
            ResourceKey.create(Registries.BIOME, TercerImpacto.id("embalse"));

    private static final java.util.Set<java.util.UUID> CON_TRAJE = new java.util.HashSet<>();

    public static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer jugadora)) return;
        if (jugadora.tickCount % 20 != 0 || jugadora.isCreative() || jugadora.isSpectator()) return;

        ServerLevel nivel = (ServerLevel) jugadora.level();
        BlockPos pos = jugadora.blockPosition();
        var bioma = nivel.getBiome(pos);
        boolean nucleo = bioma.is(NUCLEO);
        // Un dron de anomalía cerca ciega los Pilares Anti-L.
        boolean interferencia = !nivel.getEntitiesOfClass(com.tercerimpacto.enemigo.Dron.class,
                jugadora.getBoundingBox().inflate(16)).isEmpty();
        boolean contaminado = bioma.is(CONTAMINADO)
                && (interferencia || !CampoLData.de(nivel).purificado(pos, nivel.getGameTime()))
                // Bajo tierra, sin cielo, el viento tóxico no llega.
                && !(pos.getY() < 60 && nivel.getBrightness(LightLayer.SKY, pos) == 0)
                // El fondo de la cuenca de drenaje está a resguardo.
                && !(bioma.is(EMBALSE) && pos.getY() < 58
                        && Math.abs(com.tercerimpacto.mundo.Canones.eje(pos.getX(), pos.getZ())) <= 6);
        boolean expuesta = contaminado && !Ropa.trajeCompleto(jugadora) && !usarFiltro(jugadora, nivel, nucleo ? 2 : 1);

        // Quitarse el traje en plena expedición corta la telemetría.
        boolean conTraje = Ropa.trajeCompleto(jugadora);
        if (conTraje) CON_TRAJE.add(jugadora.getUUID());
        else if (CON_TRAJE.remove(jugadora.getUUID()) && contaminado) {
            jugadora.displayClientMessage(Component.literal("§c[Telemetría perdida] Misato: ¿Akari? ¡Ponete ese traje ya!"), false);
        }

        if (nucleo && contaminado) tormenta(jugadora, nivel);

        int antes = jugadora.getData(Datos.EXPOSICION);
        if (expuesta && jugadora.getRandom().nextFloat() < 0.15F * com.tercerimpacto.progreso.Progreso.ver(jugadora, "mej_filtro")) {
            return;
        }
        int ahora = sumar(jugadora, expuesta ? (nucleo ? 2 : 1) : -5);
        if (interferencia) {
            jugadora.displayClientMessage(Component.literal("§cL-Field: ???  · interferencia"), true);
        } else if (ahora == 0 && antes == 0) return;

        if (!interferencia) jugadora.displayClientMessage(Component.translatable("mensaje.tercerimpacto.exposicion", ahora), true);
        if (ahora >= 60) {
            jugadora.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 0, true, false, true));
            jugadora.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false, true));
            jugadora.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 60, 0, true, false, true));
        }
        if (ahora >= 100) {
            danar(jugadora, 1.0F);
        }
    }

    /** Un filtro en el inventario protege mientras le quede carga. */
    private static boolean usarFiltro(ServerPlayer jugadora, ServerLevel nivel, int gasto) {
        var inventario = jugadora.getInventory();
        for (int i = 0; i < inventario.getContainerSize(); i++) {
            ItemStack pila = inventario.getItem(i);
            if (pila.is(Contenido.FILTRO.get()) || pila.is(com.tercerimpacto.equipo.Equipo.FILTRO_IMPROVISADO.get())) {
                pila.hurtAndBreak(gasto, nivel, jugadora, roto -> { });
                return true;
            }
        }
        return false;
    }

    /** Cada tanto, el polvo del núcleo se levanta durante diez segundos. */
    private static void tormenta(ServerPlayer jugadora, ServerLevel nivel) {
        long fase = nivel.getGameTime() % 1800;
        if (fase >= 200) return;
        if (fase < 20) jugadora.displayClientMessage(Component.translatable("mensaje.tercerimpacto.tormenta"), false);
        nivel.sendParticles(jugadora, new DustParticleOptions(0xC01828, 1.6F), false, false,
                jugadora.getX(), jugadora.getY() + 2, jugadora.getZ(), 220, 7.0, 3.0, 7.0, 0.4);
        nivel.sendParticles(jugadora, ParticleTypes.WHITE_ASH, false, false,
                jugadora.getX(), jugadora.getY() + 2, jugadora.getZ(), 160, 7.0, 3.0, 7.0, 0.2);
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
