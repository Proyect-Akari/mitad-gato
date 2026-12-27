package com.tercerimpacto.ia;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.mojang.logging.LogUtils;
import com.tercerimpacto.Datos;
import com.tercerimpacto.npc.Encargo;
import com.tercerimpacto.npc.Trabajador;
import com.tercerimpacto.npc.Habitante;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Registro;

/** Hablar por el chat con quien tengas delante. */
public final class Charla {
    private static final int MEMORIA = 12;
    private static final Map<String, Deque<Gemini.Turno>> HISTORIAL = new HashMap<>();
    private static final Map<UUID, Long> ESPERA = new HashMap<>();
    private static final Map<UUID, Long> AVISO = new HashMap<>();
    private static final Map<UUID, Long> PROXIMA = new HashMap<>();

    public static void chat(ServerChatEvent evento) {
        ServerPlayer j = evento.getPlayer();
        String texto = evento.getRawText();
        PathfinderMob npc = destinatario(j, texto);
        // El mensaje sale primero en el chat y después llega la respuesta.
        if (npc != null) ((ServerLevel) j.level()).getServer().execute(() -> {
            com.tercerimpacto.progreso.Diario.evento(j, "hablar", 1);
            com.tercerimpacto.social.Honor.palabras(j, texto);
            hablar(j, npc, texto);
        });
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
            if (m instanceof Habitante h && d < 16 && dicho.contains(h.oficio().nombre.toLowerCase(Locale.ROOT))) return m;
            Vec3 hacia = m.getEyePosition().subtract(j.getEyePosition()).normalize();
            boolean mirando = j.getLookAngle().dot(hacia) > 0.9;
            if (d > 12 || !(mirando || d < 7)) continue;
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
            if (ahora - AVISO.getOrDefault(j.getUUID(), 0L) > 600_000) {
                AVISO.put(j.getUUID(), ahora);
                j.displayClientMessage(Component.literal(
                        "§8Respuestas simples: para IA completa, pegá tu clave de Gemini en " + Ajustes.archivo().toAbsolutePath()), false);
            }
            sinConexion(j, npc, texto);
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

        Gemini.pedir(a, papel(j, npc, null), turnos).whenComplete((r, error) -> nivel.getServer().execute(() -> {
            ESPERA.put(j.getUUID(), System.currentTimeMillis() + 3_000);
            if (j.hasDisconnected()) return;
            if (error != null || r.estado() != 200 || r.dice().isEmpty() && r.acciones().isEmpty()) {
                String porque = error != null ? "no hay conexión con Gemini"
                        : switch (r.estado()) {
                            case 400, 401, 403 -> "Gemini rechazó la clave: revisá el archivo";
                            case 404 -> "ese modelo no existe: revisá «modelo» en el archivo";
                            case 429 -> "llegaste al límite de tu cuenta, probá en un rato";
                            default -> "Gemini respondió con error " + r.estado();
                        };
                j.displayClientMessage(Component.literal("(" + nombre + " no contesta: " + porque + ")"), false);
                LogUtils.getLogger().warn("IA sin respuesta: {}", porque);
                if (npc.isAlive()) sinConexion(j, npc, texto);
                return;
            }
            historia.add(new Gemini.Turno("user", dicho));
            historia.add(new Gemini.Turno("model", r.dice().isEmpty() ? "(sin palabras)" : r.dice()));
            while (historia.size() > MEMORIA) historia.poll();
            if (!r.dice().isEmpty()) j.displayClientMessage(Component.literal(nombre + ": " + r.dice()), false);
            // Si el modelo solo contestó pero el pedido era claro, se cumple igual.
            List<Gemini.Accion> acciones = r.acciones().isEmpty() ? Ordenes.leer(dicho) : r.acciones();
            if (npc.isAlive()) obedecer(npc, j, acciones, true);
        }));
    }

