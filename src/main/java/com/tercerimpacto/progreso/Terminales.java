package com.tercerimpacto.progreso;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import com.tercerimpacto.Datos;
import com.tercerimpacto.campo.CampoL;
import com.tercerimpacto.cordura.Cordura;
import com.tercerimpacto.mueble.Mueble;

/** Contenido y órdenes de cada aparato con pantalla. Todo se decide en el servidor. */
public final class Terminales {
    private static final Map<UUID, BlockPos> ABIERTAS = new HashMap<>();

    public static String de(Mueble m) {
        return switch (m) {
            case CONSOLA, MESA_TACTICA -> "misiones";
            case ANALIZADOR, MICROSCOPIO -> "investigacion";
            case DESTILADOR -> "destilador";
            case CENTRIFUGA -> "centrifuga";
            case SINTETIZADOR -> "sintesis";
            case SERVIDOR, PANTALLA -> "nave";
            case MONITOR -> "bestiario";
            case RADIO -> "expediciones";
            case CAPSULA -> "sincro";
            case GENERADOR -> "energia";
            case CAJA_MILITAR -> "intendencia";
            case RACIONES -> "cocina";
            default -> null;
        };
    }

    public static void registrarPaquetes(RegisterPayloadHandlersEvent evento) {
        var registro = evento.registrar("1");
        registro.playToClient(TerminalPayload.TYPE, TerminalPayload.CODEC);
        registro.playToClient(DiarioPayload.TYPE, DiarioPayload.CODEC);
        registro.playToServer(OrdenTerminalPayload.TYPE, OrdenTerminalPayload.CODEC, (paquete, contexto) -> {
            if (contexto.player() instanceof ServerPlayer j) ordenar(j, paquete);
        });
    }

