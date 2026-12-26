package com.tercerimpacto.npc;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.campo.CampoLData;
import com.tercerimpacto.mundo.Sitio;

/** Puestos avanzados que los NPC levantan fuera de la aldea para ganarle terreno al Campo L. */
final class Puestos {
    static final int MAXIMO = 12;

    record Paso(BlockPos pos, BlockState estado) { }

    static boolean quedanPorHacer(ServerLevel nivel) {
        return CampoLData.de(nivel).lista().size() < MAXIMO;
    }

    /** Un claro llano y seco, fuera de la aldea y apenas más allá de lo ya purificado. */
    static BlockPos sitio(ServerLevel nivel, PathfinderMob npc) {
        var azar = npc.getRandom();
        long ahora = nivel.getGameTime();
        for (int intento = 0; intento < 80; intento++) {
            double a = azar.nextDouble() * Math.PI * 2;
            int lejos = 16 + intento;
            int x = npc.getBlockX() + (int) (Math.cos(a) * lejos), z = npc.getBlockZ() + (int) (Math.sin(a) * lejos);
            if (!nivel.isLoaded(new BlockPos(x, npc.getBlockY(), z))) continue;
            BlockPos p = new BlockPos(x, nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Sitio.dentro(nivel, p) || Math.abs(p.getY() - npc.getBlockY()) > 12) continue;
            boolean cubierto = CampoLData.de(nivel).lista().stream()
                    .anyMatch(pilar -> Math.sqrt(pilar.pos().distSqr(p)) < pilar.radio(ahora) + 6);
            if (!cubierto && llano(nivel, p)) return p;
        }
        return null;
    }

    private static boolean llano(ServerLevel nivel, BlockPos p) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                BlockPos q = p.offset(dx, 0, dz);
                var suelo = nivel.getBlockState(q.below());
                if (!suelo.isSolidRender() || !suelo.getFluidState().isEmpty()) return false;
                for (int h = 0; h < 3; h++) {
                    var libre = nivel.getBlockState(q.above(h));
                    if (!libre.isAir() && !libre.canBeReplaced()) return false;
                }
            }
        }
        return true;
    }

    /** Los bloques en orden de obra: piso, postes, techo, equipo y al final el pilar. */
    static List<Paso> plano(BlockPos c) {
        List<Paso> l = new ArrayList<>();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) l.add(new Paso(c.offset(x, -1, z), Contenido.HORMIGON.get().defaultBlockState()));
        }
        for (int x : new int[] {-2, 2}) {
            for (int z : new int[] {-2, 2}) {
                for (int h = 0; h < 3; h++) l.add(new Paso(c.offset(x, h, z), Blocks.SPRUCE_FENCE.defaultBlockState()));
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 0; z++) l.add(new Paso(c.offset(x, 3, z), Contenido.LONA.get().defaultBlockState()));
        }
        l.add(new Paso(c.offset(-1, 0, -2), Blocks.BARREL.defaultBlockState()));
        l.add(new Paso(c.offset(1, 0, -2), Blocks.CRAFTING_TABLE.defaultBlockState()));
        l.add(new Paso(c.offset(2, 3, 2), Blocks.LANTERN.defaultBlockState()));
        l.add(new Paso(c, Contenido.PILAR_ANTI_L.get().defaultBlockState()));
        return l;
    }

    private Puestos() { }
}
