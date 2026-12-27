package com.tercerimpacto.social;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.rol.Rolplay;
import com.tercerimpacto.sistemas.Sistemas;

/** Eventos con objetivo y reloj. No cumplirlos no castiga: se pierde el premio. */
public final class Alertas {
    /** evento "llegar" = hay que ir hasta un punto marcado con humo. */
    private record Alerta(String titulo, Rol rol, String mensaje, String evento, int meta, int minutos,
            Supplier<ItemStack> premio, Supplier<? extends Item> necesita) { }

    private static final class Activa {
        final Alerta alerta;
        final long vence;
        final BlockPos lugar;
        int hecho;

        Activa(Alerta alerta, long vence, BlockPos lugar) {
            this.alerta = alerta;
            this.vence = vence;
            this.lugar = lugar;
        }
    }

    private static final Map<ServerPlayer, Activa> ACTIVAS = new WeakHashMap<>();
    private static final Map<ServerPlayer, Long> PROXIMA = new WeakHashMap<>();
    private static List<Alerta> todas;

    private static List<Alerta> todas() {
        if (todas != null) return todas;
        return todas = List.of(
                new Alerta("Concurso de cosecha", Rol.MARI, "¡Concurso! Seis plantas cosechadas y ganás.",
                        "cosechar", 6, 10, () -> new ItemStack(Sistemas.CALDO.get(), 3), null),
                new Alerta("Alarma en el perímetro", Rol.MISATO, "Movimiento en el perímetro. Limpialo.",
                        "baja", 5, 8, () -> new ItemStack(Items.IRON_INGOT, 4), null),
                new Alerta("Siembra de emergencia", Rol.RITSUKO, "Se perdió un cultivo de la nave. Hay que resembrar.",
                        "plantar", 5, 10, () -> new ItemStack(Items.BONE_MEAL, 8), null),
                new Alerta("Comedor sin verdura", Rol.MISATO, "No hay nada fresco para la cena. Lavá un lote.",
                        "lavar", 1, 12, () -> new ItemStack(Items.CHARCOAL, 8), null),
                new Alerta("Día de la amistad", Rol.MARI, "Hoy se saluda, gatita. A tres, sin excusas.",
                        "saludo", 3, 8, () -> new ItemStack(Items.COOKIE, 8), null),
                new Alerta("Noche de historias", Rol.ASUKA, "Van a contar historias. Sentate un rato, si querés.",
                        "sentarse", 20, 8, () -> new ItemStack(Items.BREAD, 4), null),
                new Alerta("Frío repentino", Rol.RITSUKO, "Bajó la temperatura. Acercate a un fuego, agachate y quedate.",
                        "fuego", 1, 5, () -> new ItemStack(Sistemas.CALDO.get(), 2), null),
                new Alerta("Ronda de mate", Rol.MISATO, "Turno largo para todos. Convidá unos mates.",
                        "mate", 2, 8, () -> new ItemStack(Items.SUGAR, 6), Rolplay.MATE),
                new Alerta("Álbum de la aldea", Rol.MARI, "Estoy armando un álbum. Traeme dos fotos… bueno, sacalas.",
                        "foto", 2, 10, () -> new ItemStack(Items.GLOW_BERRIES, 8), Rolplay.CAMARA),
                new Alerta("Pedido musical", Rol.ASUKA, "Está todo muy callado. Tocá algo. No es un pedido.",
                        "armonica", 1, 6, () -> new ItemStack(Items.PUMPKIN_PIE, 2), Rolplay.ARMONICA),
                new Alerta("Gato perdido", Rol.MARI, "Se perdió el gato del muelle. Buscá el humo.",
                        "llegar", 1, 8, () -> new ItemStack(Items.COD, 4), null),
                new Alerta("Envío extraviado", Rol.MISATO, "Un paquete cayó fuera de ruta. Seguí el humo.",
                        "llegar", 1, 8, () -> new ItemStack(Items.IRON_INGOT, 6), null));
    }

    public static int cuantas() {
        return todas().size();
    }

