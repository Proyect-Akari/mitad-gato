package com.tercerimpacto.social;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.tercerimpacto.mundo.Zonas;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;

/** El expediente de Akari: siete piezas escondidas en salas a las que no debería entrar. */
public final class Secreto {
    private record Pista(String sala, String donde, String hallazgo) { }

    private static final Pista[] PISTAS = {
            new Pista("registro", "la oficina de registro",
                    "Alta de ingreso: «AKAGI, A.». La fecha está borrada. Firma: R. Akagi."),
            new Pista("farmacia", "la farmacia",
                    "Receta mensual sin nombre: supresores de rasgos felinos. La dosis baja cada año."),
            new Pista("laboratorio", "un laboratorio",
                    "Cuaderno: «No es un arma. Si alguien vuelve a llamarla espécimen, renuncio»."),
            new Pista("misato", "el despacho de Misato",
                    "Orden de traslado al Páramo. Motivo: «que nadie la encuentre antes de que pueda elegir»."),
            new Pista("pilotos", "la sala de pilotos",
                    "Una foto doblada: una nena con orejas, dormida en una cabina. Atrás: «No se lo digas. —A.»"),
            new Pista("comunicaciones", "comunicaciones",
                    "Una cinta: la voz de Ritsuko, bajita. «Perdoname por no ir. Voy a ir»."),
            new Pista("puente", "el puente de mando",
                    "Último sello: «Se cierra a pedido de la interesada». La línea de la firma está vacía. Es tuya.")};

    private static final Map<ServerPlayer, BlockPos> DONDE = new WeakHashMap<>();
    private static final Map<ServerPlayer, Integer> BUSCANDO = new WeakHashMap<>();

    private static int paso(ServerPlayer j) {
        return Progreso.ver(j, "secreto");
    }

    /** Se llama una vez por segundo: hay que quedarse agachada y quieta en la sala. */
    public static void tick(ServerPlayer j) {
        int n = paso(j);
        if (n >= PISTAS.length || j.isSpectator() || Progreso.ver(j, "tarjeta_dada") == 0) return;
        ServerLevel nivel = (ServerLevel) j.level();
        BlockPos aqui = j.blockPosition(), antes = DONDE.put(j, aqui);
        if (!j.isShiftKeyDown() || !aqui.equals(antes) || !PISTAS[n].sala().equals(Zonas.tipo(nivel, aqui))) {
            BUSCANDO.remove(j);
            return;
        }
        int s = BUSCANDO.merge(j, 1, Integer::sum);
        j.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        nivel.sendParticles(ParticleTypes.ENCHANT, j.getX(), j.getY() + 1, j.getZ(), 20, 1.5, 0.5, 1.5, 0.2);
        if (s < 5) {
            j.displayClientMessage(Component.literal("§7Revisás cajones y archivos… " + s + "/5"), true);
            return;
        }
        BUSCANDO.remove(j);
        hallar(j);
    }

    public static void hallar(ServerPlayer j) {
        int n = paso(j);
        if (n >= PISTAS.length) return;
        Progreso.poner(j, "secreto", n + 1);
        j.level().playSound(null, j.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
        j.displayClientMessage(Component.literal("§6Expediente " + (n + 1) + "/" + PISTAS.length + ": §f§o" + PISTAS[n].hallazgo()), false);
        j.giveExperiencePoints(30);
        if (n == 2) Mensajes.recibir(j, Rol.RITSUKO, "Falta un cuaderno de mi laboratorio. No voy a preguntar. Todavía.");
        if (n == 4) Mensajes.recibir(j, Rol.RITSUKO, "Ya sé lo que estás buscando. Cuando termines, hablamos. Si querés.");
        if (n == PISTAS.length - 1) {
            Progreso.poner(j, "acc_" + Zonas.Area.LABORATORIO.name(), -1);
            Progreso.premiar(j, 300, 200);
            j.getInventory().placeItemBackInInventory(new ItemStack(Items.DIAMOND, 5));
            Mensajes.recibir(j, Rol.RITSUKO, "El laboratorio queda abierto para vos. Vení cuando quieras. Lo digo en serio.");
        }
    }

    /** La pista siguiente, para la lista de misiones y el comando. */
    public static List<String> lineas(ServerPlayer j) {
        int n = paso(j);
        if (n >= PISTAS.length || Progreso.ver(j, "tarjeta_dada") == 0) return List.of();
        return List.of("E|0|" + PISTAS[n].donde() + ", cubierta " + Zonas.cubierta(PISTAS[n].sala()));
    }

    public static void ver(ServerPlayer j) {
        int n = paso(j);
        for (int i = 0; i < n; i++) {
            j.displayClientMessage(Component.literal("§6" + (i + 1) + ". §f§o" + PISTAS[i].hallazgo()), false);
        }
        j.displayClientMessage(Component.literal(n >= PISTAS.length ? "§aExpediente completo."
                : "§7Siguiente pista: " + PISTAS[n].donde() + " (cubierta " + Zonas.cubierta(PISTAS[n].sala())
                        + "). Quedate agachada y quieta adentro."), false);
    }

    private Secreto() { }
}
