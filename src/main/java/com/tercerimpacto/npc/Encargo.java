package com.tercerimpacto.npc;

import java.util.UUID;

/** Una cosa por hacer. Sin solicitante es iniciativa propia y no avisa. */
public record Encargo(String tipo, String objetivo, int cantidad, UUID solicitante) {
    public static final int MAXIMO = 32;

    public Encargo {
        cantidad = Math.max(1, Math.min(MAXIMO, cantidad));
    }

    String guardar() {
        return tipo + "|" + objetivo + "|" + cantidad + "|" + (solicitante == null ? "" : solicitante);
    }

    static Encargo leer(String s) {
        String[] p = s.split("\\|", -1);
        return new Encargo(p[0], p[1], Integer.parseInt(p[2]), p[3].isEmpty() ? null : UUID.fromString(p[3]));
    }
}
