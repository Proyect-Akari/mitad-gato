package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import com.tercerimpacto.Contenido;

/** La frontera Anti-L y la aldea de WILLE. */
final class Asentamiento {
    /** Cortina azul justo donde el pasto termina frente a la tierra roja. */
    static boolean frontera(Lienzo l, BlockPos o, RandomSource r) {
        boolean puso = false;
        for (int x = o.getX(); x < o.getX() + 16; x++) {
            for (int z = o.getZ(); z < o.getZ() + 16; z++) {
                if (l.contaminado(x, z)) continue;
                if (!(l.contaminado(x + 1, z) || l.contaminado(x - 1, z)
                        || l.contaminado(x, z + 1) || l.contaminado(x, z - 1))) continue;
                int base = l.terreno(x, z);
                boolean poste = Math.floorMod(x + z, 11) == 0;
                for (int y = base - 3; y <= base + (poste ? 11 : 9); y++) {
                    BlockState antes = l.ver(x, y, z);
                    boolean libre = antes.canBeReplaced() || antes.is(net.minecraft.tags.BlockTags.LEAVES)
                            || antes.is(net.minecraft.tags.BlockTags.LOGS);
                    if (poste && (libre || y >= base)) {
                        l.poner(x, y, z, y == base + 11 || y == base + 5
                                ? Contenido.PILAR_ANTI_L.get().defaultBlockState()
                                : Contenido.VIGA_OXIDADA.get().defaultBlockState());
                    } else if (libre) {
                        l.poner(x, y, z, Contenido.CORTINA.get().defaultBlockState());
                    }
                }
                puso = true;
            }
        }
        return puso;
    }

    private Asentamiento() { }
}
