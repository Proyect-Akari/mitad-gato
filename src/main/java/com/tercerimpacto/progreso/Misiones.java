package com.tercerimpacto.progreso;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Tablero con tres encargos a la vez; al cobrar uno llega otro. */
final class Misiones {
    /** objetivo: "baja:enemigo" o "entrega:objeto". */
    record Mision(String texto, String objetivo, int cuantos, int xp, int creditos) { }

    private static final Mision[][] TABLERO = {
            { // Combate
                    new Mision("Limpiar el perímetro: Errantes", "baja:errante", 5, 40, 30),
                    new Mision("Cazar Serafines Menores", "baja:serafin", 4, 50, 35),
                    new Mision("Despejar túneles: Rastreros", "baja:rastrero", 4, 45, 35),
                    new Mision("Derribar Drones Némesis", "baja:dron", 2, 50, 40),
                    new Mision("Neutralizar el Ángel Octaedro", "baja:octaedro", 1, 200, 150),
                    new Mision("Neutralizar el Ángel Látigo", "baja:latigo", 1, 180, 140),
                    new Mision("Neutralizar el Ángel Orbital", "baja:orbe", 1, 220, 160),
                    new Mision("Neutralizar el Ángel Zancudo", "baja:zancudo", 1, 250, 180)},
            { // Suministros
                    new Mision("Trigo para la cocina", "entrega:minecraft:wheat", 24, 35, 30),
                    new Mision("Hierro para reparaciones", "entrega:minecraft:iron_ingot", 12, 40, 35),
                    new Mision("Naranjas para la enfermería", "entrega:tercerimpacto:naranja", 6, 45, 40),
                    new Mision("Sal roja para el laboratorio", "entrega:tercerimpacto:sal_roja", 16, 35, 30),
                    new Mision("Cobre para el cableado", "entrega:minecraft:copper_ingot", 20, 35, 30),
                    new Mision("Carbón para calderas", "entrega:minecraft:coal", 24, 30, 25)},
            { // Investigación
                    new Mision("Muestras de núcleo", "entrega:tercerimpacto:fragmento_de_nucleo", 6, 60, 45),
                    new Mision("Componentes recuperados", "entrega:tercerimpacto:componente_electronico", 5, 50, 45),
                    new Mision("Redstone para MAGNUS", "entrega:minecraft:redstone", 24, 40, 35),
                    new Mision("Cristales del Campo L", "entrega:tercerimpacto:cristal_l", 8, 55, 45),
                    new Mision("Cuarzo para sensores", "entrega:minecraft:quartz", 12, 55, 45),
                    new Mision("Un núcleo de Ángel intacto", "entrega:tercerimpacto:nucleo_de_angel", 1, 180, 200)}};

    static int huecos() {
        return TABLERO.length;
    }

    static Mision activa(ServerPlayer j, int hueco) {
        return TABLERO[hueco][Progreso.ver(j, "mis_" + hueco) % TABLERO[hueco].length];
    }

    private static Item objeto(Mision m) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(m.objetivo().substring("entrega:".length())));
    }

    static int avance(ServerPlayer j, int hueco) {
        Mision m = activa(j, hueco);
        if (m.objetivo().startsWith("baja:")) return Math.min(m.cuantos(), Progreso.ver(j, "avance_" + hueco));
        Item item = objeto(m);
        return Math.min(m.cuantos(), j.getInventory().countItem(item));
    }

    static void baja(ServerPlayer j, String enemigo) {
        for (int h = 0; h < huecos(); h++) {
            Mision m = activa(j, h);
            if (m.objetivo().equals("baja:" + enemigo)) {
                Progreso.sumar(j, "avance_" + h, 1);
                if (Progreso.ver(j, "avance_" + h) == m.cuantos()) {
                    j.displayClientMessage(Component.literal("§aEncargo cumplido: " + m.texto() + ". Cóbralo en una consola."), false);
                }
            }
        }
    }

    static void cobrar(ServerPlayer j, int hueco) {
        Mision m = activa(j, hueco);
        if (avance(j, hueco) < m.cuantos()) return;
        if (m.objetivo().startsWith("entrega:")) {
            Item item = objeto(m);
            int falta = m.cuantos();
            var inventario = j.getInventory();
            for (int i = 0; i < inventario.getContainerSize() && falta > 0; i++) {
                ItemStack pila = inventario.getItem(i);
                if (!pila.is(item)) continue;
                int n = Math.min(falta, pila.getCount());
                pila.shrink(n);
                falta -= n;
            }
        }
        siguiente(j, hueco);
        Progreso.sumar(j, "encargos", 1);
        Progreso.premiar(j, m.xp(), m.creditos());
    }

    static void siguiente(ServerPlayer j, int hueco) {
        Progreso.sumar(j, "mis_" + hueco, 1);
        Progreso.poner(j, "avance_" + hueco, 0);
    }

    private Misiones() { }
}
