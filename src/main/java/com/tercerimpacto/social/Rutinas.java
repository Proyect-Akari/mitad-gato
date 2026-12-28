package com.tercerimpacto.social;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;

import com.tercerimpacto.dialogo.Esperas;
import com.tercerimpacto.npc.Habitante;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.sistemas.Sistemas;

/** La gente charla entre sí según la hora, y lo que se oye a veces sirve. */
public final class Rutinas {
    private static final String[][][] CHARLAS = {
            {{"¿Desayunaste?", "Medio. El resto para el turno."}, {"Cambio de guardia en diez.", "Otra noche sin dormir."},
                    {"Dicen que la cámara del laboratorio falla.", "Se apaga si la tocás bien."}},
            {{"Hoy hay arroz.", "¿Otra vez? Mejor que nada."}, {"Misato está de mal humor.", "Que nadie le conteste cualquier cosa hoy."},
                    {"Los conductos del techo hacen ruido.", "Será el gato."}},
            {{"Termino y me tiro a dormir.", "Te cubro un rato."}, {"¿Viste lo que sembró la chica?", "Vi. No lo podía creer."},
                    {"Perdí mi tarjeta un rato.", "Que no se entere seguridad."}},
            {{"Qué silencio.", "No lo digas en voz alta."}, {"Los guardias miran poco a la gente con gorra.", "Ven un suéter y siguen."},
                    {"¿Escuchaste un maullido?", "Andá a dormir."}}};

    public static void tick(ServerPlayer j) {
        if (j.isSpectator() || j.isSleeping()) return;
        var cerca = ((ServerLevel) j.level()).getEntitiesOfClass(Habitante.class, j.getBoundingBox().inflate(10, 3, 10),
                h -> !h.isNoAi() && !h.isSleeping());
        if (cerca.size() < 2 || !Esperas.usar(j, "charla_ajena", 1600)) return;
        var a = cerca.get(0);
        var b = cerca.get(1);
        a.getLookControl().setLookAt(b);
        b.getLookControl().setLookAt(a);
        a.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        int turno = (int) ((j.level().getDayTime() % 24000) / 6000);
        String[] c = CHARLAS[turno][j.getRandom().nextInt(CHARLAS[turno].length)];
        j.displayClientMessage(Component.literal("§8" + a.nombreVisible() + ": §7" + c[0]), false);
        j.displayClientMessage(Component.literal("§8" + b.nombreVisible() + ": §7" + c[1]), false);
    }

    /** El caldo abriga cinco minutos. */
    public static void comio(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() instanceof ServerPlayer j && e.getItem().is(Sistemas.CALDO.get())) {
            Progreso.poner(j, "abrigada_hasta", Progreso.segundos(j) + 300);
            j.displayClientMessage(Component.literal("§6El caldo te abriga por dentro."), true);
        }
    }

    /** Dormir limpia descansa de verdad; con polvo encima, no. */
    public static void desperto(PlayerWakeUpEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.isCreative()) return;
        if (Progreso.ver(j, "polvo") < 30) {
            j.heal(6);
            j.displayClientMessage(Component.literal("§aDormiste limpia y descansaste bien."), true);
        } else {
            j.displayClientMessage(Component.literal("§7Con tanto polvo encima, dormiste mal."), true);
        }
    }

    private Rutinas() { }
}
