package com.tercerimpacto.progreso;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.network.PacketDistributor;

import com.tercerimpacto.rol.Rolplay;

/** Las tareas de cada día: cuatro principales (rango) y cuatro secundarias (experiencia). */
public final class Diario {
    private record Tarea(String evento, int meta, String texto) { }

    private static final List<Tarea> PRINCIPALES = List.of(
            new Tarea("cosechar", 4, "Cosechar 4 plantas"),
            new Tarea("plantar", 4, "Sembrar 4 semillas"),
            new Tarea("lavar", 1, "Lavar un lote en el tanque"),
            new Tarea("mostrar", 1, "Mostrar comida limpia a alguien"),
            new Tarea("hablar", 3, "Conversar 3 veces (por chat)"),
            new Tarea("baja", 3, "Abatir 3 amenazas"),
            new Tarea("reparar", 1, "Reparar un sistema del Wunder"),
            new Tarea("cocinar", 1, "Cocinar una ración"));
    private static final List<Tarea> SECUNDARIAS = List.of(
            new Tarea("fumar", 1, "Fumar un momento"),
            new Tarea("mate", 1, "Tomar unos mates"),
            new Tarea("comer", 1, "Comer algo fresco"),
            new Tarea("dormir", 1, "Dormir en una cama"),
            new Tarea("ducha", 1, "Darte una ducha"),
            new Tarea("foto", 1, "Sacar una foto"),
            new Tarea("armonica", 1, "Tocar la armónica"),
            new Tarea("peluche", 1, "Abrazar el peluche"),
            new Tarea("cepillo", 1, "Cepillarte"),
            new Tarea("saludo", 2, "Saludar a 2 (agachada, mano vacía)"),
            new Tarea("flor", 1, "Regalar una flor"),
            new Tarea("fuego", 1, "Calentarte junto al fuego (agachada)"),
            new Tarea("sentarse", 1, "Sentarte a descansar"),
            new Tarea("cartas", 3, "Jugar 3 manos de cartas"));

    private static final Map<ServerPlayer, String> ENVIADO = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> CALOR = new WeakHashMap<>();

    private static int hoy(ServerPlayer j) {
        return (int) (j.level().getDayTime() / 24000) + 1;
    }

    private static List<Tarea> elegir(ServerPlayer j, List<Tarea> fondo, int sal) {
        List<Tarea> copia = new ArrayList<>(fondo);
        Collections.shuffle(copia, new Random(j.getUUID().hashCode() * 31L + Progreso.ver(j, "diario_dia") * 7919L + sal));
        return copia.subList(0, 4);
    }

    private static void renovar(ServerPlayer j) {
        if (Progreso.ver(j, "diario_dia") == hoy(j)) return;
        Progreso.poner(j, "diario_dia", hoy(j));
        for (int i = 0; i < 4; i++) {
            Progreso.poner(j, "dp" + i, 0);
            Progreso.poner(j, "ds" + i, 0);
        }
        Progreso.poner(j, "diario_bono", 0);
        j.displayClientMessage(Component.literal("§6Hay misiones nuevas para hoy. §7(J las muestra u oculta)"), false);
    }

    public static void evento(ServerPlayer j, String que, int n) {
        renovar(j);
        if (que.equals("ducha")) com.tercerimpacto.supervivencia.Cuerpo.lavarse(j);
        com.tercerimpacto.social.Favores.evento(j, que, n);
        com.tercerimpacto.social.Alertas.evento(j, que, n);
        com.tercerimpacto.social.Contratos.evento(j, que, n);
        boolean cambio = anotar(j, elegir(j, PRINCIPALES, 1), "dp", que, n, true)
                | anotar(j, elegir(j, SECUNDARIAS, 2), "ds", que, n, false);
        if (!cambio) return;
        if (Progreso.ver(j, "diario_bono") == 0) {
            var principales = elegir(j, PRINCIPALES, 1);
            boolean todas = true;
            for (int i = 0; i < 4; i++) todas &= Progreso.ver(j, "dp" + i) >= principales.get(i).meta();
            if (todas) {
                Progreso.poner(j, "diario_bono", 1);
                j.displayClientMessage(Component.literal("§6¡Día completo! WILLE lo anota en tu expediente."), false);
                Progreso.premiar(j, 60, 40);
                com.tercerimpacto.social.Honor.sumar(j, 3, "día completo");
            }
        }
        enviar(j);
    }

