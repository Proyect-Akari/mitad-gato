package com.tercerimpacto.npc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.tercerimpacto.Contenido;

/** Lo que saben fabricar y cómo reconocer cada cosa en la mochila. */
final class Fabricacion {
    private record Parte(String que, int cuantos) { }

    private record Receta(ItemStack sale, List<Parte> partes) { }

    private static final Map<String, Receta> RECETAS = Map.ofEntries(
            Map.entry("tablones", receta(new ItemStack(Items.SPRUCE_PLANKS, 4), new Parte("madera", 1))),
            Map.entry("palos", receta(new ItemStack(Items.STICK, 4), new Parte("tablones", 2))),
            Map.entry("mesa", receta(new ItemStack(Items.CRAFTING_TABLE), new Parte("tablones", 4))),
            Map.entry("cofre", receta(new ItemStack(Items.CHEST), new Parte("tablones", 8))),
            Map.entry("escalera", receta(new ItemStack(Items.LADDER, 3), new Parte("palos", 7))),
            Map.entry("antorchas", receta(new ItemStack(Items.TORCH, 4), new Parte("carbon", 1), new Parte("palos", 1))),
            Map.entry("pan", receta(new ItemStack(Items.BREAD), new Parte("trigo", 3))),
            Map.entry("pico", receta(new ItemStack(Items.STONE_PICKAXE), new Parte("piedra", 3), new Parte("palos", 2))),
            Map.entry("hacha", receta(new ItemStack(Items.STONE_AXE), new Parte("piedra", 3), new Parte("palos", 2))),
            Map.entry("espada", receta(new ItemStack(Items.STONE_SWORD), new Parte("piedra", 2), new Parte("palos", 1))),
            Map.entry("horno", receta(new ItemStack(Items.FURNACE), new Parte("piedra", 8))));

    private static Receta receta(ItemStack sale, Parte... partes) {
        return new Receta(sale, List.of(partes));
    }

    static boolean conoce(String que) {
        return RECETAS.containsKey(que);
    }

    static Predicate<ItemStack> filtro(String que) {
        return switch (que) {
            case "todo", "" -> s -> true;
            case "madera" -> s -> s.is(ItemTags.LOGS);
            case "tablones" -> s -> s.is(ItemTags.PLANKS);
            case "palos" -> s -> s.is(Items.STICK);
            case "piedra" -> s -> s.is(Items.COBBLESTONE) || s.is(Items.STONE) || s.is(Items.COBBLED_DEEPSLATE)
                    || s.is(Contenido.ROCA_PETRIFICADA.get().asItem());
            case "tierra" -> s -> s.is(Items.DIRT) || s.is(Contenido.TIERRA_ROJA.get().asItem())
                    || s.is(Contenido.ARENA_CARMESI.get().asItem());
            case "chatarra" -> s -> s.is(Contenido.CHATARRA.get().asItem()) || s.is(Contenido.VIGA_OXIDADA.get().asItem());
            case "carbon" -> s -> s.is(ItemTags.COALS);
            case "hierro" -> s -> s.is(Items.RAW_IRON) || s.is(Items.IRON_INGOT);
            case "cobre" -> s -> s.is(Items.RAW_COPPER) || s.is(Items.COPPER_INGOT);
            case "trigo" -> s -> s.is(Items.WHEAT);
            case "comida" -> s -> s.has(DataComponents.FOOD);
            default -> {
                Receta r = RECETAS.get(que);
                yield r == null ? s -> false : s -> s.is(r.sale().getItem());
            }
        };
    }

    static int contar(SimpleContainer mochila, Predicate<ItemStack> filtro) {
        int n = 0;
        for (ItemStack s : mochila.getItems()) if (!s.isEmpty() && filtro.test(s)) n += s.getCount();
        return n;
    }

    /** Devuelve null si pudo, o el nombre del material que falta. No gasta nada si falla. */
    static String fabricar(SimpleContainer mochila, String que, int veces) {
        List<ItemStack> antes = mochila.getItems().stream().map(ItemStack::copy).toList();
        for (int i = 0; i < veces; i++) {
            String falta = una(mochila, que);
            if (falta != null) {
                if (i > 0) return null;
                for (int k = 0; k < antes.size(); k++) mochila.setItem(k, antes.get(k).copy());
                return falta;
            }
        }
        return null;
    }

    private static String una(SimpleContainer mochila, String que) {
        Receta r = RECETAS.get(que);
        List<ItemStack> apartado = new ArrayList<>();
        for (Parte parte : r.partes()) {
            Predicate<ItemStack> filtro = filtro(parte.que());
            while (contar(mochila, filtro) < parte.cuantos()) {
                String falta = RECETAS.containsKey(parte.que()) ? una(mochila, parte.que()) : parte.que();
                if (falta != null) {
                    apartado.forEach(mochila::addItem);
                    return falta;
                }
            }
            int quedan = parte.cuantos();
            for (ItemStack s : mochila.getItems()) {
                if (quedan == 0) break;
                if (!s.isEmpty() && filtro.test(s)) {
                    ItemStack sacado = s.split(quedan);
                    quedan -= sacado.getCount();
                    apartado.add(sacado);
                }
            }
        }
        mochila.addItem(r.sale().copy());
        return null;
    }

    private Fabricacion() { }
}
