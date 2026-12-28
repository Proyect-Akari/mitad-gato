package com.tercerimpacto.social;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;

/** El hilo que une todo: arca, cosechas, contratos, aldea y expediente. */
public final class Historia {
    private record Paso(String meta, String clave, int valor, Rol quien, String mensaje) { }

    private static final Paso[] PASOS = {
            new Paso("Subí al arca y recibí tu tarjeta", "tarjeta_dada", 1, Rol.MISATO, "Ya tenés tarjeta. Ahora demostrá para qué servís: traé algo vivo."),
            new Paso("Mostrá una cosecha limpia", "moral", 1, Rol.MISATO, "No pensé que iba a ver eso otra vez. La aldea necesita manos."),
            new Paso("Cumplí un contrato", "con_total", 1, Rol.MISATO, "Cumplís. Empiezan a hablar bien de vos. Levantemos algo que dure."),
            new Paso("Construí la primera obra (/aldea)", "obras", 1, Rol.RITSUKO, "Vi la torre. Hay cosas en mi laboratorio que deberías saber y no sé contarte."),
            new Paso("Encontrá tres piezas del expediente", "secreto", 3, Rol.ASUKA, "Estás metiendo la nariz donde quema. ...Si vas a seguir, no te dejes agarrar."),
            new Paso("Levantá tres obras", "obras", 3, Rol.MARI, "¡Gatita constructora! La gente ya duerme tranquila. ¿Y vos?"),
            new Paso("Completá el expediente", "secreto", 7, Rol.RITSUKO, "Ya sabés todo. No te pido que me perdones. Te pido que cenes conmigo."),
            new Paso("Completá la aldea", "obras", 5, Rol.MISATO, "Aldea en pie. Catorce años esperando decirlo: esto es una casa.")};

    public static void tick(ServerPlayer j) {
        int n = Progreso.ver(j, "historia");
        if (n >= PASOS.length || Progreso.ver(j, PASOS[n].clave()) < PASOS[n].valor()) return;
        Progreso.poner(j, "historia", n + 1);
        Mensajes.recibir(j, PASOS[n].quien(), PASOS[n].mensaje());
        Progreso.premiar(j, 60, 40);
        j.giveExperiencePoints(50);
        if (n + 1 == PASOS.length) j.displayClientMessage(Component.literal("§6§lFin del primer hilo. WILLE es tu casa."), false);
    }

    public static List<String> lineas(ServerPlayer j) {
        int n = Progreso.ver(j, "historia");
        return n >= PASOS.length ? List.of() : List.of("Y|0|" + PASOS[n].meta());
    }

    private Historia() { }
}
