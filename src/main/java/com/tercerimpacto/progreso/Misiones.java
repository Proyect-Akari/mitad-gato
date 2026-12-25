package com.tercerimpacto.progreso;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** La campaña y seis tableros de encargos que se renuevan al cobrarlos. */
final class Misiones {
    /** objetivo: "baja:", "entrega:", "accion:" o "bioma:" (segundos dentro). */
    record Mision(String texto, String objetivo, int cuantos, int xp, int creditos) { }

    static final int CAMPANA = 0;
    static final String[] TITULOS = {"CAMPAÑA", "Combate", "Suministros", "Investigación", "Laboratorio", "Exploración", "Vida en el arca"};

    private static final Mision[][] TABLERO = {
            {
                    new Mision("Despertar: junta madera", "entrega:minecraft:oak_log", 8, 20, 15),
                    new Mision("Volver al mundo: camina el Páramo", "bioma:tercerimpacto:paramo_rojo", 60, 30, 20),
                    new Mision("Sube a bordo del arca", "accion:abordo", 30, 30, 20),
                    new Mision("Primer informe: repara un sistema", "accion:reparar", 1, 40, 30),
                    new Mision("Primer contacto: Errantes", "baja:errante", 3, 50, 40),
                    new Mision("Aprende a destilar", "accion:destilar", 3, 40, 30),
                    new Mision("Tu primera solución", "accion:sintetizar", 1, 50, 40),
                    new Mision("Conéctate a la cápsula", "accion:sincro", 1, 60, 40),
                    new Mision("Muestras para Ritsuko", "entrega:tercerimpacto:fragmento_de_nucleo", 5, 70, 50),
                    new Mision("Mejora tu cuerpo en el laboratorio", "accion:mejora", 1, 70, 40),
                    new Mision("La ciudad que se hundió: Tokio-3", "bioma:tercerimpacto:ruinas_tokio3", 90, 80, 60),
                    new Mision("Silencia los drones", "baja:dron", 2, 90, 70),
                    new Mision("Manda un escuadrón y recíbelo", "accion:expedicion", 1, 90, 70),
                    new Mision("Patrón azul: el Octaedro", "baja:octaedro", 1, 250, 200),
                    new Mision("El bosque que volvió a crecer", "bioma:tercerimpacto:bosque_recuperado", 120, 90, 70),
                    new Mision("Prepara un Disruptor A.T.", "accion:crear:disruptor_at", 1, 150, 100),
                    new Mision("Patrón azul: el Látigo", "baja:latigo", 1, 280, 220),
                    new Mision("El corazón vitrificado", "bioma:tercerimpacto:nucleo_vitrificado", 120, 150, 100),
                    new Mision("Patrón azul: el Orbe", "baja:orbe", 1, 320, 250),
                    new Mision("El que camina: Zancudo", "baja:zancudo", 1, 400, 300),
                    new Mision("Mantén a flote el arca: 10 reparaciones", "accion:reparar", 10, 300, 250),
                    new Mision("El último envío: núcleos", "entrega:tercerimpacto:nucleo_de_angel", 3, 600, 500)},
            {
                    new Mision("Limpiar el perímetro", "baja:errante", 5, 40, 30),
                    new Mision("Cazar Serafines", "baja:serafin", 4, 50, 35),
                    new Mision("Despejar túneles", "baja:rastrero", 4, 45, 35),
                    new Mision("Derribar drones", "baja:dron", 2, 50, 40),
                    new Mision("Horda de Errantes", "baja:errante", 15, 120, 90),
                    new Mision("Cielo despejado", "baja:serafin", 12, 130, 100),
                    new Mision("Nido subterráneo", "baja:rastrero", 12, 120, 90),
                    new Mision("Enjambre Némesis", "baja:dron", 8, 160, 120),
                    new Mision("Octaedro reincidente", "baja:octaedro", 1, 200, 150),
                    new Mision("Látigo reincidente", "baja:latigo", 1, 180, 140),
                    new Mision("Orbe reincidente", "baja:orbe", 1, 220, 160),
                    new Mision("Zancudo reincidente", "baja:zancudo", 1, 250, 180),
                    new Mision("Zombis del Páramo", "baja:zombie", 12, 40, 30),
                    new Mision("Arqueros en ruinas", "baja:skeleton", 10, 45, 35),
                    new Mision("Telarañas en bodega", "baja:spider", 10, 35, 28),
                    new Mision("Desactivar creepers", "baja:creeper", 8, 55, 45),
                    new Mision("Cazar Endermen", "baja:enderman", 4, 70, 55),
                    new Mision("Plaga de limos", "baja:slime", 10, 40, 30),
                    new Mision("Brujas del Embalse", "baja:witch", 3, 65, 50),
                    new Mision("Asedio: Errantes en masa", "baja:errante", 30, 260, 200),
                    new Mision("Ahogados del embalse", "baja:drowned", 8, 50, 40),
                    new Mision("Husks del desierto rojo", "baja:husk", 8, 45, 35)},
            {
                    new Mision("Trigo para la cocina", "entrega:minecraft:wheat", 24, 35, 30),
                    new Mision("Hierro de reparación", "entrega:minecraft:iron_ingot", 12, 40, 35),
                    new Mision("Naranjas a enfermería", "entrega:tercerimpacto:naranja", 6, 45, 40),
                    new Mision("Sal roja al laboratorio", "entrega:tercerimpacto:sal_roja", 16, 35, 30),
                    new Mision("Cobre para cableado", "entrega:minecraft:copper_ingot", 20, 35, 30),
                    new Mision("Carbón para calderas", "entrega:minecraft:coal", 24, 30, 25),
                    new Mision("Patatas", "entrega:minecraft:potato", 24, 30, 28),
                    new Mision("Zanahorias", "entrega:minecraft:carrot", 24, 30, 28),
                    new Mision("Remolachas", "entrega:minecraft:beetroot", 16, 32, 28),
                    new Mision("Pescado fresco", "entrega:minecraft:cod", 10, 35, 32),
                    new Mision("Salmón", "entrega:minecraft:salmon", 8, 38, 34),
                    new Mision("Pan para la tripulación", "entrega:minecraft:bread", 16, 40, 35),
                    new Mision("Carne ahumada", "entrega:minecraft:cooked_beef", 10, 42, 38),
                    new Mision("Huevos", "entrega:minecraft:egg", 8, 30, 25),
                    new Mision("Leña seca", "entrega:minecraft:oak_log", 32, 28, 22),
                    new Mision("Lana para mantas", "entrega:minecraft:white_wool", 12, 30, 26),
                    new Mision("Cuero para botas", "entrega:minecraft:leather", 10, 36, 30),
                    new Mision("Vidrio para ventanales", "entrega:minecraft:glass", 24, 30, 25),
                    new Mision("Calabazas", "entrega:minecraft:pumpkin", 12, 32, 28),
                    new Mision("Sandías", "entrega:minecraft:melon_slice", 32, 30, 26),
                    new Mision("Azúcar", "entrega:minecraft:sugar", 20, 30, 26),
                    new Mision("Papel de informes", "entrega:minecraft:paper", 20, 30, 26),
                    new Mision("Cuerdas", "entrega:minecraft:string", 16, 30, 25),
                    new Mision("Pólvora", "entrega:minecraft:gunpowder", 12, 45, 40)},
            {
                    new Mision("Muestras de núcleo", "entrega:tercerimpacto:fragmento_de_nucleo", 6, 60, 45),
                    new Mision("Componentes recuperados", "entrega:tercerimpacto:componente_electronico", 5, 50, 45),
                    new Mision("Redstone para MAGNUS", "entrega:minecraft:redstone", 24, 40, 35),
                    new Mision("Cristales del Campo L", "entrega:tercerimpacto:cristal_l", 8, 55, 45),
                    new Mision("Cuarzo para sensores", "entrega:minecraft:quartz", 12, 55, 45),
                    new Mision("Núcleo de Ángel intacto", "entrega:tercerimpacto:nucleo_de_angel", 1, 180, 200),
                    new Mision("Lapislázuli para pantallas", "entrega:minecraft:lapis_lazuli", 20, 40, 35),
                    new Mision("Oro para contactos", "entrega:minecraft:gold_ingot", 10, 55, 50),
                    new Mision("Diamantes para lentes", "entrega:minecraft:diamond", 4, 120, 110),
                    new Mision("Amatista resonante", "entrega:minecraft:amethyst_shard", 12, 50, 40),
                    new Mision("Ojos de araña", "entrega:minecraft:spider_eye", 8, 40, 35),
                    new Mision("Polvo luminoso", "entrega:minecraft:glowstone_dust", 16, 55, 45),
                    new Mision("Perlas de ender", "entrega:minecraft:ender_pearl", 4, 80, 70),
                    new Mision("Obsidiana", "entrega:minecraft:obsidian", 8, 70, 60),
                    new Mision("Esmeraldas de archivo", "entrega:minecraft:emerald", 6, 80, 75)},
            {
                    new Mision("Destila agua", "accion:destilar", 6, 35, 30),
                    new Mision("Centrifuga muestras", "accion:centrifugar", 6, 40, 35),
                    new Mision("Produce 5 soluciones", "accion:sintetizar", 5, 70, 55),
                    new Mision("Producción en serie: 20", "accion:sintetizar", 20, 220, 170),
                    new Mision("Reserva de Anti-L", "accion:crear:solucion_anti_l", 4, 60, 50),
                    new Mision("Calmantes para la guardia", "accion:crear:calmante", 4, 55, 45),
                    new Mision("Sueros para el frente", "accion:crear:suero_regenerativo", 3, 80, 65),
                    new Mision("Antídotos", "accion:crear:antidoto", 3, 65, 55),
                    new Mision("Estimulantes felinos", "accion:crear:estimulante_felino", 3, 60, 50),
                    new Mision("Coagulante de campaña", "accion:crear:coagulante", 3, 65, 55),
                    new Mision("Gel contra incendios", "accion:crear:gel_ignifugo", 3, 70, 60),
                    new Mision("LCL purificado", "accion:crear:lcl_purificado", 2, 90, 75),
                    new Mision("Tónicos de fuerza", "accion:crear:tonico_de_fuerza", 3, 85, 70),
                    new Mision("Suero barrera", "accion:crear:suero_barrera", 2, 110, 90),
                    new Mision("Gotas de pluma", "accion:crear:gotas_de_pluma", 3, 70, 55),
                    new Mision("Gotas nocturnas", "accion:crear:gotas_nocturnas", 3, 55, 45),
                    new Mision("Arma química: Disruptor", "accion:crear:disruptor_at", 2, 180, 140),
                    new Mision("Sincronía embotellada", "accion:crear:suero_de_sincronia", 1, 200, 160),
                    new Mision("Investiga 3 mejoras", "accion:mejora", 3, 150, 100)},
            {
                    new Mision("Recupera una caja negra", "accion:hallazgo", 1, 60, 50),
                    new Mision("Tres registros perdidos", "accion:hallazgo", 3, 180, 140),
                    new Mision("Patrulla del Páramo Rojo", "bioma:tercerimpacto:paramo_rojo", 180, 45, 35),
                    new Mision("Vigilancia de la aldea", "bioma:tercerimpacto:aldea_wille", 180, 35, 30),
                    new Mision("Ruinas de Tokio-3", "bioma:tercerimpacto:ruinas_tokio3", 180, 60, 50),
                    new Mision("Campos de cristal", "bioma:tercerimpacto:campos_de_cristal", 150, 65, 55),
                    new Mision("Muestreo en el Embalse", "bioma:tercerimpacto:embalse", 150, 55, 45),
                    new Mision("Bosque recuperado", "bioma:tercerimpacto:bosque_recuperado", 180, 45, 35),
                    new Mision("Núcleo vitrificado", "bioma:tercerimpacto:nucleo_vitrificado", 150, 100, 80),
                    new Mision("Larga marcha por el Páramo", "bioma:tercerimpacto:paramo_rojo", 600, 140, 110),
                    new Mision("Cartografiar Tokio-3", "bioma:tercerimpacto:ruinas_tokio3", 600, 170, 130),
                    new Mision("Vivir en el bosque", "bioma:tercerimpacto:bosque_recuperado", 900, 160, 120),
                    new Mision("Guardia en el núcleo", "bioma:tercerimpacto:nucleo_vitrificado", 480, 230, 180),
                    new Mision("Cristales al anochecer", "bioma:tercerimpacto:campos_de_cristal", 420, 150, 120)},
            {
                    new Mision("Turno de mantenimiento", "accion:reparar", 3, 60, 50),
                    new Mision("Ingeniera jefe", "accion:reparar", 8, 160, 130),
                    new Mision("Guardia a bordo", "accion:abordo", 300, 45, 35),
                    new Mision("Media jornada a bordo", "accion:abordo", 1200, 120, 90),
                    new Mision("Cocina del turno", "accion:cocinar", 4, 35, 30),
                    new Mision("Rancho para todos", "accion:cocinar", 15, 100, 80),
                    new Mision("Entrenamiento de piloto", "accion:sincro", 2, 80, 60),
                    new Mision("Semana de sincronía", "accion:sincro", 6, 220, 160),
                    new Mision("Escuadrón en marcha", "accion:expedicion", 2, 70, 60),
                    new Mision("Veterana de expediciones", "accion:expedicion", 8, 260, 210),
                    new Mision("Higiene de a bordo", "accion:ducha", 3, 25, 20),
                    new Mision("Descansa como se debe", "accion:dormir", 3, 30, 20),
                    new Mision("Compra en intendencia", "accion:comprar", 5, 40, 30),
                    new Mision("Carga las baterías", "accion:energia", 5, 60, 50)}};

