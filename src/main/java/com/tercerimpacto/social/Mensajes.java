package com.tercerimpacto.social;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Datos;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;

/** Los mensajes del celular con los cuatro principales. */
public final class Mensajes {
    public static final int CONTACTOS = 4;
    private static final Supplier<AttachmentType<List<String>>> HISTORIAL = Datos.TIPOS.register("mensajes",
            () -> AttachmentType.<List<String>>builder(() -> List.of())
                    .serialize(Codec.STRING.listOf().fieldOf("valor")).copyOnDeath().build());
    private static final java.util.Map<ServerPlayer, Integer> MIRANDO = new java.util.WeakHashMap<>();

    public static void cargar() { }

    static void anotar(ServerPlayer j, Rol rol, String quien, String texto) {
        List<String> copia = new ArrayList<>(j.getData(HISTORIAL));
        copia.add(rol.id + "|" + quien + "|" + texto);
        while (copia.size() > 80) copia.remove(0);
        j.setData(HISTORIAL, copia);
    }

    /** Últimas líneas con ese contacto, como "yo|texto" o "el|texto". */
    public static List<String> ultimos(ServerPlayer j, Rol rol, int n) {
        var todas = j.getData(HISTORIAL).stream().filter(l -> l.startsWith(rol.id + "|"))
                .map(l -> l.substring(rol.id.length() + 1)).toList();
        return todas.subList(Math.max(0, todas.size() - n), todas.size());
    }

    public static void recibir(ServerPlayer j, Rol rol, String texto) {
        anotar(j, rol, "el", texto);
        Progreso.sumar(j, "leer_" + rol.id, 1);
        if (j.getInventory().contains(s -> s.is(Contenido.CELULAR.get()))) {
            j.displayClientMessage(Component.literal("§b✉ " + rol.nombre + ": §f" + texto), false);
            j.level().playSound(null, j.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 1.6F);
        }
        Integer viendo = MIRANDO.get(j);
        if (viendo != null && viendo == rol.ordinal()) enviar(j, rol.ordinal(), false);
    }

    public static int sinLeer(ServerPlayer j) {
        int n = 0;
        for (int i = 0; i < CONTACTOS; i++) n += Progreso.ver(j, "leer_" + Rol.values()[i].id);
        return n;
    }

    public static void enviar(ServerPlayer j, int contacto, boolean abrir) {
        Rol rol = Rol.values()[contacto];
        MIRANDO.put(j, contacto);
        Progreso.poner(j, "leer_" + rol.id, 0);
        List<String> lineas = j.getData(HISTORIAL).stream().filter(l -> l.startsWith(rol.id + "|"))
                .map(l -> l.substring(rol.id.length() + 1)).toList();
        List<Integer> sin = new ArrayList<>();
        for (int i = 0; i < CONTACTOS; i++) sin.add(Progreso.ver(j, "leer_" + Rol.values()[i].id));
        PacketDistributor.sendToPlayer(j, new MensajesPayload(contacto, lineas, Favores.boton(j, rol), sin, abrir));
    }

    public static void orden(ServerPlayer j, ChatPayload p) {
        if (p.contacto() < 0 || p.contacto() >= CONTACTOS
                || !j.getInventory().contains(s -> s.is(Contenido.CELULAR.get()))) return;
        Rol rol = Rol.values()[p.contacto()];
        if (p.accion() == ChatPayload.FAVOR) {
            Favores.pulsar(j, rol);
        } else if (p.accion() == ChatPayload.ENVIAR && !p.texto().isBlank()) {
            String texto = p.texto().strip().replace('|', ' ');
            if (texto.length() > 200) texto = texto.substring(0, 200);
            anotar(j, rol, "yo", texto);
            Honor.palabras(j, texto);
            String pedido = texto.toLowerCase(java.util.Locale.ROOT);
            if (pedido.equals("guia") || pedido.equals("guía")) {
                PacketDistributor.sendToPlayer(j, new com.tercerimpacto.progreso.TerminalPayload(
                        "juego_guia", "Guía", List.of(), List.of(), List.of()));
                return;
            }
            if (pedido.equals("expediente")) {
                Secreto.ver(j);
                enviar(j, p.contacto(), false);
                return;
            }
            if (pedido.startsWith("permiso")) {
                Accesos.pedir(j, rol);
                enviar(j, p.contacto(), false);
                return;
            }
            if (pedido.equals("contrato") || pedido.equals("abandonar") || pedido.equals("registros")) {
                if (pedido.equals("contrato")) Contratos.pedir(j);
                else if (pedido.equals("abandonar")) Contratos.abandonar(j);
                else Contratos.leer(j);
                enviar(j, p.contacto(), false);
                return;
            }
            com.tercerimpacto.progreso.Diario.evento(j, "hablar", 1);
            com.tercerimpacto.ia.Charla.porCelular(j, rol, texto);
        }
        enviar(j, p.contacto(), p.accion() == ChatPayload.VER);
    }

    public static void registrarPaquetes(RegisterPayloadHandlersEvent evento) {
        var registro = evento.registrar("1");
        registro.playToClient(MensajesPayload.TYPE, MensajesPayload.CODEC);
        registro.playToClient(com.tercerimpacto.npc.TruequePayload.TYPE, com.tercerimpacto.npc.TruequePayload.CODEC);
        registro.playToServer(ChatPayload.TYPE, ChatPayload.CODEC, (paquete, contexto) -> {
            if (contexto.player() instanceof ServerPlayer j) orden(j, paquete);
        });
        registro.playToServer(com.tercerimpacto.npc.TratoPayload.TYPE, com.tercerimpacto.npc.TratoPayload.CODEC, (paquete, contexto) -> {
            if (contexto.player() instanceof ServerPlayer j) com.tercerimpacto.npc.Trueque.trato(j, paquete);
        });
    }

    private Mensajes() { }
}
