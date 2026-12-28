package com.tercerimpacto.social;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.tercerimpacto.dialogo.Esperas;
import com.tercerimpacto.npc.Habitante;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Trabajador;

/** El honor se nota: la gente cercana te saluda, te esquiva o te regala algo. */
public final class Reacciones {
    private static final String[][] FRASES = {
            {"Con vos no hablo.", "Ahí viene. Guardá las cosas.", "No te acerques.", "Por tu culpa estamos como estamos."},
            {"Te tengo vigilada.", "Mm. Vos.", "No toques nada.", "Andá con cuidado."},
            {"Buenas.", "Hola, Akari.", "¿Todo bien?", "Día largo, ¿no?"},
            {"¡Akari! Qué bueno verte.", "Se habla bien de vos.", "Pasá, pasá.", "Gracias por lo que hacés."},
            {"¡Es ella! ¡Hola, Akari!", "Sin vos no llegábamos.", "Lo que necesites, pedilo.", "Los chicos quieren ser como vos."}};
    private static final Map<ServerPlayer, Integer> NIVEL = new WeakHashMap<>();

    public static void tick(ServerPlayer j) {
        if (j.isSpectator() || j.isSleeping()) return;
        int nivel = Honor.nivel(j);
        Integer antes = NIVEL.put(j, nivel);
        boolean cambio = antes != null && antes != nivel;
        var cerca = ((ServerLevel) j.level()).getEntitiesOfClass(PathfinderMob.class, j.getBoundingBox().inflate(6, 2, 6),
                m -> (m instanceof Habitante || m instanceof Personaje) && !m.isNoAi() && !m.isSleeping() && m.hasLineOfSight(j));
        if (cerca.isEmpty()) return;
        var m = cerca.get(j.getRandom().nextInt(cerca.size()));
        if (nivel != 2) m.getLookControl().setLookAt(j);
        // A quien le cae mal, se le aparta.
        if (nivel <= 1 && m.distanceTo(j) < 3.5) {
            var lejos = m.position().subtract(j.position()).normalize().scale(4).add(m.position());
            m.getNavigation().moveTo(lejos.x, lejos.y, lejos.z, 1.0);
        }
        if (!cambio && !Esperas.usar(j, "reaccion", nivel == 2 ? 900 : 300)) return;
        if (nivel >= 2) m.swing(net.minecraft.world.InteractionHand.OFF_HAND, true);
        String nombre = ((Trabajador) m).nombreVisible();
        String frase = FRASES[nivel][j.getRandom().nextInt(FRASES[nivel].length)];
        j.displayClientMessage(Component.literal((nivel <= 1 ? "§c" : nivel >= 3 ? "§a" : "§7") + nombre + ": §f" + frase), false);
        if (nivel >= 3 && Esperas.usar(j, "regalo_honor", 12000)) {
            j.getInventory().placeItemBackInInventory(new ItemStack(nivel == 4 ? Items.GOLDEN_CARROT : Items.BREAD, 2));
            j.displayClientMessage(Component.literal("§7" + nombre + " te deja algo de comer."), false);
        }
    }

    private Reacciones() { }
}
