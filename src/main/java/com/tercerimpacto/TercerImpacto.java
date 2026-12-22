package com.tercerimpacto;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import com.tercerimpacto.campo.CampoL;
import com.tercerimpacto.cordura.Cordura;
import com.tercerimpacto.gato.Gato;

@Mod(TercerImpacto.MOD_ID)
public class TercerImpacto {
    public static final String MOD_ID = "tercerimpacto";
    private static final Logger LOG = LogUtils.getLogger();

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public TercerImpacto(IEventBus modBus) {
        Contenido.BLOQUES.register(modBus);
        Contenido.ITEMS.register(modBus);
        Contenido.PESTANAS.register(modBus);
        Contenido.ENTIDADES.register(modBus);
        Datos.TIPOS.register(modBus);
        NeoForge.EVENT_BUS.addListener(Cordura::tick);
        NeoForge.EVENT_BUS.addListener(Cordura::despertar);
        NeoForge.EVENT_BUS.addListener(Gato::pasosSilenciosos);
        modBus.addListener(Gato::registrarPaquetes);
        NeoForge.EVENT_BUS.addListener(Gato::tick);
        NeoForge.EVENT_BUS.addListener(CampoL::tick);
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> LOG.info("Bioma en el origen: {}",
                e.getServer().overworld().getBiome(new BlockPos(0, 80, 0)).getRegisteredName()));
    }
}
