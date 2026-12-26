package com.tercerimpacto.sistemas;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.mundo.Sitio;
import com.tercerimpacto.progreso.Progreso;

/** Carteles al llegar a cada zona y el parte de radio de cada mañana. */
public final class VidaDiaria {
    private static final TagKey<Biome> CONTAMINADO = TagKey.create(Registries.BIOME, TercerImpacto.id("contaminado"));
    private static final Map<UUID, String> ZONA = new HashMap<>();
    private static final String[] RUMORES = {
            "Los operarios dicen que anoche se oyó cantar en la estación de bombeo.",
            "Si salís, llevá filtros de repuesto.",
            "En el comedor preguntan cuándo vuelve a haber verdura.",
            "Ritsuko durmió en el laboratorio otra vez.",
            "Asuka asegura que no estaba preocupada por vos.",
            "Hay luces raras sobre los restos de la unidad.",
            "Mari perdió una apuesta y debe dos latas."};

    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.tickCount % 40 != 0 || j.isSpectator()) return;
        ServerLevel nivel = (ServerLevel) j.level();

        String zona = Progreso.aBordo(j) ? "AAA Wunder" : Sitio.dentro(nivel, j.blockPosition()) ? "Aldea de WILLE"
                : nivel.getBiome(j.blockPosition()).is(CONTAMINADO) ? "Tierra muerta" : "Tierra recuperada";
        String antes = ZONA.put(j.getUUID(), zona);
        if (antes != null && !antes.equals(zona)) {
            String bajada = switch (zona) {
                case "AAA Wunder" -> "El zumbido vuelve a sentirse en los pies";
                case "Aldea de WILLE" -> "Huele a leña y a sopa";
                case "Tierra muerta" -> "Revisá los filtros";
                default -> "Acá algo todavía crece";
            };
            j.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§6" + zona)));
            j.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§7" + bajada)));
        }

        int dia = (int) (nivel.getDayTime() / 24000) + 1;
        if (nivel.getDayTime() % 24000 < 2000 && Progreso.ver(j, "parte") != dia) {
            Progreso.poner(j, "parte", dia);
            int capitulo = Math.min(4, Progreso.ver(j, "capitulo"));
            j.displayClientMessage(Component.literal("§6[Radio WILLE · día " + dia + "]"), false);
            j.displayClientMessage(Component.literal("Misato: " + Capitulos.METAS[capitulo]), false);
            j.displayClientMessage(Component.literal("§7" + RUMORES[dia % RUMORES.length]), false);
            nivel.playSound(null, j.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.8F, 1.4F);
        }
    }

    private VidaDiaria() { }
}
