package com.tercerimpacto.social;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import com.tercerimpacto.mundo.Zonas.Area;
import com.tercerimpacto.npc.Registro;
import com.tercerimpacto.npc.Relacion;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.progreso.TerminalPayload;

/** Convencer a Misato: tres preguntas y, aun contestando bien, puede decir que no. */
public final class Entrevista {
    /** La primera respuesta es la que le gusta; en pantalla salen mezcladas. */
    private static final String[][] PREGUNTAS = {
            {"¿Para qué querés entrar?", "Para algo concreto, y te lo explico.", "Curiosidad.", "No es asunto tuyo."},
            {"Si sonara la alarma estando adentro, ¿qué hacés?", "Salgo y me presento donde me toque.", "Me escondo en un conducto.", "Sigo con lo mío."},
            {"Encontrás un documento que no debías ver.", "Lo dejo y te aviso.", "Lo leo y me callo.", "Se lo muestro a todos."},
            {"Un guardia te cierra el paso.", "Le muestro la tarjeta y espero.", "Lo duermo de un golpe.", "Paso corriendo."},
            {"¿Quién responde si rompés algo?", "Yo. Y lo arreglo.", "Ritsuko, que me crió.", "Quien lo dejó a mano."},
            {"La aldea pide comida y el arca también.", "Reparto según quién la necesita más.", "Primero el arca, siempre.", "Me la guardo."},
            {"¿Por qué tendría que confiar en vos?", "Todavía no tenés por qué. Dejame ganármelo.", "Porque sí.", "Porque Asuka confía."},
            {"Ves a alguien forzando una compuerta.", "Aviso a seguridad.", "Miro para otro lado.", "Le pido que me enseñe."}};

    private record Ronda(List<Integer> preguntas, int[] paso, int[] bien, int[] correcta) { }

    private static final Map<ServerPlayer, Ronda> RONDAS = new WeakHashMap<>();

    public static void empezar(ServerPlayer j) {
        if (Progreso.ver(j, "acc_" + Area.MANDO.name()) < 0) {
            Mensajes.recibir(j, Rol.MISATO, "Ya estás habilitada. No me hagas repetirlo.");
            return;
        }
        int falta = Progreso.ver(j, "entrevista_hasta") - Progreso.segundos(j);
        if (falta > 0) {
            Mensajes.recibir(j, Rol.MISATO, "Ahora no. Volvé en " + (falta / 60 + 1) + " minutos.");
            return;
        }
        List<Integer> orden = new ArrayList<>();
        for (int i = 0; i < PREGUNTAS.length; i++) orden.add(i);
        Collections.shuffle(orden);
        Ronda r = new Ronda(List.copyOf(orden.subList(0, 3)), new int[1], new int[1], new int[1]);
        RONDAS.put(j, r);
        preguntar(j, r);
    }

    private static void preguntar(ServerPlayer j, Ronda r) {
        String[] p = PREGUNTAS[r.preguntas().get(r.paso()[0])];
        List<String> opciones = new ArrayList<>(List.of(p[1], p[2], p[3]));
        Collections.shuffle(opciones);
        r.correcta()[0] = opciones.indexOf(p[1]);
        PacketDistributor.sendToPlayer(j, new TerminalPayload("juego_misato",
                "Misato (" + (r.paso()[0] + 1) + "/3): " + p[0], List.of(), opciones, List.of()));
    }

    public static void responder(ServerPlayer j, int opcion) {
        Ronda r = RONDAS.get(j);
        if (r == null) return;
        if (opcion == r.correcta()[0]) r.bien()[0]++;
        if (++r.paso()[0] < 3) {
            preguntar(j, r);
            return;
        }
        RONDAS.remove(j);
        var registro = Registro.de(((ServerLevel) j.level()).getServer());
        Relacion rel = registro.ficha(Rol.MISATO).memoria.computeIfAbsent(j.getUUID(), k -> new Relacion());
        int chance = Math.clamp(5 + 25 * r.bien()[0] + rel.confianza / 4 + Honor.nivel(j) * 3, 5, 90);
        if (j.getRandom().nextInt(100) < chance) {
            Progreso.poner(j, "acc_" + Area.MANDO.name(), -1);
            Progreso.poner(j, "acc_" + Area.LOGISTICA.name(), -1);
            Mensajes.recibir(j, Rol.MISATO, "Está bien. Te habilito mando y depósitos. No me falles.");
        } else {
            Progreso.poner(j, "entrevista_hasta", Progreso.segundos(j) + 300);
            Mensajes.recibir(j, Rol.MISATO, r.bien()[0] >= 2 ? "Casi me convencés. Casi. Probá en un rato."
                    : "No. Pensalo mejor y volvé.");
        }
    }

    private Entrevista() { }
}
