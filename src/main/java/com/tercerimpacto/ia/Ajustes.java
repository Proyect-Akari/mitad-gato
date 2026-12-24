package com.tercerimpacto.ia;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.neoforged.fml.loading.FMLPaths;

/**
 * La clave de Gemini vive solo en config/tercerimpacto-ia.properties de cada PC.
 * Se relee en cada mensaje: se puede pegar la clave sin reiniciar el juego.
 */
record Ajustes(String clave, String modelo, String url) {
    private static final String PLANTILLA = """
            # IA de los personajes (Google Gemini). Crea tu clave en https://aistudio.google.com/apikey
            # Pegala despues del signo igual y guarda el archivo. No compartas este archivo.
            clave=
            modelo=gemini-3.5-flash-lite
            """;

    static Path archivo() {
        return FMLPaths.CONFIGDIR.get().resolve("tercerimpacto-ia.properties");
    }

    static Ajustes leer() {
        Properties p = new Properties();
        try {
            if (Files.notExists(archivo())) Files.writeString(archivo(), PLANTILLA);
            try (Reader r = Files.newBufferedReader(archivo(), StandardCharsets.UTF_8)) {
                p.load(r);
            }
        } catch (IOException e) {
            // Sin archivo no hay IA; el resto del mod sigue igual.
        }
        String url = "https://generativelanguage.googleapis.com/v1beta/models/";
        String clave = p.getProperty("clave", "").trim();
        // Solo la prueba automática puede apuntar a un servidor de mentira.
        if (System.getenv("TI_PRUEBA") != null && System.getenv("TI_IA_URL") != null) {
            url = System.getenv("TI_IA_URL");
            clave = "prueba";
        }
        String modelo = p.getProperty("modelo", "").trim();
        return new Ajustes(clave, modelo.isEmpty() ? "gemini-3.5-flash-lite" : modelo, url);
    }
}
