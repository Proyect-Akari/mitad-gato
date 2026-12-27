package com.tercerimpacto.social;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

import com.tercerimpacto.mundo.Sitio;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.rol.Rolplay;

/** Cosas con horario: dos por día, avisadas por el celular. */
public final class Citas {
    private enum Como { COMER, CERCA, FUEGO }

    private record Cita(Rol rol, int desde, int hasta, Como como, String resumen, String mensaje) { }

    /** Las horas van en ticks del día: 0 son las 6:00 y cada 1000 es una hora. */
    private static final List<Cita> TODAS = List.of(
            new Cita(Rol.MISATO, 1000, 3000, Como.CERCA, "Reportarte con Misato (7 a 9 h)",
                    "Parte de la mañana. Presentate antes de las 9."),
            new Cita(Rol.ASUKA, 3000, 5500, Como.CERCA, "Entrenar con Asuka (9 a 11:30 h)",
                    "Entrenamiento. Vení antes de las 11:30 o entreno sola y después te lo refriego."),
            new Cita(Rol.MISATO, 6000, 7800, Como.COMER, "Almorzar en el comedor (12 a 13:45 h)",
                    "Hora de comer. En el comedor, con la gente. Es una orden."),
            new Cita(Rol.RITSUKO, 8000, 10500, Como.CERCA, "Chequeo con Ritsuko (14 a 16:30 h)",
                    "Te toca chequeo. No me hagas ir a buscarte."),
            new Cita(Rol.MARI, 9500, 11500, Como.CERCA, "Pasar a ver a Mari (15:30 a 17:30 h)",
                    "Gatita, me aburro. Vení un rato."),
            new Cita(Rol.ASUKA, 12000, 13800, Como.FUEGO, "Guardia junto al fuego (18 a 19:45 h)",
                    "Te toca guardia. Parate junto a un brasero agachada y no te duermas."),
            new Cita(Rol.MARI, 13500, 15500, Como.COMER, "Cenar en el comedor (19:30 a 21:30 h)",
                    "Hoy hay caldo. Cenás con nosotros o me como tu parte."));

    private static final Map<ServerPlayer, Integer> ESTAR = new WeakHashMap<>();

    private static List<Cita> deHoy(ServerPlayer j) {
        List<Cita> copia = new ArrayList<>(TODAS);
        Collections.shuffle(copia, new Random(j.getUUID().hashCode() * 17L + Progreso.ver(j, "cita_dia") * 104729L));
        return copia.subList(0, 2);
    }

    public static void tick(ServerPlayer j) {
        if (j.isSpectator()) return;
        long total = j.level().getDayTime();
        int dia = (int) (total / 24000) + 1, hora = (int) (total % 24000);
        if (Progreso.ver(j, "cita_dia") != dia) {
            for (int k = 0; k < 2; k++) {
                if (Progreso.ver(j, "cita" + k) == 1) faltar(j, deHoy(j).get(k), k);
                Progreso.poner(j, "cita" + k, 0);
            }
            Progreso.poner(j, "cita_dia", dia);
            ofrecerFavor(j);
        }
        var citas = deHoy(j);
        for (int k = 0; k < 2; k++) {
            Cita c = citas.get(k);
            int estado = Progreso.ver(j, "cita" + k);
            if (estado == 0 && hora >= c.desde() && hora < c.hasta() - 600) {
                Progreso.poner(j, "cita" + k, 1);
                Mensajes.recibir(j, c.rol(), c.mensaje());
            } else if (estado == 1) {
                if (hora > c.hasta()) faltar(j, c, k);
                else if (presente(j, c)) cumplir(j, c, k);
            }
        }
    }

    private static void ofrecerFavor(ServerPlayer j) {
        var con = java.util.Arrays.stream(Rol.values()).filter(r -> Favores.pendiente(j, r)).toList();
        if (con.isEmpty()) return;
        Mensajes.recibir(j, con.get(j.getRandom().nextInt(con.size())), "Tengo algo para vos. Contestame y preguntame.");
    }

    private static boolean presente(ServerPlayer j, Cita c) {
        boolean ahora = switch (c.como()) {
            case CERCA -> !((ServerLevel) j.level()).getEntitiesOfClass(Personaje.class, j.getBoundingBox().inflate(5),
                    p -> p.rol() == c.rol()).isEmpty();
            case FUEGO -> j.isShiftKeyDown() && Rolplay.hayFuego(j);
            case COMER -> false;
        };
        if (!ahora) {
            ESTAR.remove(j);
            return false;
        }
        return ESTAR.merge(j, 1, Integer::sum) >= (c.como() == Como.FUEGO ? 10 : 4);
    }

    /** Comer en el comedor de la aldea o a bordo. */
    public static void comio(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || !e.getItem().has(DataComponents.FOOD)) return;
        var nivel = (ServerLevel) j.level();
        boolean comedor = Progreso.aBordo(j) || Sitio.centro(nivel)
                .map(c -> j.blockPosition().distSqr(c.offset(28, 0, -15)) < 22 * 22).orElse(false);
        var citas = deHoy(j);
        for (int k = 0; k < 2; k++) {
            if (Progreso.ver(j, "cita" + k) != 1 || citas.get(k).como() != Como.COMER) continue;
            if (comedor) cumplir(j, citas.get(k), k);
            else j.displayClientMessage(net.minecraft.network.chat.Component.literal("§7Quedaron en el comedor."), true);
        }
    }

    private static void cumplir(ServerPlayer j, Cita c, int k) {
        ESTAR.remove(j);
        Progreso.poner(j, "cita" + k, 2);
        Mensajes.recibir(j, c.rol(), "Llegaste. Así da gusto.");
        Honor.sumar(j, 3, "cumpliste el horario");
        Progreso.premiar(j, 20, 15);
        j.giveExperiencePoints(20);
    }

    private static void faltar(ServerPlayer j, Cita c, int k) {
        Progreso.poner(j, "cita" + k, 3);
        Mensajes.recibir(j, c.rol(), "Te esperé. No viniste.");
        Honor.sumar(j, -3, "faltaste a una cita");
    }

    public static List<String> lineas(ServerPlayer j) {
        List<String> salida = new ArrayList<>();
        var citas = deHoy(j);
        for (int k = 0; k < 2; k++) {
            int estado = Progreso.ver(j, "cita" + k);
            if (estado == 1 || estado == 2) salida.add("C|" + (estado == 2 ? 1 : 0) + "|" + citas.get(k).resumen());
        }
        return salida;
    }

    private Citas() { }
}
