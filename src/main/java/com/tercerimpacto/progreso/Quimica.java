package com.tercerimpacto.progreso;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.food.FoodProperties;

import com.tercerimpacto.Contenido;

/** Reactivos y soluciones del laboratorio. */
public final class Quimica {
    private static final String[] REACTIVOS = {"agua_destilada", "solvente_lcl", "extracto_vegetal", "sal_refinada", "concentrado_de_nucleo", "catalizador"};
    private static final String[] SOLUCIONES = {"solucion_anti_l", "calmante", "suero_regenerativo", "estimulante_felino", "gotas_nocturnas", "coagulante", "gel_ignifugo", "lcl_purificado", "tonico_de_fuerza", "antidoto", "suero_barrera", "gotas_de_pluma", "disruptor_at", "suero_de_sincronia"};

    public static void cargar() {
        for (String id : REACTIVOS) Contenido.ITEMS.registerSimpleItem(id);
        for (String id : SOLUCIONES) {
            Contenido.ITEMS.registerItem(id, p -> new SolucionItem(p, id),
                    () -> new Item.Properties().stacksTo(16).food(
                            new FoodProperties.Builder().alwaysEdible().build(), Consumables.DEFAULT_DRINK));
        }
    }

    private Quimica() { }
}
