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

    public TercerImpacto(IEventBus modBus, net.neoforged.fml.ModContainer contenedor) {
        contenedor.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, Ajustes.SPEC);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sigilo.Sigilo::golpe);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sigilo.Sigilo::desarmar);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sigilo.Sigilo::robar);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.social.Rutinas::comio);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.social.Rutinas::desperto);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.mundo.Pesca::pescar);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sigilo.Sigilo::volver);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sigilo.Sigilo::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.social.Radio::usar);
        com.tercerimpacto.enemigo.Enemigos.cargar();
        com.tercerimpacto.equipo.Equipo.cargar();
        com.tercerimpacto.sistemas.Sistemas.cargar();
        com.tercerimpacto.rol.Rolplay.cargar();
        com.tercerimpacto.social.Mensajes.cargar();
        com.tercerimpacto.energia.Energia.cargar();
        com.tercerimpacto.social.Accesos.cargar();
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.social.Accesos::puerta);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.social.Accesos::hablar);
        modBus.addListener(com.tercerimpacto.social.Mensajes::registrarPaquetes);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.social.Citas::comio);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.supervivencia.Cuerpo::golpe);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.supervivencia.Cuerpo::comio);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.supervivencia.Sueno::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.supervivencia.Sueno::despertar);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.supervivencia.Reciclaje::usar);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.supervivencia.Comandos::registrar);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sistemas.Operacion::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sistemas.Operacion::cerrar);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.rol.Rolplay::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.rol.Rolplay::sembrar);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.rol.Rolplay::cosechar);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sistemas.Momentos::tick);
        com.tercerimpacto.equipo.Equipo.COMPONENTES.register(modBus);
        com.tercerimpacto.progreso.Quimica.cargar();
        Contenido.BLOQUES.register(modBus);
        Sonidos.REGISTRO.register(modBus);
        Contenido.ITEMS.register(modBus);
        Contenido.PESTANAS.register(modBus);
        Contenido.ENTIDADES.register(modBus);
        java.util.Objects.requireNonNull(com.tercerimpacto.progreso.Progreso.DATOS); // registra antes del bus
        Datos.TIPOS.register(modBus);
        com.tercerimpacto.mundo.Decorados.registrar(modBus);
        modBus.addListener(Conversaciones::registrarPaquetes);
        modBus.addListener(com.tercerimpacto.celular.Celular::registrarPaquetes);
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(Contenido.TODOTERRENO.get(), com.tercerimpacto.vehiculo.Todoterreno.atributos().build());
            e.put(Contenido.VTOL.get(), com.tercerimpacto.vehiculo.Vtol.atributos().build());
        });
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(Contenido.EGIDA.get(), com.tercerimpacto.vehiculo.Unidad.atributos().build());
            e.put(Contenido.CENTINELA.get(), com.tercerimpacto.vehiculo.Unidad.atributos().build());
        });
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.vehiculo.Unidad::proteger);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.npc.Registro::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.npc.Poblacion::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.npc.Poblacion::sinMonstruos);
        modBus.addListener((EntityAttributeCreationEvent e) ->
                e.put(Contenido.HABITANTE.get(), com.tercerimpacto.npc.Habitante.atributos().build()));
        NeoForge.EVENT_BUS.addListener(Inicio::entrar);
        NeoForge.EVENT_BUS.addListener(Inicio::tick);
        NeoForge.EVENT_BUS.addListener(Inicio::botin);
        NeoForge.EVENT_BUS.addListener(Inicio::caida);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sistemas.Vigilancia::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sistemas.Asedios::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sistemas.Eventos::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.sistemas.VidaDiaria::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.npc.Contencion::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.npc.Vivencias::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.equipo.Combate::dano);
        NeoForge.EVENT_BUS.addListener(Inicio::regreso);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.tierra.Cultivos::crecer);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.mundo.Nave::zumbido);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.vehiculo.Vtol::patrulla);
        modBus.addListener((EntityAttributeCreationEvent e) ->
                Contenido.PERSONAJES.values().forEach(t -> e.put(t.get(), Personaje.atributos().build())));
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.ia.Charla::chat);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.ia.Charla::iniciativa);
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
        NeoForge.EVENT_BUS.addListener(Gato::tamano);
        NeoForge.EVENT_BUS.addListener(CampoL::tick);
        modBus.addListener(com.tercerimpacto.progreso.Terminales::registrarPaquetes);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.progreso.Progreso::tick);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.progreso.Progreso::muerte);
        modBus.addListener(com.tercerimpacto.enemigo.Enemigos::atributos);
        NeoForge.EVENT_BUS.addListener(com.tercerimpacto.enemigo.Aparicion::tick);
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> LOG.info("Bioma en el origen: {}",
                e.getServer().overworld().getBiome(new BlockPos(0, 80, 0)).getRegisteredName()));
    }
}
