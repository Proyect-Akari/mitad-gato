package com.tercerimpacto.mundo;

import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.tercerimpacto.TercerImpacto;

/** Registro de todas las decoraciones del terreno. */
public final class Decorados {
    private static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> TIPOS =
            DeferredRegister.create(Registries.FEATURE, TercerImpacto.MOD_ID);

    static {
        nuevo("siluetas", Ruinas::silueta);
        nuevo("barrera", Ruinas::barrera);
        nuevo("escombros", Ruinas::escombros);
        nuevo("carreteras", Ruinas::carreteras);
        nuevo("crestas", Ruinas::crestas);
        nuevo("tuneles", Tuneles::dibujar);
        nuevo("canones", Canones::dibujar);
        nuevo("frontera", Asentamiento::frontera);
        nuevo("nave", Nave::dibujar);
        nuevo("hallazgos", Hallazgos::dibujar);
    }

    private static void nuevo(String nombre, Decorado.Dibujo dibujo) {
        TIPOS.register(nombre, () -> new Decorado(dibujo));
    }

    public static void registrar(IEventBus bus) {
        TIPOS.register(bus);
    }

    private Decorados() { }
}
