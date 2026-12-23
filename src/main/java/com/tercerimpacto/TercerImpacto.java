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
import com.tercerimpacto.dialogo.Conversaciones;
import com.tercerimpacto.dialogo.Dialogos;
import com.tercerimpacto.npc.Personaje;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.ChestBlock;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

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
        com.tercerimpacto.mundo.Decorados.registrar(modBus);
        modBus.addListener(Conversaciones::registrarPaquetes);
        modBus.addListener((EntityAttributeCreationEvent e) ->
                Contenido.PERSONAJES.values().forEach(t -> e.put(t.get(), Personaje.atributos().build())));
        NeoForge.EVENT_BUS.addListener(Dialogos::registrar);
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            if (e.getEntity() instanceof ServerPlayer j && e.getLevel().getBlockState(e.getPos()).getBlock() instanceof ChestBlock) {
                e.getLevel().getEntitiesOfClass(Personaje.class, j.getBoundingBox().inflate(16))
                        .forEach(p -> p.cofreAbierto(j, e.getPos()));
            }
        });
        if (System.getenv("TI_PRUEBA") != null) NeoForge.EVENT_BUS.addListener(Prueba::tick);
        NeoForge.EVENT_BUS.addListener(Cordura::tick);
        NeoForge.EVENT_BUS.addListener(Cordura::despertar);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.cordura.Furia::tick);
        NeoForge.EVENT_BUS.addListener(Gato::pasosSilenciosos);
        modBus.addListener(Gato::registrarPaquetes);
        NeoForge.EVENT_BUS.addListener(Gato::tick);
        NeoForge.EVENT_BUS.addListener(CampoL::tick);
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> LOG.info("Bioma en el origen: {}",
                e.getServer().overworld().getBiome(new BlockPos(0, 80, 0)).getRegisteredName()));
    }
}
