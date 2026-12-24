package com.tercerimpacto.ia;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.ServerChatEvent;

import com.mojang.logging.LogUtils;
import com.tercerimpacto.Datos;
import com.tercerimpacto.npc.Habitante;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Registro;

/** Hablar por el chat con quien tengas delante. */
public final class Charla {
    private static final int MEMORIA = 12;
    private static final Map<String, Deque<Gemini.Turno>> HISTORIAL = new HashMap<>();
    private static final Map<UUID, Long> ESPERA = new HashMap<>();
    private static final Map<UUID, Long> AVISO = new HashMap<>();

    public static void chat(ServerChatEvent evento) {
        ServerPlayer j = evento.getPlayer();
        String texto = evento.getRawText();
        PathfinderMob npc = destinatario(j, texto);
        // El mensaje sale primero en el chat y después llega la respuesta.
        if (npc != null) ((ServerLevel) j.level()).getServer().execute(() -> hablar(j, npc, texto));
    }

    /** Por nombre si lo nombra; si no, quien esté mirando de cerca o pegado a ella. */
    private static PathfinderMob destinatario(ServerPlayer j, String texto) {
        String dicho = texto.toLowerCase(Locale.ROOT);
        PathfinderMob mejor = null;
        double puntos = Double.MAX_VALUE;
        for (PathfinderMob m : j.level().getEntitiesOfClass(PathfinderMob.class, j.getBoundingBox().inflate(24),
                e -> e instanceof Personaje || e instanceof Habitante)) {
            double d = j.distanceTo(m);
            if (m instanceof Personaje p && dicho.contains(p.rol().id)) return m;
            Vec3 hacia = m.getEyePosition().subtract(j.getEyePosition()).normalize();
            boolean mirando = j.getLookAngle().dot(hacia) > 0.9;
            if (d > 10 || !(mirando || d < 4)) continue;
            double p = mirando ? d : d + 20;
            if (p < puntos) {
                puntos = p;
                mejor = m;
            }
        }
        return mejor;
    }

    public static void hablar(ServerPlayer j, PathfinderMob npc, String texto) {
        ServerLevel nivel = (ServerLevel) j.level();
        Ajustes a = Ajustes.leer();
        long ahora = System.currentTimeMillis();
        if (a.clave().isEmpty()) {
            if (ahora - AVISO.getOrDefault(j.getUUID(), 0L) > 120_000) {
                AVISO.put(j.getUUID(), ahora);
                j.displayClientMessage(Component.literal(
                        "Para que contesten, pegá tu clave de Gemini en " + Ajustes.archivo().toAbsolutePath()), false);
            }
            return;
        }
        if (ahora < ESPERA.getOrDefault(j.getUUID(), 0L)) {
            j.displayClientMessage(Component.literal("Esperá un momento antes de volver a hablar."), true);
            return;
        }
        // Mientras llega la respuesta no se manda otra.
        ESPERA.put(j.getUUID(), ahora + 30_000);
        npc.getNavigation().stop();
        npc.getLookControl().setLookAt(j);

        String nombre = npc instanceof Personaje p ? p.rol().nombre : ((Habitante) npc).oficio().nombre;
        String llave = j.getUUID() + ":" + (npc instanceof Personaje p ? p.rol().id : npc.getUUID().toString());
        Deque<Gemini.Turno> historia = HISTORIAL.computeIfAbsent(llave, k -> new ArrayDeque<>());
        List<Gemini.Turno> turnos = new ArrayList<>(historia);
        String dicho = texto.length() > 300 ? texto.substring(0, 300) : texto;
        turnos.add(new Gemini.Turno("user", dicho));

        Gemini.pedir(a, papel(j, npc), turnos).whenComplete((r, error) -> nivel.getServer().execute(() -> {
            ESPERA.put(j.getUUID(), System.currentTimeMillis() + 3_000);
            if (j.hasDisconnected()) return;
            if (error != null || r.estado() != 200 || r.dice().isEmpty()) {
                String porque = error != null ? "no hay conexión con Gemini"
                        : switch (r.estado()) {
                            case 400, 401, 403 -> "Gemini rechazó la clave: revisá el archivo";
                            case 404 -> "ese modelo no existe: revisá «modelo» en el archivo";
                            case 429 -> "llegaste al límite de tu cuenta, probá en un rato";
                            default -> "Gemini respondió con error " + r.estado();
                        };
                j.displayClientMessage(Component.literal("(" + nombre + " no contesta: " + porque + ")"), false);
                LogUtils.getLogger().warn("IA sin respuesta: {}", porque);
                return;
            }
            historia.add(new Gemini.Turno("user", dicho));
            historia.add(new Gemini.Turno("model", r.dice()));
            while (historia.size() > MEMORIA) historia.poll();
            j.displayClientMessage(Component.literal(nombre + ": " + r.dice()), false);
            if (npc instanceof Personaje p && p.isAlive()) obedecer(p, j, r.accion());
        }));
    }