    public static void abrir(ServerPlayer j, String terminal, BlockPos pos) {
        ABIERTAS.put(j.getUUID(), pos.immutable());
        j.level().playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.6F, 1.7F);
        enviar(j, terminal);
    }

    private static void ordenar(ServerPlayer j, OrdenTerminalPayload p) {
        if (p.terminal().equals("misato")) {
            com.tercerimpacto.social.Entrevista.responder(j, p.valor());
            return;
        }
        if (p.terminal().equals("arranque")) {
            com.tercerimpacto.mundo.Unidades.arranco(j, p.valor());
            return;
        }
        if (p.terminal().equals("unidad")) {
            com.tercerimpacto.mundo.Unidades.orden(j, p.accion());
            return;
        }
        if (p.terminal().equals("precision")) {
            com.tercerimpacto.supervivencia.Reciclaje.resolver(j, p.valor() == 1);
            return;
        }
        if (p.terminal().equals("teclado")) {
            com.tercerimpacto.sistemas.PuertaBlindadaBlock.marcar(j, p.accion(), p.valor());
            return;
        }
        if (p.terminal().equals("trabajo")) {
            com.tercerimpacto.sistemas.PuestoBlock.cobrar(j, p.valor());
            return;
        }
        if (p.terminal().equals("portatil")) {
            if (j.getInventory().contains(s -> s.is(com.tercerimpacto.sistemas.Sistemas.PORTATIL.get()))) {
                com.tercerimpacto.sistemas.Portatil.abrir(j, Math.max(0, Math.min(5, p.valor())));
            }
            return;
        }
        BlockPos pos = ABIERTAS.get(j.getUUID());
        if (pos == null || !pos.closerToCenterThan(j.position(), 10)) return;
        String a = p.accion();
        if (a.equals("pagina")) {
            Progreso.poner(j, "pag_" + p.terminal(), p.valor());
            enviar(j, p.terminal());
            return;
        }
        switch (p.terminal()) {
            case "destilador", "centrifuga", "sintesis" -> preparar(j, p.terminal(), p.valor());
            case "misiones" -> {
                int h = Math.clamp(p.valor(), 0, Misiones.huecos() - 1);
                if (a.equals("cobrar")) Misiones.cobrar(j, h);
                if (a.equals("cambiar") && h != Misiones.CAMPANA && pagar(j, 10)) Misiones.siguiente(j, h);
            }
            case "investigacion" -> investigar(j, a);
            case "nave" -> reparar(j, a);
            case "expediciones" -> expedicion(j, a);
            case "sincro" -> sincronizar(j, a, p.valor());
            case "energia" -> energia(j, a);
            case "intendencia" -> comprar(j, p.valor());
            case "cocina" -> cocinar(j, a);
            default -> {
                return;
            }
        }
        if (!(p.terminal().equals("sincro") && a.equals("empezar"))) enviar(j, p.terminal());
    }

    // ===== Utilidades =====

    private static Item objeto(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static String nombre(String id) {
        return "{" + id + "}"; // el cliente lo traduce a su idioma
    }

    private static boolean tiene(ServerPlayer j, Object[] costo) {
        for (int i = 0; i < costo.length; i += 2) {
            if (j.getInventory().countItem(objeto((String) costo[i])) < (Integer) costo[i + 1]) return false;
        }
        return true;
    }

    private static boolean consumir(ServerPlayer j, Object[] costo) {
        if (!tiene(j, costo)) return false;
        for (int i = 0; i < costo.length; i += 2) {
            Item item = objeto((String) costo[i]);
            int falta = (Integer) costo[i + 1];
            var inv = j.getInventory();
            for (int s = 0; s < inv.getContainerSize() && falta > 0; s++) {
                if (!inv.getItem(s).is(item)) continue;
                int n = Math.min(falta, inv.getItem(s).getCount());
                inv.getItem(s).shrink(n);
                falta -= n;
            }
        }
        return true;
    }

    private static String lista(Object[] costo) {
        StringBuilder t = new StringBuilder();
        for (int i = 0; i < costo.length; i += 2) {
            if (i > 0) t.append(" + ");
            t.append(costo[i + 1]).append(' ').append(nombre((String) costo[i]));
        }
        return t.toString();
    }

    private static void dar(ServerPlayer j, String id, int n) {
        j.getInventory().placeItemBackInInventory(new ItemStack(objeto(id), n));
    }

    private static boolean pagar(ServerPlayer j, int creditos) {
        if (Progreso.ver(j, "creditos") < creditos) return false;
        Progreso.sumar(j, "creditos", -creditos);
        return true;
    }

    private static final String TI = "tercerimpacto:", MC = "minecraft:";

    // ===== Investigación =====

    private static final String[][] MEJORAS = {
            {"vida", "Vitalidad", "+1 corazón por nivel"},
            {"campo", "Penetración A.T.", "+25 % de daño al campo por nivel"},
            {"filtro", "Piel filtrante", "la contaminación sube más lento"},
            {"mente", "Estabilidad mental", "recupera cordura cada minuto"},
            {"agil", "Reflejos felinos", "+velocidad"}};

    private static Object[] costoMejora(int nivel) {
        if (nivel >= 3) return new Object[] {TI + "fragmento_de_nucleo", 4 + nivel * 2, TI + "nucleo_de_angel", 1};
        return new Object[] {TI + "fragmento_de_nucleo", 3 + nivel * 3, TI + "componente_electronico", 1 + nivel};
    }

    private static void investigar(ServerPlayer j, String a) {
        if (a.equals("sal")) {
            if (consumir(j, new Object[] {TI + "sal_roja", 4})) dar(j, TI + "componente_electronico", 1);
            return;
        }
        for (String[] m : MEJORAS) {
            int nivel = Progreso.ver(j, "mej_" + m[0]);
            if (m[0].equals(a) && nivel < 5 && consumir(j, costoMejora(nivel))) {
                Progreso.sumar(j, "mej_" + a, 1);
                Misiones.evento(j, "accion:mejora", 1);
                Progreso.premiar(j, 30 + nivel * 20, 0);
            }
        }
    }

    // ===== Química: producto, cantidad, nivel necesario, ingredientes =====

    private static final Object[][] DESTILADOS = {
            {"agua_destilada", 3, 0, new Object[] {MC + "glass_bottle", 3, MC + "coal", 1}},
            {"solvente_lcl", 2, 1, new Object[] {TI + "agua_destilada", 2, MC + "redstone", 2, MC + "copper_ingot", 1}},
            {"sal_refinada", 2, 0, new Object[] {TI + "sal_roja", 4}},
            {"catalizador", 1, 2, new Object[] {MC + "glowstone_dust", 2, MC + "redstone", 2, MC + "quartz", 2}}};

    private static final Object[][] CENTRIFUGADOS = {
            {"extracto_vegetal", 2, 0, new Object[] {MC + "wheat_seeds", 8, MC + "sugar", 1}},
            {"extracto_vegetal", 3, 0, new Object[] {TI + "naranja", 2}},
            {"extracto_vegetal", 2, 0, new Object[] {MC + "carrot", 4}},
            {"concentrado_de_nucleo", 1, 1, new Object[] {TI + "fragmento_de_nucleo", 3}}};

    private static final Object[][] SINTESIS = {
            {"calmante", 1, 0, new Object[] {TI + "agua_destilada", 1, TI + "extracto_vegetal", 1}},
            {"solucion_anti_l", 1, 0, new Object[] {TI + "agua_destilada", 1, TI + "sal_refinada", 2}},
            {"gotas_nocturnas", 1, 0, new Object[] {TI + "agua_destilada", 1, MC + "carrot", 2, MC + "glowstone_dust", 1}},
            {"antidoto", 1, 1, new Object[] {TI + "agua_destilada", 1, TI + "extracto_vegetal", 2, MC + "spider_eye", 1}},
            {"estimulante_felino", 1, 1, new Object[] {TI + "solvente_lcl", 1, MC + "sugar", 3, TI + "extracto_vegetal", 1}},
            {"gotas_de_pluma", 1, 1, new Object[] {TI + "agua_destilada", 1, MC + "feather", 3}},
            {"suero_regenerativo", 1, 2, new Object[] {TI + "solvente_lcl", 1, TI + "extracto_vegetal", 2, MC + "gold_ingot", 1}},
            {"coagulante", 1, 2, new Object[] {TI + "solvente_lcl", 1, TI + "sal_refinada", 2, MC + "iron_ingot", 1}},
            {"gel_ignifugo", 1, 2, new Object[] {TI + "solvente_lcl", 1, MC + "slime_ball", 2}},
            {"lcl_purificado", 1, 3, new Object[] {TI + "solvente_lcl", 3, TI + "catalizador", 1}},
            {"tonico_de_fuerza", 1, 3, new Object[] {TI + "concentrado_de_nucleo", 1, TI + "extracto_vegetal", 2}},
            {"suero_barrera", 1, 3, new Object[] {TI + "concentrado_de_nucleo", 1, MC + "gold_ingot", 3, TI + "catalizador", 1}},
            {"disruptor_at", 1, 4, new Object[] {TI + "concentrado_de_nucleo", 2, TI + "catalizador", 2, TI + "solvente_lcl", 1}},
            {"suero_de_sincronia", 1, 5, new Object[] {TI + "concentrado_de_nucleo", 3, TI + "catalizador", 2, TI + "lcl_purificado", 1}}};

    private static Object[][] recetas(String terminal) {
        return switch (terminal) {
            case "destilador" -> DESTILADOS;
            case "centrifuga" -> CENTRIFUGADOS;
            default -> SINTESIS;
        };
    }

    /** Nivel de química: sube cada 6 preparados. */
    private static int quimica(ServerPlayer j) {
        return Math.min(5, Progreso.ver(j, "preparados") / 6);
    }

    private static void preparar(ServerPlayer j, String terminal, int i) {
        Object[][] tabla = recetas(terminal);
        if (i < 0 || i >= tabla.length) return;
        Object[] r = tabla[i];
        if (quimica(j) < (Integer) r[2] || !consumir(j, (Object[]) r[3])) return;
        String id = (String) r[0];
        dar(j, TI + id, (Integer) r[1]);
        Progreso.sumar(j, "preparados", 1);
        Progreso.premiar(j, 3 + (Integer) r[2] * 3, 0);
        if (terminal.equals("destilador")) {
            Misiones.evento(j, "accion:destilar", 1);
            Diario.evento(j, "destilar", 1);
        }
        else if (terminal.equals("centrifuga")) Misiones.evento(j, "accion:centrifugar", 1);
        else {
            Misiones.evento(j, "accion:sintetizar", 1);
            Misiones.evento(j, "accion:crear:" + id, 1);
        }
        j.level().playSound(null, j.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.8F, 1.2F);
    }

    // ===== Sistemas de la nave =====

    private static final String[] NOMBRES_SISTEMA = {"Reactor", "Soporte vital", "Armamento", "Hidroponía", "Comunicaciones"};
    private static final Object[][] REPUESTOS = {
            {MC + "iron_ingot", 4, TI + "componente_electronico", 1},
            {MC + "copper_ingot", 6, MC + "coal", 4},
            {MC + "iron_ingot", 6, MC + "redstone", 4},
            {MC + "wheat", 8, MC + "copper_ingot", 2},
            {MC + "redstone", 8, TI + "componente_electronico", 1}};

    private static void reparar(ServerPlayer j, String a) {
        for (int i = 0; i < Progreso.SISTEMAS.length; i++) {
            String s = Progreso.SISTEMAS[i];
            int antes = Progreso.integridad(j, s);
            if (s.equals(a) && antes <= 80 && consumir(j, REPUESTOS[i])) {
                Progreso.reparar(j, s);
                Misiones.evento(j, "accion:reparar", 1);
                Diario.evento(j, "reparar", 1);
                Progreso.premiar(j, (100 - antes) / 3, (100 - antes) / 4);
            }
        }
    }

    // ===== Expediciones =====

    private record Ruta(String nombre, int segundos, int xp, int creditos, String[] botin) { }

    private static final Ruta[] RUTAS = {
            new Ruta("Ronda corta al Páramo", 300, 20, 20, new String[] {MC + "iron_ingot", MC + "coal", MC + "copper_ingot"}),
            new Ruta("Rescate en las ruinas", 720, 50, 45, new String[] {TI + "componente_electronico", MC + "redstone", TI + "semillas_selladas"}),
            new Ruta("Incursión al Núcleo", 1200, 100, 90, new String[] {TI + "fragmento_de_nucleo", MC + "quartz", TI + "componente_electronico", MC + "diamond"})};

    private static void expedicion(ServerPlayer j, String a) {
        int activa = Progreso.ver(j, "exp_ruta") - 1;
        if (a.startsWith("enviar") && activa < 0) {
            int r = a.charAt(a.length() - 1) - '0';
            if (r < 0 || r >= RUTAS.length || Progreso.rango(j) < r) return;
            Progreso.poner(j, "exp_ruta", r + 1);
            // Con las comunicaciones en buen estado, vuelven antes.
            int tarda = RUTAS[r].segundos() * (Progreso.integridad(j, "comunicaciones") >= 70 ? 4 : 5) / 5;
            Progreso.poner(j, "exp_fin", Progreso.segundos(j) + tarda);
        } else if (a.equals("recibir") && activa >= 0 && Progreso.segundos(j) >= Progreso.ver(j, "exp_fin")) {
            Ruta r = RUTAS[activa];
            for (int i = 0; i < 3 + activa; i++) {
                String id = r.botin()[j.getRandom().nextInt(r.botin().length)];
                dar(j, id, id.endsWith("diamond") ? 1 : 2 + j.getRandom().nextInt(4));
            }
            Progreso.poner(j, "exp_ruta", 0);
            Progreso.premiar(j, r.xp(), r.creditos());
            Misiones.evento(j, "accion:expedicion", 1);
        }
    }

    // ===== Sincronización =====

    private static void sincronizar(ServerPlayer j, String a, int puntos) {
        if (a.equals("empezar")) {
            if (com.tercerimpacto.dialogo.Esperas.usar(j, "prueba_sincro", 12000)) {
                Progreso.poner(j, "sincro_abierta", 1);
                PacketDistributor.sendToPlayer(j, new TerminalPayload("juego_sincro", "", List.of(), List.of(), List.of()));
            } else {
                enviar(j, "sincro");
            }
        } else if (a.equals("resultado") && Progreso.ver(j, "sincro_abierta") == 1) {
            Progreso.poner(j, "sincro_abierta", 0);
            Misiones.evento(j, "accion:sincro", 1);
            int actual = Progreso.ver(j, "sincro");
            int cordura = j.getData(Datos.CORDURA);
            // Con la mente frágil cuesta más; un buen resultado siempre suma.
            int gana = Math.clamp(puntos, 0, 100) / 12 - (cordura < 40 ? 3 : 0);
            Progreso.poner(j, "sincro", Math.clamp(actual + gana, 0, 100));
            Progreso.premiar(j, Math.max(0, gana) * 4, 0);
            if (puntos < 30) Cordura.sumar(j, -8);
        }
    }

    // ===== Energía y suministros =====

    private static void energia(ServerPlayer j, String a) {
        if (a.equals("baterias") && consumir(j, new Object[] {TI + "componente_electronico", 1, MC + "redstone", 2})) {
            Misiones.evento(j, "accion:energia", 1);
            dar(j, TI + "bateria_cargada", Progreso.integridad(j, "reactor") >= 70 ? 3 : 2);
        } else if (a.equals("filtro") && consumir(j, new Object[] {MC + "coal", 4, MC + "paper", 2})) {
            var inv = j.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                if (inv.getItem(i).is(com.tercerimpacto.Contenido.FILTRO.get())) inv.getItem(i).setDamageValue(0);
            }
        }
    }

    private record Oferta(String id, int n, int precio, int rango) { }

    private static final Oferta[] TIENDA = {
            new Oferta(TI + "racion_caliente", 2, 12, 0), new Oferta(TI + "te_medicado", 1, 18, 0),
            new Oferta(TI + "filtro_activo", 1, 35, 0), new Oferta(TI + "componente_electronico", 2, 30, 1),
            new Oferta(TI + "bateria_cargada", 3, 45, 1), new Oferta(TI + "cuchillo_progresivo", 1, 140, 1),
            new Oferta(TI + "neutralizador", 1, 90, 2), new Oferta(TI + "traje_de_contencion", 1, 220, 2),
            new Oferta(MC + "diamond", 2, 180, 3), new Oferta(TI + "nucleo_de_angel", 1, 600, 4),
            new Oferta(TI + "municion_9mm", 16, 25, 0), new Oferta(TI + "cartucho_aturdidor", 8, 40, 1),
            new Oferta(TI + "pistola_wille", 1, 120, 1),
            new Oferta(TI + "terminal_portatil", 1, 30, 0), new Oferta(TI + "semillas_de_lechuga", 4, 30, 0),
            new Oferta(TI + "semillas_de_tomate", 4, 40, 0), new Oferta(TI + "bandeja_de_cultivo", 4, 50, 0)};

    private static void comprar(ServerPlayer j, int i) {
        if (i < 0 || i >= TIENDA.length) return;
        Oferta o = TIENDA[i];
        if (Progreso.rango(j) >= o.rango() && pagar(j, o.precio())) {
            dar(j, o.id(), o.n());
            Misiones.evento(j, "accion:comprar", 1);
        }
    }

    private static final Object[][] RECETAS = {
            {"Ración caliente", TI + "racion_caliente", 2, new Object[] {MC + "wheat", 4, MC + "carrot", 1}},
            {"Té medicado", TI + "te_medicado", 1, new Object[] {MC + "sugar", 2, TI + "naranja", 1}},
            {"Pan de tripulación", MC + "bread", 4, new Object[] {MC + "wheat", 8}},
            {"Guiso de la aldea", MC + "rabbit_stew", 1, new Object[] {MC + "potato", 2, MC + "carrot", 2, MC + "bowl", 1}}};

    private static void cocinar(ServerPlayer j, String a) {
        if (a.equals("gratis")) {
            if (com.tercerimpacto.dialogo.Esperas.usar(j, "mueble:raciones", 6000)) dar(j, TI + "racion_caliente", 1);
            return;
        }
        for (int i = 0; i < RECETAS.length; i++) {
            if (a.equals("receta" + i) && consumir(j, (Object[]) RECETAS[i][3])) {
                dar(j, (String) RECETAS[i][1], (Integer) RECETAS[i][2]);
                Misiones.evento(j, "accion:cocinar", 1);
                Diario.evento(j, "cocinar", 1);
            }
        }
    }

    // ===== Pantallas =====

    private static final class Pantalla {
        final List<String> lineas = new ArrayList<>(), botones = new ArrayList<>();
        final List<Integer> valores = new ArrayList<>();

        void linea(String t) {
            lineas.add(t);
        }

        /** orden|etiqueta|1 si se puede pulsar. */
        void boton(String orden, String etiqueta, boolean activo, int valor) {
            botones.add(orden + "|" + etiqueta + "|" + (activo ? 1 : 0));
            valores.add(valor);
        }
    }

    private static int pagina(ServerPlayer j, String terminal, int total, int porPagina) {
        return Math.clamp(Progreso.ver(j, "pag_" + terminal), 0, (total - 1) / porPagina);
    }

    private static void paginas(Pantalla p, int pagina, int total, int porPagina) {
        int ultima = (total - 1) / porPagina;
        if (ultima == 0) return;
        p.boton("pagina", "< Anterior", pagina > 0, Math.max(0, pagina - 1));
        p.boton("pagina", "Siguiente > (" + (pagina + 1) + "/" + (ultima + 1) + ")", pagina < ultima, Math.min(ultima, pagina + 1));
    }

    private static void enviar(ServerPlayer j, String terminal) {
        Pantalla p = new Pantalla();
        String titulo;
        switch (terminal) {
            case "misiones" -> {
                titulo = "OPERACIONES · Encargos";
                p.linea(Progreso.ficha(j));
                p.linea("Encargos cumplidos: " + Progreso.ver(j, "encargos"));
                int pagina = pagina(j, terminal, Misiones.huecos(), 3);
                int desde = pagina * 3, hasta = Math.min(desde + 3, Misiones.huecos());
                for (int h = desde; h < hasta; h++) {
                    if (Misiones.terminada(j, h)) {
                        p.linea("§6" + Misiones.TITULOS[h] + "§r  §acompletada");
                        continue;
                    }
                    var m = Misiones.activa(j, h);
                    p.linea("§6" + Misiones.TITULOS[h] + (h == Misiones.CAMPANA
                            ? " " + (Progreso.ver(j, "mis_0") + 1) + "/" + Misiones.total(h) : "") + "§r");
                    p.linea("  " + m.texto() + (m.objetivo().startsWith("bioma:") || m.objetivo().equals("accion:abordo") ? " (seg.)" : ""));
                    p.linea("  §7" + Misiones.avance(j, h) + "/" + m.cuantos()
                            + (m.objetivo().startsWith("entrega:") ? " {" + m.objetivo().substring(8) + "}" : "")
                            + " · " + m.xp() + " XP, " + m.creditos() + " cr");
                }
                for (int h = desde; h < hasta; h++) {
                    boolean viva = !Misiones.terminada(j, h);
                    p.boton("cobrar", "Cobrar " + Misiones.TITULOS[h], viva
                            && Misiones.avance(j, h) >= Misiones.activa(j, h).cuantos(), h);
                    p.boton("cambiar", h == Misiones.CAMPANA ? "(historia)" : "Cambiar (10 cr)",
                            h != Misiones.CAMPANA && Progreso.ver(j, "creditos") >= 10, h);
                }
                paginas(p, pagina, Misiones.huecos(), 3);
            }
            case "destilador", "centrifuga", "sintesis" -> {
                titulo = terminal.equals("destilador") ? "DESTILADOR" : terminal.equals("centrifuga") ? "CENTRÍFUGA"
                        : "SÍNTESIS · Soluciones";
                p.linea("Química nivel §6" + quimica(j) + "§r/5 · " + Progreso.ver(j, "preparados") + " preparados");
                Object[][] tabla = recetas(terminal);
                int pagina = pagina(j, terminal, tabla.length, 4);
                int desde = pagina * 4, hasta = Math.min(desde + 4, tabla.length);
                for (int i = desde; i < hasta; i++) {
                    Object[] r = tabla[i];
                    boolean sabe = quimica(j) >= (Integer) r[2];
                    p.linea("§6" + nombre(TI + r[0]) + "§r ×" + r[1] + (sabe ? "" : " §c(nivel " + r[2] + ")"));
                    p.linea("  §8" + lista((Object[]) r[3]));
                    p.boton("preparar", nombre(TI + r[0]), sabe && tiene(j, (Object[]) r[3]), i);
                }
                paginas(p, pagina, tabla.length, 4);
            }
            case "investigacion" -> {
                titulo = "LABORATORIO · Investigación";
                p.linea(Progreso.ficha(j));
                for (String[] m : MEJORAS) {
                    int nivel = Progreso.ver(j, "mej_" + m[0]);
                    p.linea("§6" + m[1] + "§r " + nivel + "/5 §7" + m[2]);
                    if (nivel < 5) p.linea("   §8" + lista(costoMejora(nivel)));
                    p.boton(m[0], m[1], nivel < 5 && tiene(j, costoMejora(nivel)), 0);
                }
                p.boton("sal", "4 sal roja > componente", tiene(j, new Object[] {TI + "sal_roja", 4}), 0);
            }
            case "nave" -> {
                titulo = "MAGNUS · Estado del arca";
                p.linea("§7Con todo al 70 % o más, a bordo recuperas salud.");
                for (int i = 0; i < Progreso.SISTEMAS.length; i++) {
                    int v = Progreso.integridad(j, Progreso.SISTEMAS[i]);
                    String color = v >= 70 ? "§a" : v >= 35 ? "§e" : "§c";
                    p.linea(NOMBRES_SISTEMA[i] + "  " + color + "|".repeat(v / 5) + "§8" + "|".repeat(20 - v / 5) + "§r " + v + "%");
                    p.linea("   §8" + lista(REPUESTOS[i]));
                    p.boton(Progreso.SISTEMAS[i], "Reparar " + NOMBRES_SISTEMA[i], v <= 80 && tiene(j, REPUESTOS[i]), 0);
                }
            }
            case "bestiario" -> {
                titulo = "ARCHIVO · Patrones registrados";
                String[][] fichas = {
                        {"errante", "Errante de Núcleo", "En grupos. Sin campo."},
                        {"rastrero", "Rastrero de Túnel", "Acecha en la oscuridad. Lleva luz."},
                        {"serafin", "Serafín Menor", "Golpéalo cuando cae en picado."},
                        {"dron", "Dron Némesis", "Drena cordura y ciega Pilares."},
                        {"octaedro", "Ángel Octaedro", "Un muro detiene su rayo."},
                        {"latigo", "Ángel Látigo", "Esquiva de costado tras el aviso."},
                        {"orbe", "Ángel Orbital", "Sal del círculo; baja cada tanto."},
                        {"zancudo", "Ángel Zancudo", "Pégale al preparar el pisotón."}};
                for (String[] f : fichas) {
                    int n = Progreso.ver(j, "baja_" + f[0]);
                    p.linea(n > 0 ? "§6" + f[1] + "§r ×" + n + " §7" + f[2] : "§8??? — sin datos de combate");
                }
            }
            case "expediciones" -> {
                titulo = "RADIO · Expediciones";
                p.linea(Progreso.ficha(j));
                int activa = Progreso.ver(j, "exp_ruta") - 1;
                if (activa < 0) {
                    p.linea("El escuadrón espera órdenes.");
                    for (int r = 0; r < RUTAS.length; r++) {
                        p.linea(RUTAS[r].nombre() + " §7" + RUTAS[r].segundos() / 60 + " min · rango "
                                + Progreso.nombreRango(r));
                        p.boton("enviar" + r, RUTAS[r].nombre(), Progreso.rango(j) >= r, 0);
                    }
                } else {
                    int falta = Math.max(0, Progreso.ver(j, "exp_fin") - Progreso.segundos(j));
                    p.linea("En curso: §6" + RUTAS[activa].nombre());
                    p.linea(falta > 0 ? "Vuelven en " + falta / 60 + " min " + falta % 60 + " s." : "§aEl escuadrón ha vuelto.");
                    p.boton("recibir", "Recibir botín", falta == 0, 0);
                    p.boton("mirar", "Actualizar", true, 0);
                }
            }
            case "sincro" -> {
                titulo = "CÁPSULA · Sincronización";
                int s = Progreso.ver(j, "sincro");
                long falta = com.tercerimpacto.dialogo.Esperas.falta(j, "prueba_sincro") / 20;
                p.linea("Índice de sincronía: §6" + s + "%");
                p.linea("§7Cada 20 % suma daño cuerpo a cuerpo.");
                p.linea("§7También daña más el Campo A.T.");
                p.linea(falta > 0 ? "La cápsula se purga: " + falta / 60 + " min " + falta % 60 + " s." : "Cápsula lista.");
                p.boton("empezar", "Iniciar prueba", falta == 0, 0);
            }
            case "energia" -> {
                titulo = "GENERADOR · Energía auxiliar";
                p.linea("Reactor al " + Progreso.integridad(j, "reactor") + "% (70 % o más: +1 batería)");
                p.linea("§81 componente + 2 redstone → baterías");
                p.linea("§84 carbón + 2 papel → filtros como nuevos");
                p.boton("baterias", "Cargar baterías",
                        tiene(j, new Object[] {TI + "componente_electronico", 1, MC + "redstone", 2}), 0);
                p.boton("filtro", "Regenerar filtros", tiene(j, new Object[] {MC + "coal", 4, MC + "paper", 2}), 0);
            }
            case "intendencia" -> {
                titulo = "INTENDENCIA · Suministros";
                p.linea(Progreso.ficha(j));
                for (int i = 0; i < TIENDA.length; i++) {
                    Oferta o = TIENDA[i];
                    boolean puede = Progreso.rango(j) >= o.rango();
                    p.boton("comprar", o.n() + "× " + nombre(o.id()) + " · " + (puede ? o.precio() + " cr"
                            : Progreso.nombreRango(o.rango())), puede && Progreso.ver(j, "creditos") >= o.precio(), i);
                }
            }
            default -> {
                titulo = "COCINA · Raciones";
                for (Object[] r : RECETAS) p.linea("§6" + r[0] + "§r ×" + r[2] + " §8" + lista((Object[]) r[3]));
                p.boton("gratis", "Ración del turno",
                        com.tercerimpacto.dialogo.Esperas.falta(j, "mueble:raciones") == 0, 0);
                for (int i = 0; i < RECETAS.length; i++) {
                    p.boton("receta" + i, (String) RECETAS[i][0], tiene(j, (Object[]) RECETAS[i][3]), 0);
                }
            }
        }
        PacketDistributor.sendToPlayer(j, new TerminalPayload(terminal, titulo, p.lineas, p.botones, p.valores));
    }

    private Terminales() { }
}
