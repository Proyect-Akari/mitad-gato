package com.tercerimpacto.celular;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.mundo.Nave;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Registro;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.vehiculo.Vtol;

/** El celular de WILLE: llamar, ordenar y pedir transporte. */
public class Celular extends Item {
    public static final int LLAMAR = 0, SEGUIR = 1, ESPERAR = 2, LIBRE = 3, SUMINISTROS = 4, SUBIR = 5, BAJAR = 6;

    public Celular(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResult use(Level nivel, Player jugadora, InteractionHand mano) {
        if (jugadora instanceof ServerPlayer j) abrir(j);
        return InteractionResult.SUCCESS;
    }

    public static void abrir(ServerPlayer jugadora) {
        ServerLevel nivel = (ServerLevel) jugadora.level();
        Registro registro = Registro.de(nivel.getServer());
        List<String> estados = new ArrayList<>();
        for (Rol rol : Rol.values()) {
            Registro.Ficha f = registro.ficha(rol);
            if (f.vuelve > 0) {
                estados.add("recuperándose (" + Math.max(1, (f.vuelve - nivel.getGameTime() + 1199) / 1200) + " min)");
                continue;
            }
            Personaje p = Registro.buscar(nivel.getServer(), f.uuid);
            String modo = switch (f.modo) {
                case SEGUIR -> "te sigue";
                case QUIETO -> "esperando";
                case LIBRE -> "en su rutina";
            };
            estados.add(p == null ? modo : modo + " · " + (int) p.distanceTo(jugadora) + " m");
        }
        PacketDistributor.sendToPlayer(jugadora, new AbrirCelularPayload(estados));
    }

    public static void registrarPaquetes(RegisterPayloadHandlersEvent evento) {
        var registro = evento.registrar("1");
        registro.playToClient(AbrirCelularPayload.TYPE, AbrirCelularPayload.CODEC);
        registro.playToServer(OrdenPayload.TYPE, OrdenPayload.CODEC, (paquete, contexto) -> {
            if (contexto.player() instanceof ServerPlayer j) ordenar(j, paquete.contacto(), paquete.accion());
        });
    }

    private static void ordenar(ServerPlayer jugadora, int contacto, int accion) {
        if (!jugadora.getInventory().contains(s -> s.is(Contenido.CELULAR.get()))) return;
        ServerLevel nivel = (ServerLevel) jugadora.level();
        if (accion == SUMINISTROS) {
            Vtol.llamar(jugadora);
            return;
        }
        if (accion == SUBIR || accion == BAJAR) {
            Nave.viajar(jugadora, accion == SUBIR);
            return;
        }
        if (contacto < 0 || contacto >= Rol.values().length) return;
        Rol rol = Rol.values()[contacto];
        Registro.Ficha f = Registro.de(nivel.getServer()).ficha(rol);
        if (f.vuelve > 0) {
            avisar(jugadora, rol.nombre + " todavía se está recuperando.");
            return;
        }
        Personaje p = Registro.buscar(nivel.getServer(), f.uuid);
        if (accion == LLAMAR || accion == SEGUIR || p == null || p.level() != nivel) {
            p = Registro.traer(nivel, rol, junto(jugadora));
        }
        if (p == null) return;
        p.ordenar(jugadora, switch (accion) {
            case SEGUIR -> Registro.Modo.SEGUIR;
            case ESPERAR -> Registro.Modo.QUIETO;
            default -> Registro.Modo.LIBRE;
        });
        avisar(jugadora, rol.nombre + switch (accion) {
            case SEGUIR -> ": Voy contigo.";
            case ESPERAR -> ": Me quedo aquí.";
            case LIBRE -> ": Vuelvo a lo mío.";
            default -> ": Ya estoy aquí.";
        });
    }

    private static BlockPos junto(ServerPlayer jugadora) {
        BlockPos base = jugadora.blockPosition();
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos p = base.relative(d, 2);
            var nivel = jugadora.level();
            if (nivel.getBlockState(p).isAir() && nivel.getBlockState(p.above()).isAir()
                    && !nivel.getBlockState(p.below()).isAir()) return p;
        }
        return base;
    }

    private static void avisar(ServerPlayer jugadora, String texto) {
        jugadora.displayClientMessage(Component.literal(texto), false);
    }
}
