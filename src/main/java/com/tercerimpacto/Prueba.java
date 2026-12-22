package com.tercerimpacto;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.dialogo.Conversaciones;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Rol;

/** Escenario para la prueba automática (solo con la variable de entorno TI_PRUEBA). */
final class Prueba {
    private static int ticks;
    private static Personaje ritsuko;

    static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j)) return;
        ServerLevel nivel = (ServerLevel) j.level();
        ticks++;
        if (ticks == 20) {
            BlockPos base = new BlockPos(j.getBlockX(), 150, j.getBlockZ());
            for (BlockPos p : BlockPos.betweenClosed(base.offset(-9, -1, -9), base.offset(9, 6, 9))) {
                nivel.setBlockAndUpdate(p, p.getY() < base.getY()
                        ? Contenido.ROCA_PETRIFICADA.get().defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            j.teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
            j.setYRot(0);
            j.getAbilities().invulnerable = true;
            nivel.setDayTime(6000);
            int x = -4;
            for (Rol rol : Rol.values()) {
                Personaje p = Contenido.PERSONAJES.get(rol).get()
                        .spawn(nivel, base.offset(x, 0, -3), EntitySpawnReason.COMMAND);
                if (p != null) p.setNoAi(true);
                if (rol == Rol.RITSUKO) ritsuko = p;
                x += 2;
            }
            nivel.setBlockAndUpdate(base.offset(3, 0, 1), Contenido.BRASERO.get().defaultBlockState());
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                    new ItemStack(Contenido.CIGARRILLO.get(), 16));
        }
        if (ticks > 20 && ticks < 300) j.setData(Datos.CORDURA, 8);
        if (ticks == 620 && ritsuko != null) Conversaciones.abrir(j, ritsuko);
    }
}
