package com.tercerimpacto.sistemas;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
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
import com.tercerimpacto.cordura.Cordura;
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

            long noche = nivel.getDayTime() % 24000;
            if (antes.equals("Aldea de WILLE") && noche > 12500 && noche < 23000 && !j.isCreative() && !j.isPassenger()
                    && Progreso.ver(j, "fiesta") == 1 && Progreso.ver(j, "huida") == 0) {
                Escenas.interceptar(nivel, j);
            }
        }

        Escenas.seguir(nivel, j);
        if (Progreso.ver(j, "llegada") == 0 && Progreso.ver(j, "capitulo") == 0 && nivel.getDayTime() >= 24000
                && !j.isCreative() && nivel.canSeeSky(j.blockPosition())) {
            Escenas.llegada(j);
        }

        long hora = nivel.getDayTime() % 24000;
        if (hora > 12500 && hora < 22000 && Progreso.ver(j, "capitulo") >= 3 && Progreso.ver(j, "fiesta") == 0
                && Sitio.dentro(nivel, j.blockPosition())) {
            Progreso.poner(j, "fiesta", 1);
            fiesta(nivel, j);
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

    /** La primera noche en que la aldea celebra. Ocurre una sola vez. */
    public static void fiesta(ServerLevel nivel, ServerPlayer j) {
        j.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§6La aldea festeja")));
        j.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§7Braseros, guirnaldas y algo caliente")));
        int[] colores = {0xE8882C, 0x3AA8E0, 0xE8E0C0, 0x6CC050};
        for (int i = 0; i < 8; i++) {
            var cohete = new ItemStack(Items.FIREWORK_ROCKET);
            cohete.set(DataComponents.FIREWORKS, new Fireworks(1 + i % 2, List.of(new FireworkExplosion(
                    FireworkExplosion.Shape.LARGE_BALL, IntList.of(colores[i % 4]), IntList.of(), false, true))));
            double a = Math.PI * 2 * i / 8;
            nivel.addFreshEntity(new FireworkRocketEntity(nivel, j.getX() + Math.cos(a) * 9, j.getY() + 1,
                    j.getZ() + Math.sin(a) * 9, cohete));
        }
        j.displayClientMessage(Component.literal("Cocinera: ¡Sentate! Hoy hay para todos."), false);
        j.displayClientMessage(Component.literal("Mari: Gatita, sonreí un poco. Es una orden."), false);
        j.displayClientMessage(Component.literal("Misato: ...Disfrutalo. No sabemos cuándo habrá otra."), false);
        j.getInventory().placeItemBackInInventory(new ItemStack(Sistemas.CALDO.get(), 3));
        Cordura.sumar(j, 30);
        nivel.playSound(null, j.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    private VidaDiaria() { }
}
