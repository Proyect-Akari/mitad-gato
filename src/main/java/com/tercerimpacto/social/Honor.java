package com.tercerimpacto.social;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.tercerimpacto.dialogo.Esperas;
import com.tercerimpacto.progreso.Progreso;

/** Lo que la gente piensa de Akari, de 0 a 100. Se gana y se pierde con lo que hace. */
public final class Honor {
    private static final String[] NOMBRES = {"Paria", "Bajo sospecha", "Conocida", "Respetada", "Querida por todos"};

    public static int ver(ServerPlayer j) {
        return Math.clamp(50 + Progreso.ver(j, "honor"), 0, 100);
    }

    /** 0 paria … 4 querida. */
    public static int nivel(ServerPlayer j) {
        int h = ver(j);
        return h < 20 ? 0 : h < 40 ? 1 : h < 65 ? 2 : h < 85 ? 3 : 4;
    }

    public static String nombre(ServerPlayer j) {
        return NOMBRES[nivel(j)];
    }

    public static void sumar(ServerPlayer j, int n, String porque) {
        int antes = ver(j), nuevo = Math.clamp(antes + n, 0, 100), nivelAntes = nivel(j);
        if (nuevo == antes) return;
        Progreso.poner(j, "honor", nuevo - 50);
        j.displayClientMessage(Component.literal((n > 0 ? "§a▲ Honor +" : "§c▼ Honor ") + (nuevo - antes) + " §7· " + porque), false);
        if (nivel(j) != nivelAntes) j.displayClientMessage(Component.literal("§6En WILLE ahora sos: " + nombre(j)), false);
    }

    /** Lo que se dice por el chat también cuenta. */
    public static void palabras(ServerPlayer j, String texto) {
        String t = java.text.Normalizer.normalize(texto.toLowerCase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        if (t.matches(".*\\b(idiota|imbecil|estupid[oa]|callate|te odio|inutil)\\b.*")) {
            if (Esperas.usar(j, "insulto", 600)) sumar(j, -3, "les hablaste mal");
        } else if (t.matches(".*\\b(gracias|por favor|perdon)\\b.*") && Esperas.usar(j, "cortesia", 6000)) {
            sumar(j, 1, "buenos modales");
        }
    }

    private Honor() { }
}