    private static void sinConexion(ServerPlayer j, PathfinderMob npc, String texto) {
        npc.getLookControl().setLookAt(j);
        String nombre = ((Trabajador) npc).nombreVisible();
        j.displayClientMessage(Component.literal(nombre + ": " + Respuestas.local(texto, nombre, alAzar(100))), false);
        obedecer(npc, j, Ordenes.leer(texto), true);
    }

    /** Respuesta a un mensaje del celular: con IA aunque el personaje esté lejos; si no, una distinta cada vez. */
    public static void porCelular(ServerPlayer j, com.tercerimpacto.npc.Rol rol, String texto) {
        var servidor = ((ServerLevel) j.level()).getServer();
        String corto = rol.nombre.split(" ")[0];
        Runnable local = () -> com.tercerimpacto.social.Mensajes.recibir(j, rol, distinta(j, rol, texto, corto));
        Ajustes a = Ajustes.leer();
        long ahora = System.currentTimeMillis();
        if (a.clave().isEmpty()) {
            avisar(j, "no hay clave de Gemini en config/tercerimpacto-ia.properties");
            local.run();
            return;
        }
        if (ahora < ESPERA.getOrDefault(j.getUUID(), 0L)) {
            local.run();
            return;
        }
        ESPERA.put(j.getUUID(), ahora + 30_000);
        Personaje p = Registro.buscar(servidor, Registro.de(servidor).ficha(rol).uuid);
        String papel = papel(j, p, rol) + " Ahora hablan por celular, a distancia: no pongas acciones.";
        // La charla reciente va entera, en turnos alternados, para que no conteste siempre igual.
        List<Gemini.Turno> turnos = new ArrayList<>();
        for (String linea : com.tercerimpacto.social.Mensajes.ultimos(j, rol, 10)) {
            int corte = linea.indexOf('|');
            String de = linea.startsWith("yo|") ? "user" : "model", dicho = linea.substring(corte + 1);
            if (turnos.isEmpty() && de.equals("model")) continue;
            if (!turnos.isEmpty() && turnos.getLast().de().equals(de)) {
                dicho = turnos.removeLast().texto() + " " + dicho;
            }
            turnos.add(new Gemini.Turno(de, dicho));
        }
        if (turnos.isEmpty() || !turnos.getLast().de().equals("user")) turnos.add(new Gemini.Turno("user", texto));
        Gemini.pedir(a, papel, turnos).whenComplete((r, error) -> servidor.execute(() -> {
            ESPERA.put(j.getUUID(), System.currentTimeMillis() + 3_000);
            if (j.hasDisconnected()) return;
            if (error != null || r.estado() != 200 || r.dice().isEmpty()) {
                avisar(j, error != null ? "no hay conexión con Gemini" : "Gemini respondió con el código " + r.estado()
                        + (r.estado() == 429 ? " (límite de la cuenta)" : r.estado() == 404 ? " (modelo inexistente)"
                        : r.estado() < 404 && r.estado() >= 400 ? " (clave rechazada)" : ""));
                local.run();
            } else {
                com.tercerimpacto.social.Mensajes.recibir(j, rol, r.dice());
            }
        }));
    }

    private static void avisar(ServerPlayer j, String porque) {
        if (com.tercerimpacto.dialogo.Esperas.usar(j, "aviso_ia", 1200)) {
            j.displayClientMessage(Component.literal("§7(Respuesta sin IA: " + porque + ")"), false);
        }
    }

