package com.tercerimpacto.sistemas;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.mundo.Sitio;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.vehiculo.Vtol;

/** Las dos escenas de la historia: la llegada de WILLE y la huida que termina en el 4x4 de Misato. */
public final class Escenas {
    private record Huida(Entity vehiculo, long vuelta) { }

    private static final Map<UUID, Huida> EN_CURSO = new HashMap<>();

    /** Capítulo 0: a partir del segundo día, el VTOL blanco baja cerca de Akari. Una sola vez. */
    public static void llegada(ServerPlayer j) {
        if (Vtol.enviar(j) == null) return;
        Progreso.poner(j, "llegada", 1);
        titulo(j, "§fWILLE", "§7Un VTOL blanco y azul rompe la neblina");
        j.displayClientMessage(Component.literal("Ritsuko (radio): Te encontramos. No corras: venimos a revisarte, no a encerrarte."), false);
        j.displayClientMessage(Component.literal("Ritsuko (radio): Te dejo una terminal y vendas. Cuando quieras, subí a la nave."), false);
        j.getInventory().placeItemBackInInventory(new ItemStack(Sistemas.PORTATIL.get()));
        j.getInventory().placeItemBackInInventory(new ItemStack(com.tercerimpacto.equipo.Equipo.VENDA.get(), 4));
    }

    /** Capítulo 3: salir de la aldea de noche después de la fiesta. Misato la corta el paso. */
    public static void interceptar(ServerLevel nivel, ServerPlayer j) {
        Progreso.poner(j, "huida", 1);
        var mira = j.getLookAngle().multiply(1, 0, 1).normalize();
        int x = (int) Math.floor(j.getX() + mira.x * 6), z = (int) Math.floor(j.getZ() + mira.z * 6);
        var pos = new net.minecraft.core.BlockPos(x, nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        Entity coche = Contenido.TODOTERRENO.get().spawn(nivel, pos, EntitySpawnReason.EVENT);
        EN_CURSO.put(j.getUUID(), new Huida(coche, nivel.getGameTime() + 160));
        j.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 160, 4, false, false));
        j.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false));
        titulo(j, "§cAlto ahí", "§7Los faros de un 4x4 te cortan el camino");
        j.displayClientMessage(Component.literal("Misato: ¿A los pilares? ¿De noche y sin filtros? Subí."), false);
        j.displayClientMessage(Component.literal("Misato: No estoy enojada. Bueno, sí. Pero primero volvés viva."), false);
    }

    static void seguir(ServerLevel nivel, ServerPlayer j) {
        Huida h = EN_CURSO.get(j.getUUID());
        if (h == null || nivel.getGameTime() < h.vuelta()) return;
        EN_CURSO.remove(j.getUUID());
        if (h.vehiculo() != null) h.vehiculo().discard();
        Sitio.centro(nivel).ifPresent(c -> {
            nivel.getChunk(c.getX() >> 4, c.getZ() >> 4);
            int y = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ() + 6);
            j.teleportTo(c.getX() + 0.5, y, c.getZ() + 6.5);
        });
        j.setHealth(j.getMaxHealth());
        j.displayClientMessage(Component.literal("Ritsuko: Pupilas normales, pulso alto. Descansá. Nadie te va a poner un cerrojo."), false);
    }

    private static void titulo(ServerPlayer j, String arriba, String abajo) {
        j.connection.send(new ClientboundSetTitleTextPacket(Component.literal(arriba)));
        j.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(abajo)));
    }

    private Escenas() { }
}
