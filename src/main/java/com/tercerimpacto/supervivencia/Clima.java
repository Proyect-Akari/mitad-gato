package com.tercerimpacto.supervivencia;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.biome.Biome;

import com.tercerimpacto.Ropa;
import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.equipo.Equipo;
import com.tercerimpacto.progreso.Progreso;

/** Tormentas de sal roja, llovizna ácida y niebla. Cada día tiene su pronóstico. */
public final class Clima {
    public enum Tipo { DESPEJADO, TORMENTA, ACIDA, NIEBLA }

    private static final TagKey<Biome> CONTAMINADO = TagKey.create(Registries.BIOME, TercerImpacto.id("contaminado"));
    private static final Map<ServerPlayer, Tipo> ANTES = new WeakHashMap<>();
    private static Tipo forzado = Tipo.DESPEJADO;
    private static long forzadoHasta;

    public static void forzar(ServerLevel nivel, Tipo tipo) {
        forzado = tipo;
        forzadoHasta = nivel.getGameTime() + 2400;
    }

    public static Tipo actual(ServerLevel nivel) {
        if (!com.tercerimpacto.Ajustes.CLIMA.get()) return Tipo.DESPEJADO;
        if (nivel.getGameTime() < forzadoHasta && forzadoHasta - nivel.getGameTime() <= 2400) return forzado;
        long total = nivel.getDayTime();
        Random azar = new Random(nivel.getSeed() ^ (total / 24000) * 92821L);
        int suerte = azar.nextInt(10), desde = 2000 + azar.nextInt(16000), hora = (int) (total % 24000);
        if (total < 24000 || hora < desde || hora > desde + 2400) return Tipo.DESPEJADO;
        return suerte < 2 ? Tipo.TORMENTA : suerte < 4 ? Tipo.ACIDA : suerte < 6 ? Tipo.NIEBLA : Tipo.DESPEJADO;
    }

    public static void tick(ServerPlayer j) {
        if (j.isSpectator()) return;
        ServerLevel nivel = (ServerLevel) j.level();
        Tipo tipo = actual(nivel);
        boolean contaminado = nivel.getBiome(j.blockPosition()).is(CONTAMINADO);
        // La sal y el ácido son cosa del Páramo; la niebla, de la tierra que volvió a crecer.
        if (tipo == Tipo.NIEBLA ? contaminado : tipo != Tipo.DESPEJADO && !contaminado) tipo = Tipo.DESPEJADO;
        Tipo antes = ANTES.put(j, tipo);
        if (antes != null && antes != tipo) {
            j.displayClientMessage(Component.literal(switch (tipo) {
                case TORMENTA -> "§cSe levanta una tormenta de sal roja. Traje o techo.";
                case ACIDA -> "§2Empieza una llovizna ácida. Cubrite.";
                case NIEBLA -> "§7Baja una niebla espesa y húmeda.";
                case DESPEJADO -> "§7El aire se aclara.";
            }), false);
        }
        if (tipo == Tipo.DESPEJADO || Progreso.aBordo(j) || !nivel.canSeeSky(j.blockPosition())) return;
        boolean traje = Ropa.trajeCompleto(j);
        double x = j.getX(), y = j.getY() + 2, z = j.getZ();
        switch (tipo) {
            case TORMENTA -> {
                nivel.sendParticles(ParticleTypes.CRIMSON_SPORE, x, y, z, 160, 7, 3, 7, 0);
                if (!traje && !j.isCreative()) {
                    j.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
                    gastarFiltro(j);
                }
            }
            case ACIDA -> {
                nivel.sendParticles(ParticleTypes.FALLING_SPORE_BLOSSOM, x, y + 3, z, 50, 6, 1, 6, 0);
                if (!traje && j.tickCount % 200 == 0) Cuerpo.herir(j, Cuerpo.Herida.QUEMADURA);
            }
            case NIEBLA -> nivel.sendParticles(ParticleTypes.CLOUD, x, y - 1, z, 30, 8, 1, 8, 0.002);
            default -> { }
        }
    }

    private static void gastarFiltro(ServerPlayer j) {
        for (int i = 0; i < j.getInventory().getContainerSize(); i++) {
            var pila = j.getInventory().getItem(i);
            if (!pila.is(Equipo.FILTRO_IMPROVISADO.get())) continue;
            if (pila.getDamageValue() + 1 >= pila.getMaxDamage()) pila.shrink(1);
            else pila.setDamageValue(pila.getDamageValue() + 1);
            return;
        }
    }

    private Clima() { }
}