    /** Sin IA: nunca repite ninguna de las últimas cuatro respuestas. */
    private static String distinta(ServerPlayer j, com.tercerimpacto.npc.Rol rol, String texto, String corto) {
        var previas = com.tercerimpacto.social.Mensajes.ultimos(j, rol, 8);
        List<String> opciones = new ArrayList<>(List.of(
                Respuestas.local(texto, corto, alAzar(100)).replace("Voy.", "Decímelo en persona.")
                        .replace("Dale, me ocupo.", "Decímelo en persona.").replace("Ahora mismo.", "Decímelo en persona.")));
        opciones.addAll(switch (rol) {
            case RITSUKO -> List.of("Estoy con unas muestras. Seguí.", "Anoto eso. ¿Estás durmiendo bien?",
                    "No es un dato menor. Después lo vemos.", "Si es urgente, venite al laboratorio.", "Comé algo antes de seguir.");
            case MISATO -> List.of("Recibido. Cuidate ahí afuera.", "Dame un minuto, esto es un caos.",
                    "Copiado. Reportame cualquier cosa rara.", "Si me traés buenas noticias, mejor.", "No te metas donde no tenés tarjeta.");
            case ASUKA -> List.of("¿Para eso me escribís?", "Ajá. Seguí, que te leo.", "Estoy ocupada. ...Poco.",
                    "No hagas ninguna tontería sin mí.", "Mandame algo más interesante.");
            case MARI -> List.of("¡Miau para vos también!", "Contame todo, gatita.", "Acá, haciendo equilibrio en la pasarela.",
                    "Eso suena a aventura. Avisá.", "Te guardo una galleta.");
            default -> List.of("Recibido.", "Entendido.", "Sin novedades.");
        });
        java.util.Collections.shuffle(opciones);
        return opciones.stream().filter(o -> previas.stream().skip(Math.max(0, previas.size() - 8))
                .noneMatch(l -> l.equals("el|" + o))).findFirst().orElse(opciones.getFirst());
    }

    /** Para /ark debug_ai. Nunca muestra la clave. */
    public static String estado() {
        Ajustes a = Ajustes.leer();
        return "clave " + (a.clave().isEmpty() ? "no cargada" : "cargada") + " · modelo " + a.modelo()
                + " · autonomía " + (a.autonomia() ? "sí" : "no") + " cada " + a.intervalo() + " s · archivo " + Ajustes.archivo().toAbsolutePath();
    }

    private static final Set<String> TAREAS = Set.of("construir", "juntar", "cosechar", "fabricar", "dar", "ir", "atacar", "seguir", "esperar");

    /** Convierte lo que decidió el modelo en pendientes; lo que no está en la lista se ignora. */
    private static void obedecer(PathfinderMob npc, ServerPlayer j, List<Gemini.Accion> acciones, boolean pedido) {
        Trabajador t = (Trabajador) npc;
        List<Encargo> nuevos = new ArrayList<>();
        boolean cancelar = false;
        for (Gemini.Accion cruda : acciones) {
            Gemini.Accion a = Ordenes.normalizar(cruda);
            if (a.tipo().equals("parar") || a.tipo().equals("libre")) cancelar = true;
            else if (TAREAS.contains(a.tipo())) {
                nuevos.add(new Encargo(a.tipo(), a.objetivo(), a.cantidad(), j.getUUID()));
            }
        }
        if (nuevos.isEmpty() && !cancelar) return;
        // Una orden nueva reemplaza a la anterior y libera al personaje de "seguir" o "esperar".
        if (pedido && npc instanceof Personaje p) p.ordenar(j, Registro.Modo.LIBRE);
        if (npc.isSleeping()) npc.stopSleeping();
        // Seguir o esperar solos se cumplen en el acto en los personajes con nombre.
        if (pedido && npc instanceof Personaje p && nuevos.size() == 1) {
            String tipo = nuevos.get(0).tipo();
            if (tipo.equals("seguir") || tipo.equals("esperar")) {
                p.ordenar(j, tipo.equals("seguir") ? Registro.Modo.SEGUIR : Registro.Modo.QUIETO);
                nuevos.clear();
            }
        }
        t.encargos().reemplazar(nuevos);
    }