    public static void tick(ServerPlayer j) {
        if (j.isSpectator()) return;
        long ahora = j.level().getGameTime();
        Activa a = ACTIVAS.get(j);
        if (a == null) {
            Long proxima = PROXIMA.get(j);
            if (proxima == null) {
                PROXIMA.put(j, ahora + 4800);
            } else if (ahora >= proxima && !j.isCreative()) {
                // Si no se puede armar (sin terreno o sin el objeto), se prueba con otro más tarde.
                PROXIMA.put(j, ahora + (empezar(j, j.getRandom().nextInt(cuantas())) ? 12000 + j.getRandom().nextInt(6000) : 600));
            }
            return;
        }
        if (ahora >= a.vence) {
            ACTIVAS.remove(j);
            j.displayClientMessage(Component.literal("§7Se terminó el tiempo: " + a.alerta.titulo() + "."), false);
            return;
        }
        if (a.lugar == null) return;
        ((ServerLevel) j.level()).sendParticles(j, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, a.lugar.getX() + 0.5,
                a.lugar.getY() + 3, a.lugar.getZ() + 0.5, 4, 0.2, 2, 0.2, 0.01);
        if (j.blockPosition().distSqr(a.lugar) < 6 * 6) cumplir(j, a);
    }

    public static boolean empezar(ServerPlayer j, int cual) {
        Alerta alerta = todas().get(cual);
        if (alerta.necesita() != null && !j.getInventory().contains(s -> s.is(alerta.necesita().get()))) return false;
        ServerLevel nivel = (ServerLevel) j.level();
        BlockPos lugar = null;
        if (alerta.evento().equals("llegar")) {
            double angulo = j.getRandom().nextDouble() * Math.PI * 2;
            int lejos = 30 + j.getRandom().nextInt(30);
            int x = j.getBlockX() + (int) (Math.cos(angulo) * lejos), z = j.getBlockZ() + (int) (Math.sin(angulo) * lejos);
            if (Progreso.aBordo(j) || !nivel.isLoaded(new BlockPos(x, j.getBlockY(), z))) return false;
            lugar = new BlockPos(x, nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (!nivel.getBlockState(lugar.below()).getFluidState().isEmpty()) return false;
            if (alerta.titulo().startsWith("Gato")) EntityType.CAT.spawn(nivel, lugar, EntitySpawnReason.EVENT);
        }
        ACTIVAS.put(j, new Activa(alerta, nivel.getGameTime() + alerta.minutos() * 1200L, lugar));
        j.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§c¡Evento!")));
        j.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§f" + alerta.titulo())));
        nivel.playSound(null, j.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.8F, 1.0F);
        Mensajes.recibir(j, alerta.rol(), alerta.mensaje() + " (Tenés " + alerta.minutos() + " min.)");
        return true;
    }

    public static void evento(ServerPlayer j, String que, int n) {
        Activa a = ACTIVAS.get(j);
        if (a == null || !a.alerta.evento().equals(que)) return;
        a.hecho += n;
        if (a.hecho >= a.alerta.meta()) cumplir(j, a);
    }

    private static void cumplir(ServerPlayer j, Activa a) {
        ACTIVAS.remove(j);
        ItemStack premio = a.alerta.premio().get();
        String que = premio.getCount() + " × " + premio.getHoverName().getString();
        j.getInventory().placeItemBackInInventory(premio);
        Mensajes.recibir(j, a.alerta.rol(), "¡Lo lograste! Tomá: " + que + ".");
        Honor.sumar(j, 2, a.alerta.titulo().toLowerCase(java.util.Locale.ROOT));
        Progreso.premiar(j, 30, 25);
        j.giveExperiencePoints(30);
        j.level().playSound(null, j.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
    }

    public static List<String> lineas(ServerPlayer j) {
        List<String> salida = new ArrayList<>();
        Activa a = ACTIVAS.get(j);
        if (a == null) return salida;
        long minutos = (a.vence - j.level().getGameTime()) / 1200 + 1;
        String avance = a.lugar != null ? " a " + (int) Math.sqrt(j.blockPosition().distSqr(a.lugar)) / 5 * 5 + " m"
                : a.alerta.meta() > 1 ? " " + Math.min(a.hecho, a.alerta.meta()) + "/" + a.alerta.meta() : "";
        salida.add("A|0|" + a.alerta.titulo() + avance + " (" + minutos + " min)");
        return salida;
    }

    private Alertas() { }
}
