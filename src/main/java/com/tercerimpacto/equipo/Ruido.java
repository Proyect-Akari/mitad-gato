package com.tercerimpacto.equipo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;

import com.tercerimpacto.npc.Habitante;
import com.tercerimpacto.npc.Oficio;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Rol;

/** Un estampido llama a los guardias y a lo que ronde cerca. */
public final class Ruido {
    public static void emitir(ServerLevel nivel, ServerPlayer j, int radio) {
        var zona = j.getBoundingBox().inflate(radio, radio / 2.0, radio);
        boolean avisado = false;
        for (Personaje p : nivel.getEntitiesOfClass(Personaje.class, zona, p -> p.rol() == Rol.GUARDIA)) {
            if (p.isSleeping()) p.stopSleeping();
            p.getNavigation().moveTo(j.getX(), j.getY(), j.getZ(), 1.1);
            if (!avisado && com.tercerimpacto.dialogo.Esperas.usar(j, "ruido", 200)) {
                j.displayClientMessage(Component.literal("Guardia: ¿Quién disparó? Identifíquese."), false);
                avisado = true;
            }
        }
        nivel.getEntitiesOfClass(Habitante.class, zona, h -> h.oficio() == Oficio.SOLDADO && h.getTarget() == null)
                .forEach(h -> h.getNavigation().moveTo(j.getX(), j.getY(), j.getZ(), 1.0));
        nivel.getEntitiesOfClass(Monster.class, zona, m -> m.getTarget() == null)
                .forEach(m -> m.getNavigation().moveTo(j.getX(), j.getY(), j.getZ(), 1.0));
    }

    private Ruido() { }
}
