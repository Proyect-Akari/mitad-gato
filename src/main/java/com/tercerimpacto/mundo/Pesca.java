package com.tercerimpacto.mundo;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;

import com.tercerimpacto.Datos;
import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.campo.CampoLData;
import com.tercerimpacto.progreso.Progreso;

/** En agua purificada la pesca rinde; en agua roja, contamina. */
public final class Pesca {
    private static final TagKey<Biome> CONTAMINADO = TagKey.create(Registries.BIOME, TercerImpacto.id("contaminado"));

    public static void pescar(ItemFishedEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer j)) return;
        ServerLevel nivel = (ServerLevel) j.level();
        var pos = e.getHookEntity().blockPosition();
        if (nivel.getBiome(pos).is(CONTAMINADO) && !CampoLData.de(nivel).purificado(pos, nivel.getGameTime())) {
            j.setData(Datos.EXPOSICION, Math.min(100, j.getData(Datos.EXPOSICION) + 3));
            j.displayClientMessage(Component.literal("§cLo que sale del agua huele a óxido. Te contaminaste un poco."), false);
            return;
        }
        Progreso.sumar(j, "peces_limpios", 1);
        j.getInventory().placeItemBackInInventory(new ItemStack(Items.COD));
        j.giveExperiencePoints(5);
        j.displayClientMessage(Component.literal("§aPesca limpia: van " + Progreso.ver(j, "peces_limpios") + "."), true);
    }

    private Pesca() { }
}
