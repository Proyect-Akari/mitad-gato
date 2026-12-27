package com.tercerimpacto.social;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLPaths;

import com.tercerimpacto.progreso.Progreso;

/** Álbum de fotos, expedientes (logros) y respaldo del avance. */
public final class Archivo {
    private record Expediente(String titulo, String clave, int meta) { }

    private static final Expediente[] EXPEDIENTES = {
            new Expediente("Primera cosecha limpia", "moral", 1),
            new Expediente("Primer contrato", "con_total", 1),
            new Expediente("Diez contratos", "con_total", 10),
            new Expediente("La primera pared", "obras", 1),
            new Expediente("Aldea en pie", "obras", 5),
            new Expediente("Vuelve la vida", "fauna_vista", 1),
            new Expediente("Alguien escucha", "depositos", 1),
            new Expediente("Cinco lugares en el álbum", "alb_total", 5)};

    public static void foto(ServerPlayer j) {
        String bioma = j.level().getBiome(j.blockPosition()).unwrapKey()
                .map(k -> k.identifier().getPath()).orElse("desconocido");
        if (Progreso.ver(j, "alb_" + bioma) == 0) {
            Progreso.sumar(j, "alb_total", 1);
            j.displayClientMessage(Component.literal("§eNueva página en el álbum: " + bioma.replace('_', ' ')), false);
        }
        Progreso.sumar(j, "alb_" + bioma, 1);
    }

    public static void album(ServerPlayer j) {
        var datos = j.getData(Progreso.DATOS);
        j.displayClientMessage(Component.literal("§6Álbum · " + Progreso.ver(j, "alb_total") + " lugares"), false);
        datos.entrySet().stream().filter(e -> e.getKey().startsWith("alb_") && !e.getKey().equals("alb_total"))
                .forEach(e -> j.displayClientMessage(Component.literal("§7 · " + e.getKey().substring(4).replace('_', ' ')
                        + ": " + e.getValue() + " fotos"), false));
    }

    public static void expedientes(ServerPlayer j) {
        for (int i = 0; i < EXPEDIENTES.length; i++) {
            var x = EXPEDIENTES[i];
            j.displayClientMessage(Component.literal((Progreso.ver(j, x.clave()) >= x.meta() ? "§a✔ " : "§8· ")
                    + String.format(Locale.ROOT, "Expediente %02d: ", i + 1) + x.titulo()), false);
        }
    }

    public static void tick(ServerPlayer j) {
        for (int i = 0; i < EXPEDIENTES.length; i++) {
            var x = EXPEDIENTES[i];
            if (Progreso.ver(j, "exp_" + i) == 1 || Progreso.ver(j, x.clave()) < x.meta()) continue;
            Progreso.poner(j, "exp_" + i, 1);
            j.displayClientMessage(Component.literal("§6Expediente " + (i + 1) + " archivado: §f" + x.titulo()), false);
            j.giveExperiencePoints(40);
        }
    }

    /** Copia legible del avance en config/tercerimpacto-respaldos. */
    public static void respaldar(ServerPlayer j, int capitulo) {
        try {
            var carpeta = FMLPaths.CONFIGDIR.get().resolve("tercerimpacto-respaldos");
            Files.createDirectories(carpeta);
            Files.writeString(carpeta.resolve(j.getUUID() + "-capitulo" + capitulo + ".txt"),
                    j.getData(Progreso.DATOS).toString().replace(", ", "\n"));
        } catch (IOException e) {
            com.mojang.logging.LogUtils.getLogger().warn("No se pudo respaldar el avance", e);
        }
    }

    private Archivo() { }
}
