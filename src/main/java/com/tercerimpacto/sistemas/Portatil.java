package com.tercerimpacto.sistemas;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import com.tercerimpacto.campo.CampoLData;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.progreso.TerminalPayload;

/** Terminal Portátil de WILLE: la guía dentro del juego. */
public final class Portatil {
    private static final String[] PESTANAS = {"Capítulo", "Invernadero", "Armas", "Confianza", "Pilares", "Expediente"};

    public static void abrir(ServerPlayer j, int pestana) {
        ServerLevel nivel = (ServerLevel) j.level();
        List<String> l = new ArrayList<>();
        switch (pestana) {
            case 0 -> {
                int c = Math.min(4, Progreso.ver(j, "capitulo"));
                l.add(Capitulos.NOMBRES[c]);
                l.add("Pendiente:");
                l.add(Capitulos.METAS[c]);
            }
            case 1 -> l.addAll(List.of("1. Bandeja de cultivo + semillas.", "2. Lámpara UV a 4 bloques o menos.",
                    "3. Fuera del Campo L: Pilar, bajo tierra o a bordo.", "4. Tanque: 1 cubo de agua.",
                    "5. Carbón: lechuga 1 (30 s), tomate 2 (45 s).", "6. Sacar solo cuando termine.",
                    "Sin lavar: veneno y náuseas.", "Lotes limpios: " + Progreso.ver(j, "lotes")));
            case 2 -> l.addAll(List.of("Escalpelo: x2 por la espalda.", "Cuchillo: clic derecho recarga con una celda.",
                    "Pistola: agachada recarga.", "Carabina: agachada cambia de modo.",
                    "Lanza: la que más rompe el Campo A.T.", "Carga Anti-L: apaga el campo cercano.",
                    "Cámaras: no lleves armas en la mano."));
            case 3 -> {
                for (Personaje p : nivel.getEntitiesOfClass(Personaje.class, j.getBoundingBox().inflate(256))) {
                    l.add(p.rol().nombre + ": confianza " + p.relacion(j).confianza);
                }
                if (l.isEmpty()) l.add("Sin señal de la tripulación.");
                l.add("Brechas de seguridad registradas: " + Progreso.ver(j, "brechas"));
            }
            case 4 -> {
                long ahora = nivel.getGameTime();
                var pilares = CampoLData.de(nivel).lista();
                l.add("Pilares Anti-L activos: " + pilares.size());
                l.add("Asedios repelidos: " + Progreso.ver(j, "asedios"));
                int falta = Progreso.ver(j, "asedio") - (int) ahora;
                if (Progreso.ver(j, "asedio") > 0) l.add(falta > 0 ? "Próximo asedio en unos " + (falta / 1200 + 1) + " min."
                        : "Anomalías acechando: acercate a un pilar.");
                pilares.stream().limit(8).forEach(p -> l.add("x " + p.pos().getX() + "  z " + p.pos().getZ()
                        + "  radio " + (int) p.radio(ahora) + " m, a " + (int) Math.sqrt(p.pos().distSqr(j.blockPosition())) + " m"));
            }
            default -> {
                l.add("Cajas negras recuperadas: " + Progreso.ver(j, "hallazgos"));
                l.add("Unidades de memoria descifradas: " + Progreso.ver(j, "memorias"));
                var angeles = nivel.getEntitiesOfClass(com.tercerimpacto.enemigo.Enemigo.class, j.getBoundingBox().inflate(96));
                l.add("Radar: " + (angeles.isEmpty() ? "sin anomalías." : angeles.size() + " anomalías a menos de 96 m."));
            }
        }
        List<String> botones = new ArrayList<>();
        List<Integer> valores = new ArrayList<>();
        for (int i = 0; i < PESTANAS.length; i++) {
            botones.add("pestana|" + PESTANAS[i] + "|" + (i == pestana ? 0 : 1));
            valores.add(i);
        }
        PacketDistributor.sendToPlayer(j, new TerminalPayload("portatil", "TERMINAL PORTÁTIL DE WILLE", l, botones, valores));
    }

    private Portatil() { }
}
