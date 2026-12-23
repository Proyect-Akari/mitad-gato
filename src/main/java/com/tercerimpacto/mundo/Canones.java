package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import com.tercerimpacto.Contenido;

/** Cuenca de drenaje: cañones de hormigón con tierra fértil bajo el sedimento. */
public final class Canones {
    static final int FONDO = 48;

    /** Distancia con signo al eje del canal más cercano. */
    public static int eje(int x, int z) {
        return Math.floorMod(x + (int) Math.round(9 * Math.sin(z / 31.0)), 56) - 28;
    }

    static boolean dibujar(Lienzo l, BlockPos o, RandomSource r) {
        var embalse = Lienzo.bioma("embalse");
        for (int x = o.getX(); x < o.getX() + 16; x++) {
            for (int z = o.getZ(); z < o.getZ() + 16; z++) {
                int d = eje(x, z);
                if (Math.abs(d) > 9 || !l.es(x, z, embalse)) continue;
                int arriba = l.suelo(x, z);
                if (arriba <= 34) continue;
                // En las hondonadas el fondo baja en escalones y los muros se levantan como diques.
                int fondo = arriba >= FONDO + 10 ? FONDO : Math.floorDiv(arriba - 6, 4) * 4;
                int borde = Math.max(arriba, fondo + 10);
                boolean extremo = !l.es(x, z - 2, embalse) || !l.es(x, z + 2, embalse);
                if (Math.abs(d) <= 6 && !extremo) canal(l, x, z, d, borde, fondo);
                else if (Math.abs(d) <= 8) pared(l, x, z, d, borde, fondo);
                else if (borde == arriba) l.poner(x, arriba - 1, z, Contenido.HORMIGON.get().defaultBlockState());
            }
        }
        return true;
    }

    private static BlockState hormigon(Lienzo l, int x, int y, int z) {
        return (l.azar(x * 17 + y, z, 6) < 0.18 ? Contenido.HORMIGON_AGRIETADO : Contenido.HORMIGON).get().defaultBlockState();
    }

    private static void canal(Lienzo l, int x, int z, int d, int arriba, int fondo) {
        for (int y = fondo + 1; y <= arriba + 6; y++) l.poner(x, y, z, Blocks.AIR.defaultBlockState());
        double charco = l.azar(Math.floorDiv(x, 4), Math.floorDiv(z, 4), 7);
        l.poner(x, fondo, z, charco < 0.15 ? Blocks.WATER.defaultBlockState()
                : charco < 0.3 ? Blocks.GRAVEL.defaultBlockState() : Contenido.ARENA_CARMESI.get().defaultBlockState());
        // El sustrato se esconde bajo el sedimento.
        boolean fertil = l.azar(Math.floorDiv(x, 3), Math.floorDiv(z, 3), 8) < 0.35;
        l.poner(x, fondo - 1, z, (fertil ? Contenido.SUSTRATO_OSCURO : Contenido.ROCA_PETRIFICADA).get().defaultBlockState());
        l.poner(x, fondo - 2, z, Contenido.ROCA_PETRIFICADA.get().defaultBlockState());
        if (d == -6 && Math.floorMod(z, 32) == 0) {
            for (int y = fondo + 1; y < arriba; y++) {
                l.poner(x, y, z, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
            }
        }
        if (d == 6 && Math.floorMod(z, 3) != 0) {
            l.poner(x, fondo + 6, z, Contenido.TUBERIA.get().defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
    }

    private static void pared(Lienzo l, int x, int z, int d, int arriba, int fondo) {
        for (int y = fondo - 2; y < arriba; y++) {
            boolean franja = Math.floorMod(y, 6) == 0;
            l.poner(x, y, z, franja ? Contenido.HORMIGON_AGRIETADO.get().defaultBlockState() : hormigon(l, x, y, z));
        }
        if (Math.abs(d) == 7 && Math.floorMod(z, 16) == 8) {
            l.poner(x, arriba, z, Contenido.BALIZA_NERV.get().defaultBlockState());
        }
    }

    private Canones() { }
}
