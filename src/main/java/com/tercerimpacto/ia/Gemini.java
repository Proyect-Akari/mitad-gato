package com.tercerimpacto.ia;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Llamada a generateContent con lo que trae Java; sin librerías extra. */
final class Gemini {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    record Turno(String de, String texto) { }

    record Accion(String tipo, String objetivo, int cantidad) { }

    record Respuesta(int estado, String dice, List<Accion> acciones) { }

    /** Obliga al modelo a contestar con la forma que el juego entiende. */
    private static final String FORMA = """
            {"type":"OBJECT","properties":{"dice":{"type":"STRING"},"acciones":{"type":"ARRAY","items":{"type":"OBJECT",
            "properties":{"tipo":{"type":"STRING","enum":["construir","juntar","cosechar","fabricar","dar","ir","atacar","seguir",
            "esperar","parar","libre"]},"objetivo":{"type":"STRING"},"cantidad":{"type":"INTEGER"}},
            "required":["tipo"]}}},"required":["dice","acciones"]}
            """;

    static CompletableFuture<Respuesta> pedir(Ajustes a, String sistema, List<Turno> turnos) {
        JsonObject cuerpo = new JsonObject();
        cuerpo.add("systemInstruction", partes(null, sistema));
        JsonArray contenidos = new JsonArray();
        for (Turno t : turnos) contenidos.add(partes(t.de(), t.texto()));
        cuerpo.add("contents", contenidos);
        JsonObject ajustes = new JsonObject();
        ajustes.addProperty("responseMimeType", "application/json");
        ajustes.addProperty("maxOutputTokens", 1024);
        ajustes.add("responseSchema", JsonParser.parseString(FORMA));
        cuerpo.add("generationConfig", ajustes);

        // La clave va en la cabecera, nunca en la dirección ni en el registro.
        HttpRequest pedido = HttpRequest.newBuilder(URI.create(a.url() + a.modelo() + ":generateContent"))
                .timeout(Duration.ofSeconds(25))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", a.clave())
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo.toString(), StandardCharsets.UTF_8))
                .build();
        return HTTP.sendAsync(pedido, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(r -> r.statusCode() == 200 ? leer(r.body()) : new Respuesta(r.statusCode(), "", List.of()));
    }

    private static JsonObject partes(String de, String texto) {
        JsonObject parte = new JsonObject();
        parte.addProperty("text", texto);
        JsonArray lista = new JsonArray();
        lista.add(parte);
        JsonObject o = new JsonObject();
        if (de != null) o.addProperty("role", de);
        o.add("parts", lista);
        return o;
    }

    private static Respuesta leer(String cuerpo) {
        StringBuilder texto = new StringBuilder();
        for (var parte : JsonParser.parseString(cuerpo).getAsJsonObject().getAsJsonArray("candidates").get(0)
                .getAsJsonObject().getAsJsonObject("content").getAsJsonArray("parts")) {
            JsonObject o = parte.getAsJsonObject();
            if (o.has("text") && !(o.has("thought") && o.get("thought").getAsBoolean())) texto.append(o.get("text").getAsString());
        }
        String dice = texto.toString().trim();
        List<Accion> acciones = new ArrayList<>();
        try {
            JsonObject o = JsonParser.parseString(dice).getAsJsonObject();
            dice = o.get("dice").getAsString();
            if (o.has("acciones")) {
                for (var x : o.getAsJsonArray("acciones")) {
                    if (acciones.size() == 6) break;
                    JsonObject ac = x.getAsJsonObject();
                    acciones.add(new Accion(palabra(ac, "tipo"), palabra(ac, "objetivo"),
                            ac.has("cantidad") ? ac.get("cantidad").getAsInt() : 1));
                }
            }
        } catch (RuntimeException e) {
            // Si no vino en el formato pedido, se usa el texto tal cual.
        }
        dice = dice.replaceAll("[\\p{Cntrl}§]+", " ").trim();
        if (dice.length() > 320) dice = dice.substring(0, 320) + "…";
        return new Respuesta(200, dice, acciones);
    }

    /** Solo letras minúsculas: lo que mande el modelo nunca pasa tal cual al juego. */
    private static String palabra(JsonObject o, String campo) {
        if (!o.has(campo) || o.get(campo).isJsonNull()) return "";
        String s = o.get(campo).getAsString().toLowerCase(Locale.ROOT).replaceAll("[^a-zñ]", "");
        return s.length() > 20 ? s.substring(0, 20) : s;
    }

    private Gemini() { }
}