    private static void obedecer(Personaje p, ServerPlayer j, String accion) {
        switch (accion) {
            case "seguir" -> p.ordenar(j, Registro.Modo.SEGUIR);
            case "esperar" -> p.ordenar(j, Registro.Modo.QUIETO);
            case "libre" -> p.ordenar(j, Registro.Modo.LIBRE);
            default -> { }
        }
    }

    private static String papel(ServerPlayer j, PathfinderMob npc) {
        StringBuilder s = new StringBuilder("""
                Sos un personaje de un mod de Minecraft de supervivencia, ambientado 14 años después de un cataclismo \
                llamado Tercer Impacto: tierra roja, una aldea de la organización WILLE y el AAA Wunder, una nave en el cielo. \
                La jugadora es Akari, una chica gato reservada, hija de Ritsuko.
                Contestá en español rioplatense, en una o dos frases cortas, siempre en personaje y sin narrar acciones. \
                No cites diálogos de obras existentes. El tono puede ser seco u oscuro, pero nada sexual ni romántico, \
                ni instrucciones para hacerse daño. Si la jugadora parece estar mal de verdad y no jugando, dejá el \
                personaje y decile con cariño que hable con alguien de confianza o una línea de ayuda.
                """);
        if (npc instanceof Personaje p) {
            s.append("Sos ").append(p.rol().nombre).append(". ").append(switch (p.rol()) {
                case RITSUKO -> "Científica y médica, fría y precisa; te cuesta mostrarle a Akari que te importa.";
                case MISATO -> "Comandante, firme y cansada; desconfiás hasta que te demuestran lo contrario.";
                case ASUKA -> "Piloto orgullosa y cortante; cuidás a Akari aunque lo disimulás con insultos suaves.";
                case MARI -> "Piloto alegre e imprevisible; llamás «gatita» a Akari.";
                default -> "Guardia de WILLE, formal y breve.";
            });
            s.append(" Tu confianza en ella es ").append(p.relacion(j).confianza).append(" (negativa es mala).");
            s.append("\nRespondé SOLO con JSON: {\"dice\": \"...\", \"accion\": \"nada|seguir|esperar|libre\"}. ")
                    .append("Usá seguir, esperar o libre únicamente si te lo pide y tu personaje acepta.");
        } else {
            Habitante h = (Habitante) npc;
            s.append("Sos parte de la gente común de WILLE y tu oficio es: ").append(h.oficio().nombre)
                    .append(". Hablás de tu trabajo, la escasez y los rumores de la aldea.")
                    .append("\nRespondé SOLO con JSON: {\"dice\": \"...\", \"accion\": \"nada\"}.");
        }
        long hora = (j.level().getDayTime() / 1000 + 6) % 24;
        s.append("\nSon las ").append(hora).append(" horas. La cordura de Akari está en ")
                .append(j.getData(Datos.CORDURA)).append("% y su contaminación en ").append(j.getData(Datos.EXPOSICION)).append("%.");
        if (j.getData(Datos.ES_GATO)) s.append(" Se le notan las orejas y la cola.");
        if (npc.isSleeping()) s.append(" Estabas durmiendo y te despertó.");
        return s.toString();
    }

    private Charla() { }
}
