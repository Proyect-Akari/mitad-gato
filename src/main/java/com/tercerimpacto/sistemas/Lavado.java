package com.tercerimpacto.sistemas;

import java.io.Reader;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import com.tercerimpacto.TercerImpacto;

/** Recetas de lavado, leídas de data/tercerimpacto/lavado/ para poder ajustarlas sin recompilar. */
public final class Lavado {
    public record Receta(Item entrada, Item salida, int segundos, int carbon) { }

    public static Receta de(MinecraftServer servidor, Item entrada) {
        String nombre = BuiltInRegistries.ITEM.getKey(entrada).getPath();
        var recurso = servidor.getResourceManager().getResource(TercerImpacto.id("lavado/" + nombre + ".json"));
        if (recurso.isEmpty()) return null;
        try (Reader lector = recurso.get().openAsReader()) {
            JsonObject o = JsonParser.parseReader(lector).getAsJsonObject();
            Item salida = BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(o.get("salida").getAsString()));
            return new Receta(entrada, salida, o.get("segundos").getAsInt(), o.get("carbon").getAsInt());
        } catch (Exception e) {
            return null;
        }
    }

    private Lavado() { }
}
