package com.tercerimpacto.npc;

import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Monster;

/** Lo que cada uno decide hacer sin que se lo pidan. No gasta llamadas a Gemini. */
final class Iniciativa {
    private static final String[] PASEOS = {"plaza", "comedor", "taller", "campos"};

    /** Se llama a menudo; en promedio decide algo cada minuto y medio si está libre. */
    static <T extends PathfinderMob & Trabajador> void pensar(T npc, ServerLevel nivel) {
        if (npc.tickCount % 20 != 0 || npc.encargos().ocupado() || npc.getRandom().nextInt(90) != 0) return;
        // Solo cuando hay alguien para verlo: así no vacían el mundo a solas.
        if (nivel.getNearestPlayer(npc, 48) == null) return;
        Encargos encargos = npc.encargos();
        boolean lleno = Fabricacion.contar(encargos.mochila, s -> true) > 48;
        String tipo = "ir", objetivo = PASEOS[npc.getRandom().nextInt(PASEOS.length)];
        int cantidad = 1;
        switch (npc.oficioVisible()) {
            case LENADOR -> {
                if (Fabricacion.contar(encargos.mochila, Fabricacion.filtro("madera")) >= 8) {
                    tipo = "fabricar";
                    objetivo = "tablones";
                    cantidad = 4;
                } else if (!lleno) {
                    tipo = "juntar";
                    objetivo = "madera";
                    cantidad = 4;
                }
            }
            case AGRICULTORA -> {
                if (!lleno) {
                    tipo = "cosechar";
                    objetivo = "";
                    cantidad = 6;
                }
            }
            case COCINERA -> {
                if (Fabricacion.contar(encargos.mochila, Fabricacion.filtro("trigo")) >= 3) {
                    tipo = "fabricar";
                    objetivo = "pan";
                } else if (!lleno) {
                    tipo = "cosechar";
                    objetivo = "";
                    cantidad = 3;
                }
            }
            case MECANICO, TECNICO -> {
                if (!lleno) {
                    tipo = "juntar";
                    objetivo = "chatarra";
                    cantidad = 2;
                }
            }
            case SOLDADO -> {
                if (!nivel.getEntitiesOfClass(Monster.class, npc.getBoundingBox().inflate(24, 8, 24)).isEmpty()) {
                    tipo = "atacar";
                    objetivo = "";
                }
            }
            default -> { }
        }
        // De día, los que saben de obra salen a ganarle terreno al páramo.
        boolean constructor = switch (npc.oficioVisible()) {
            case MECANICO, TECNICO, LENADOR -> true;
            default -> false;
        };
        if (constructor && nivel.getDayTime() % 24000 < 9000 && npc.getRandom().nextInt(6) == 0 && Puestos.quedanPorHacer(nivel)) {
            tipo = "construir";
            objetivo = "puesto";
        }
        encargos.reemplazar(List.of(new Encargo(tipo, objetivo, cantidad, null)));
    }

    private Iniciativa() { }
}
