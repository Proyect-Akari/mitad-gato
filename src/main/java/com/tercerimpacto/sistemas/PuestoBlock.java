package com.tercerimpacto.sistemas;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;

import com.tercerimpacto.dialogo.Esperas;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.progreso.TerminalPayload;

/** Mesa de trabajo de WILLE: un encargo distinto según el oficio de la mesa. */
public class PuestoBlock extends Block {
    public enum Oficio {
        CABLES("empalme", "Ese tablero ya quedó andando."),
        SUMINISTROS("clasificar", "No quedan cajas por ordenar."),
        DOSIS("dosificar", "La mezcla de hoy ya está hecha.");

        final String juego, hecho;

        Oficio(String juego, String hecho) {
            this.juego = juego;
            this.hecho = hecho;
        }
    }

    private final Oficio oficio;

    public PuestoBlock(Properties propiedades, Oficio oficio) {
        super(propiedades);
        this.oficio = oficio;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player jugadora, BlockHitResult golpe) {
        if (jugadora instanceof ServerPlayer j) {
            if (!Esperas.usar(j, "trabajo_" + oficio.juego, 6000)) {
                j.displayClientMessage(Component.literal(oficio.hecho + " Volvé más tarde."), true);
            } else {
                Progreso.poner(j, "trabajo_abierto", oficio.ordinal() + 1);
                PacketDistributor.sendToPlayer(j, new TerminalPayload("juego_trabajo", oficio.juego, List.of(), List.of(), List.of()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** El cliente manda la nota de 0 a 100; solo cuenta si la mesa estaba abierta. */
    public static void cobrar(ServerPlayer j, int nota) {
        if (Progreso.ver(j, "trabajo_abierto") == 0) return;
        Progreso.poner(j, "trabajo_abierto", 0);
        int n = Math.clamp(nota, 0, 100);
        int creditos = n * 2 / 5;
        if (n >= 40) Progreso.sumar(j, "trabajos", 1);
        Progreso.premiar(j, n / 4, creditos);
        j.displayClientMessage(Component.literal((n >= 80 ? "Buen trabajo" : n >= 40 ? "Trabajo aceptable" : "Hay que rehacerlo")
                + " (" + n + "%): +" + creditos + " créditos."), false);
    }
}