    static int huecos() {
        return TABLERO.length;
    }

    static int total(int hueco) {
        return TABLERO[hueco].length;
    }

    static boolean terminada(ServerPlayer j, int hueco) {
        return hueco == CAMPANA && Progreso.ver(j, "mis_" + hueco) >= TABLERO[hueco].length;
    }

    static Mision activa(ServerPlayer j, int hueco) {
        int n = Progreso.ver(j, "mis_" + hueco);
        return TABLERO[hueco][hueco == CAMPANA ? Math.min(n, TABLERO[hueco].length - 1) : n % TABLERO[hueco].length];
    }

    private static Item objeto(Mision m) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(m.objetivo().substring("entrega:".length())));
    }

    static int avance(ServerPlayer j, int hueco) {
        Mision m = activa(j, hueco);
        int n = m.objetivo().startsWith("entrega:") ? j.getInventory().countItem(objeto(m)) : Progreso.ver(j, "avance_" + hueco);
        return Math.min(m.cuantos(), n);
    }

    static void evento(ServerPlayer j, String objetivo, int n) {
        for (int h = 0; h < huecos(); h++) {
            if (terminada(j, h)) continue;
            Mision m = activa(j, h);
            int antes = Progreso.ver(j, "avance_" + h);
            if (!m.objetivo().equals(objetivo) || antes >= m.cuantos()) continue;
            Progreso.poner(j, "avance_" + h, antes + n);
            if (antes + n >= m.cuantos()) {
                j.displayClientMessage(Component.literal("§aEncargo cumplido: " + m.texto() + ". Cóbralo en una consola."), false);
            }
        }
    }

    static void cobrar(ServerPlayer j, int hueco) {
        if (terminada(j, hueco)) return;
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

    private static final java.util.Map<java.util.UUID, String> VISTO = new java.util.HashMap<>();

    /** Muestra el objetivo de la campaña sobre la barra cada vez que cambia. */
    static void recordar(ServerPlayer j) {
        if (terminada(j, CAMPANA)) return;
        Mision m = activa(j, CAMPANA);
        int n = avance(j, CAMPANA);
        String estado = m.texto() + " (" + n + "/" + m.cuantos() + ")";
        if (estado.equals(VISTO.put(j.getUUID(), estado))) return;
        j.displayClientMessage(Component.literal((n >= m.cuantos() ? "§aCobralo en una consola: " : "§6Objetivo: §r") + estado), true);
    }

    static void siguiente(ServerPlayer j, int hueco) {
        Progreso.sumar(j, "mis_" + hueco, 1);
        Progreso.poner(j, "avance_" + hueco, 0);
    }

    private Misiones() { }
}
