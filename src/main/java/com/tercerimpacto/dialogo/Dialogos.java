package com.tercerimpacto.dialogo;

import java.util.Map;

import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

import com.tercerimpacto.TercerImpacto;

/** Carga los árboles de diálogo (se pueden editar con un datapack y /reload). */
public class Dialogos extends SimpleJsonResourceReloadListener<Arbol> {
    private static Map<Identifier, Arbol> arboles = Map.of();

    private Dialogos() {
        super(Arbol.CODEC, FileToIdConverter.json("dialogues"));
    }

    public static void registrar(AddServerReloadListenersEvent evento) {
        evento.addListener(TercerImpacto.id("dialogos"), new Dialogos());
    }

    @Override
    protected void apply(Map<Identifier, Arbol> cargados, ResourceManager recursos, ProfilerFiller perfil) {
        arboles = Map.copyOf(cargados);
        com.mojang.logging.LogUtils.getLogger().info("Diálogos cargados: {}", arboles.size());
    }

    public static Arbol de(String personaje) {
        return arboles.get(TercerImpacto.id(personaje));
    }
}
