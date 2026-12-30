package com.tercerimpacto.social;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;

/** El hilo que une todo: arca, cosechas, contratos, aldea y expediente. */
public final class Historia {
    private record Paso(String meta, String como, String clave, int valor, Rol quien, String mensaje) { }

    private static final Paso[] PASOS = {
            new Paso("Subí al arca y recibí tu tarjeta", "Andá a la nave que flota sobre la aldea y hablá con Misato.",
                    "tarjeta_dada", 1, Rol.MISATO, "Ya tenés tarjeta. Ahora demostrá para qué servís: traé algo vivo."),
            new Paso("Mostrá una cosecha limpia", "Plantá en tierra neutralizada, lavá lo cosechado y mostráselo a alguien principal.",
                    "moral", 1, Rol.MISATO, "No pensé que iba a ver eso otra vez. La aldea necesita manos."),
            new Paso("Cumplí un contrato", "Usá /contrato o pedí «contrato» por el celular.",
                    "con_total", 1, Rol.MISATO, "Cumplís. Empiezan a hablar bien de vos. Levantemos algo que dure."),
            new Paso("Construí la primera obra (/aldea)", "Juntá lo que pide /aldea y entregalo con /aldea entregar.",
                    "obras", 1, Rol.RITSUKO, "Vi la torre. Hay cosas en mi laboratorio que deberías saber y no sé contarte."),
            new Paso("Encontrá tres piezas del expediente", "/expediente dice la sala; quedate agachada y quieta adentro.",
                    "secreto", 3, Rol.ASUKA, "Estás metiendo la nariz donde quema. ...Si vas a seguir, no te dejes agarrar."),
            new Paso("Levantá tres obras", "Seguí con /aldea y /aldea entregar.",
                    "obras", 3, Rol.MARI, "¡Gatita constructora! La gente ya duerme tranquila. ¿Y vos?"),
            new Paso("Completá el expediente", "Faltan salas: /expediente te dice cuál sigue.",
                    "secreto", 7, Rol.RITSUKO, "Ya sabés todo. No te pido que me perdones. Te pido que cenes conmigo."),
            new Paso("Completá la aldea", "Entregá las cinco obras.",
                    "obras", 5, Rol.MISATO, "Aldea en pie. Catorce años esperando decirlo: esto es una casa."),
            new Paso("Derribá tu primer Ángel", "Cuando suene la alarma, /unidades pedir, subí a una unidad y frenalo.",
                    "operaciones", 1, Rol.ASUKA, "No estuvo tan mal. No te lo voy a repetir."),
            new Paso("Derribá tres Ángeles", "Las alarmas llegan cada tres días. Reparar entre una y otra: /unidades reparar.",
                    "operaciones", 3, Rol.MISATO, "Tres. Ritsuko detectó algo más grande. Cuando estés lista, avisame."),
            new Paso("La última operación", "Reparate, juntá redstone y escribí /historia final cerca de la aldea.",
                    "final", 1, Rol.RITSUKO, "Volviste. Poné la mesa: esta vez llego a cenar.")};

    public static void tick(ServerPlayer j) {
        int n = Progreso.ver(j, "historia");
        if (n >= PASOS.length || Progreso.ver(j, PASOS[n].clave()) < PASOS[n].valor()) return;
        Progreso.poner(j, "historia", n + 1);
        Mensajes.recibir(j, PASOS[n].quien(), PASOS[n].mensaje());
        Progreso.premiar(j, 60, 40);
        j.giveExperiencePoints(50);
        if (n + 1 == PASOS.length) epilogo(j);
    }

    /** El final: la mesa, la gente y un cielo que deja de ser rojo por un rato. */
    private static void epilogo(ServerPlayer j) {
        j.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
                Component.literal("§fCatorce años después, alguien volvió a casa")));
        j.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal("§6§lTERCER IMPACTO")));
        ((net.minecraft.server.level.ServerLevel) j.level()).setDayTime((j.level().getDayTime() / 24000 + 1) * 24000);
        j.level().playSound(null, j.blockPosition(), com.tercerimpacto.Sonidos.FINAL.get(),
                net.minecraft.sounds.SoundSource.MUSIC, 1.0F, 1.0F);
        for (String linea : new String[] {
                "§7Esa mañana nadie dio órdenes.",
                "§7Misato dejó el comunicador apagado. Asuka fingió que no tenía hambre.",
                "§7Mari puso cuatro platos, contó, y puso un quinto.",
                "§7Ritsuko llegó tarde, con el pelo revuelto, y se sentó a tu lado.",
                "§6Fin. La aldea sigue: podés quedarte todo lo que quieras."}) {
            j.displayClientMessage(Component.literal(linea), false);
        }
    }

    /** Qué hacer ahora y cómo. */
    public static void ahora(ServerPlayer j) {
        int n = Progreso.ver(j, "historia");
        if (n >= PASOS.length) {
            j.displayClientMessage(Component.literal("§6Historia completa. §7Quedan contratos, obras y alarmas, a tu ritmo."), false);
            return;
        }
        j.displayClientMessage(Component.literal("§6Paso " + (n + 1) + " de " + PASOS.length + ": §f" + PASOS[n].meta()), false);
        j.displayClientMessage(Component.literal("§7Cómo: " + PASOS[n].como()), false);
    }

    /** ¿Ya puede pedir la última operación? */
    public static boolean alFinal(ServerPlayer j) {
        return Progreso.ver(j, "historia") == PASOS.length - 1;
    }

    public static List<String> lineas(ServerPlayer j) {
        int n = Progreso.ver(j, "historia");
        return n >= PASOS.length ? List.of() : List.of("Y|0|" + PASOS[n].meta());
    }

    private Historia() { }
}