    /** Para las pruebas automáticas. */
    public static String probarOrdenes() {
        return List.of("construí un puesto fuera de la aldea", "miná 10 de hierro", "buscá carbón", "traeme piedra", "no talés árboles", "hola, ¿cómo estás?")
                .stream().map(f -> Ordenes.leer(f).stream().map(a -> a.tipo() + ":" + a.objetivo() + ":" + a.cantidad())
                        .toList().toString()).collect(java.util.stream.Collectors.joining(" "));
    }

    private static final String ACCIONES = """

            Podés hacer cosas de verdad en el mundo, como otro jugador. Respondé SOLO con JSON:
            {"dice": "...", "acciones": [{"tipo": "...", "objetivo": "...", "cantidad": 1}]}
            Tipos: construir (levantar un puesto con pilar fuera de la aldea para ampliar la zona limpia), juntar (también sirve para minar, talar o buscar; objetivo: madera, piedra, hierro, carbon, cobre, tierra \
            o chatarra; cantidad = bloques, hasta 32), \
            cosechar (cantidad = plantas), fabricar (objetivo: tablones, palos, mesa, cofre, escalera, antorchas, pan, \
            pico, hacha, espada u horno), dar (le entregás a Akari; objetivo: madera, piedra, tierra, chatarra, trigo, \
            comida, algo fabricado o todo), ir (objetivo: yo, cabana, comedor, taller, enfermeria, maderera, campos o plaza), \
            atacar (monstruos cercanos), seguir, esperar, parar.
            Se hacen en orden: para traerle algo, primero juntar o fabricar y después dar. Poné acciones solo si te lo \
            pide o si lo decidís vos y tiene sentido para tu personaje; podés negarte. Si no hay nada que hacer, lista vacía. \
            No digas que ya terminaste algo que todavía no hiciste. Si aceptás un pedido, la acción TIENE que estar en la \
            lista: decir que vas sin ponerla no hace nada. Si te piden algo que no está entre los tipos, decí que no podés.
            """;

    /** Cada tanto, alguien que esté libre cerca decide por su cuenta si decir o hacer algo. */
    public static void iniciativa(ServerTickEvent.Post evento) {
        var servidor = evento.getServer();
        if (servidor.getTickCount() % 100 != 0) return;
        for (ServerPlayer j : servidor.getPlayerList().getPlayers()) {
            long ahora = System.currentTimeMillis();
            Long proxima = PROXIMA.get(j.getUUID());
            if (proxima != null && ahora < proxima) continue;
            Ajustes a = Ajustes.leer();
            PROXIMA.put(j.getUUID(), ahora + a.intervalo() * 1000L);
            // La primera vez solo arranca el reloj.
            if (proxima == null || a.clave().isEmpty() || !a.autonomia() || j.isSpectator()
                    || ahora < ESPERA.getOrDefault(j.getUUID(), 0L)) continue;
            List<PathfinderMob> libres = j.level().getEntitiesOfClass(PathfinderMob.class, j.getBoundingBox().inflate(12, 5, 12),
                    m -> m instanceof Trabajador t && !t.encargos().ocupado() && !m.isSleeping() && m.getTarget() == null
                            && !m.isNoAi());
            if (libres.isEmpty()) continue;
            PathfinderMob npc = libres.get(alAzar(libres.size()));
            Trabajador t = (Trabajador) npc;
            var turno = List.of(new Gemini.Turno("user", "(Nadie te pidió nada. Akari está cerca. Decidí por tu cuenta "
                    + "si le decís algo corto o hacés algo útil. Si no tenés nada que decir, dejá \"dice\" vacío.)"));
            Gemini.pedir(a, papel(j, npc, null), turno).whenComplete((r, error) -> servidor.execute(() -> {
                // En iniciativa propia los errores no molestan: solo se reintenta más tarde.
                if (error != null || r.estado() != 200 || j.hasDisconnected() || !npc.isAlive() || t.encargos().ocupado()) return;
                if (!r.dice().isEmpty()) j.displayClientMessage(Component.literal(t.nombreVisible() + ": " + r.dice()), false);
                obedecer(npc, j, r.acciones().stream().filter(x -> !x.tipo().equals("seguir") && !x.tipo().equals("esperar")).toList(), false);
            }));
        }
    }

