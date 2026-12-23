package com.tercerimpacto.dialogo;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.server.level.ServerPlayer;

import com.tercerimpacto.Datos;

/** Tiempos de espera por jugadora (se guardan con la partida). */
public final class Esperas {
    public static long falta(ServerPlayer jugadora, String clave) {
        long hasta = jugadora.getData(Datos.ESPERAS).getOrDefault(clave, 0L);
        return Math.max(0, hasta - jugadora.level().getGameTime());
    }

    public static void poner(ServerPlayer jugadora, String clave, long ticks) {
        Map<String, Long> copia = new HashMap<>(jugadora.getData(Datos.ESPERAS));
        copia.put(clave, jugadora.level().getGameTime() + ticks);
        jugadora.setData(Datos.ESPERAS, copia);
    }

    /** ¿Se puede ahora? Si sí, empieza a contar. */
    public static boolean usar(ServerPlayer jugadora, String clave, long ticks) {
        if (falta(jugadora, clave) > 0) return false;
        poner(jugadora, clave, ticks);
        return true;
    }

    private Esperas() { }
}