    private static boolean anotar(ServerPlayer j, List<Tarea> tareas, String clave, String que, int n, boolean principal) {
        boolean cambio = false;
        for (int i = 0; i < tareas.size(); i++) {
            Tarea t = tareas.get(i);
            int antes = Progreso.ver(j, clave + i);
            if (!t.evento().equals(que) || antes >= t.meta()) continue;
            Progreso.poner(j, clave + i, Math.min(t.meta(), antes + n));
            cambio = true;
            if (antes + n < t.meta()) continue;
            j.displayClientMessage(Component.literal("§a✔ " + t.texto()
                    + (principal ? " §7(+25 rango, +15 créditos)" : " §7(+25 experiencia)")), false);
            if (principal) {
                Progreso.premiar(j, 25, 15);
                com.tercerimpacto.social.Honor.sumar(j, 1, "hiciste tu parte");
            } else {
                j.giveExperiencePoints(25);
            }
            j.level().playSound(null, j.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        }
        return cambio;
    }

    public static void tick(ServerPlayer j) {
        if (j.isSpectator()) return;
        renovar(j);
        Rolplay.bolso(j);
        com.tercerimpacto.social.Citas.tick(j);
        com.tercerimpacto.social.Alertas.tick(j);
        com.tercerimpacto.social.Contratos.tick(j);
        com.tercerimpacto.social.Radio.tick(j);
        com.tercerimpacto.social.Accesos.tick(j);
        com.tercerimpacto.social.Secreto.tick(j);
        com.tercerimpacto.social.Reacciones.tick(j);
        com.tercerimpacto.social.Rutinas.tick(j);
        com.tercerimpacto.social.Historia.tick(j);
        com.tercerimpacto.mundo.Unidades.tick(j);
        com.tercerimpacto.social.Archivo.tick(j);
        com.tercerimpacto.supervivencia.Cuerpo.tick(j);
        com.tercerimpacto.supervivencia.Clima.tick(j);
        com.tercerimpacto.mundo.Fauna.tick(j);
        com.tercerimpacto.energia.Energia.tick(j);
        if (j.getVehicle() != null && j.getVehicle().getType() == com.tercerimpacto.mueble.Muebles.ASIENTO.get()) {
            evento(j, "sentarse", 1);
        }
        if (j.isShiftKeyDown() && Rolplay.hayFuego(j)) {
            int s = CALOR.merge(j, 1, Integer::sum);
            if (s == 5) Rolplay.calentarse(j);
        } else {
            CALOR.remove(j);
        }
        enviar(j);
    }

    private static void enviar(ServerPlayer j) {
        List<String> lineas = new ArrayList<>();
        lineas.addAll(com.tercerimpacto.social.Alertas.lineas(j));
        lineas.addAll(com.tercerimpacto.social.Contratos.lineas(j));
        lineas.addAll(com.tercerimpacto.social.Secreto.lineas(j));
        lineas.addAll(com.tercerimpacto.social.Historia.lineas(j));
        lineas.addAll(com.tercerimpacto.supervivencia.Cuerpo.lineas(j));
        agregar(j, lineas, elegir(j, PRINCIPALES, 1), "dp", "P");
        agregar(j, lineas, elegir(j, SECUNDARIAS, 2), "ds", "S");
        lineas.addAll(com.tercerimpacto.social.Citas.lineas(j));
        lineas.addAll(com.tercerimpacto.social.Favores.lineas(j));
        lineas.add("H|" + com.tercerimpacto.social.Honor.ver(j) + "|" + com.tercerimpacto.social.Honor.nombre(j));
        lineas.add("M|" + com.tercerimpacto.social.Mensajes.sinLeer(j) + "|");
        String junto = String.join("\n", lineas);
        // Se reenvía cada tanto por si la pantalla se reinició.
        if (junto.equals(ENVIADO.put(j, junto)) && j.tickCount % 200 != 0) return;
        PacketDistributor.sendToPlayer(j, new DiarioPayload(lineas));
    }

    private static void agregar(ServerPlayer j, List<String> lineas, List<Tarea> tareas, String clave, String tipo) {
        for (int i = 0; i < tareas.size(); i++) {
            Tarea t = tareas.get(i);
            int n = Progreso.ver(j, clave + i);
            lineas.add(tipo + "|" + (n >= t.meta() ? 1 : 0) + "|" + t.texto() + (t.meta() > 1 ? " " + n + "/" + t.meta() : ""));
        }
    }

    private Diario() { }
}