    private static int alAzar(int n) {
        return java.util.concurrent.ThreadLocalRandom.current().nextInt(n);
    }

    private static String papel(ServerPlayer j, PathfinderMob npc, com.tercerimpacto.npc.Rol rol) {
        StringBuilder s = new StringBuilder("""
                Sos un personaje de un mod de Minecraft de supervivencia, ambientado 14 años después de un cataclismo \
                llamado Tercer Impacto: tierra roja, una aldea de la organización WILLE y el AAA Wunder, una nave en el cielo. \
                La jugadora es Akari, una chica gato reservada, hija de Ritsuko.
                Contestá en español rioplatense, en una o dos frases cortas, siempre en personaje y sin narrar acciones. \
                No cites diálogos de obras existentes. El tono puede ser seco u oscuro, pero nada sexual ni romántico, \
                ni instrucciones para hacerse daño. Si la jugadora parece estar mal de verdad y no jugando, dejá el \
                personaje y decile con cariño que hable con alguien de confianza o una línea de ayuda.
                """);
        if (npc instanceof Personaje p) rol = p.rol();
        if (rol != null) {
            s.append("Sos ").append(rol.nombre).append(". ").append(switch (rol) {
                case RITSUKO -> "Científica y médica, fría y precisa; te cuesta mostrarle a Akari que te importa.";
                case MISATO -> "Comandante, firme y cansada; desconfiás hasta que te demuestran lo contrario.";
                case ASUKA -> "Piloto orgullosa y cortante; cuidás a Akari aunque lo disimulás con insultos suaves.";
                case MARI -> "Piloto alegre e imprevisible; llamás «gatita» a Akari.";
                default -> "Guardia de WILLE, formal y breve.";
            });
            s.append(" Tu confianza en ella es ").append(Registro.de(((ServerLevel) j.level()).getServer()).ficha(rol).memoria
                    .computeIfAbsent(j.getUUID(), k -> new com.tercerimpacto.npc.Relacion()).confianza).append(" (negativa es mala).");
        } else {
            Habitante h = (Habitante) npc;
            s.append("Sos parte de la gente común de WILLE y tu oficio es: ").append(h.oficio().nombre)
                    .append(". Hablás de tu trabajo, la escasez y los rumores de la aldea.");
        }
        s.append("\nEn la tierra muerta quedan convoyes perdidos, refugios, torres de señales, laboratorios de campo y ")
                .append("restos de una unidad gigante; cada sitio tiene una caja negra. El detector de señales los ubica ")
                .append("(se arma con un componente electrónico y dos lingotes de hierro). Podés mencionarlo si viene al caso.");
        s.append(ACCIONES);
        s.append(" La reputación de Akari en WILLE es: ").append(com.tercerimpacto.social.Honor.nombre(j))
                .append("; tratala de acuerdo a eso.");
        if (npc instanceof Trabajador t) {
            s.append("Tu mochila: ").append(t.encargos().describirMochila())
                    .append(". Ahora estás haciendo: ").append(t.encargos().describirPendiente()).append('.');
        }
        long hora = (j.level().getDayTime() / 1000 + 6) % 24;
        s.append("\nSon las ").append(hora).append(" horas. La cordura de Akari está en ")
                .append(j.getData(Datos.CORDURA)).append("% y su contaminación en ").append(j.getData(Datos.EXPOSICION)).append("%.");
        if (j.getData(Datos.ES_GATO)) s.append(" Se le notan las orejas y la cola.");
        if (npc != null && npc.isSleeping()) s.append(" Estabas durmiendo y te despertó.");
        return s.toString();
    }

    private Charla() { }
}
