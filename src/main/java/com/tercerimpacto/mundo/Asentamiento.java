package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LanternBlock;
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

    static boolean aldea(Lienzo l, BlockPos o, RandomSource r) {
        int x = o.getX(), z = o.getZ(), y = l.suelo(x, z);
        if (!l.firme(x, y, z)) return false;
        // Solo en terreno razonablemente llano.
        for (int a = -5; a <= 5; a += 5) {
            for (int b = -5; b <= 5; b += 5) {
                int h = l.suelo(x + a, z + b);
                if (Math.abs(h - y) > 2 || !l.firme(x + a, h, z + b)) return false;
            }
        }
        switch (r.nextInt(5)) {
            case 0, 1, 2 -> casa(l, x, y, z, r);
            case 3 -> plaza(l, x, y, z);
            default -> huerto(l, x, y, z, r);
        }
        return true;
    }

    private static void base(Lienzo l, int x, int y, int z, BlockState piso) {
        l.poner(x, y - 1, z, piso);
        for (int h = -2; h >= -4; h--) {
            if (l.ver(x, y + h, z).canBeReplaced()) l.poner(x, y + h, z, Blocks.DIRT.defaultBlockState());
        }
        for (int h = 0; h <= 6; h++) l.poner(x, y + h, z, Blocks.AIR.defaultBlockState());
    }

    private static BlockState poste() {
        return Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
    }

    /** Cabaña de tablas y lona, con farol, catre y guirnalda en la entrada. */
    private static void casa(Lienzo l, int x, int y, int z, RandomSource r) {
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                base(l, x + a, y, z + b, Blocks.SPRUCE_PLANKS.defaultBlockState());
                boolean esquina = Math.abs(a) == 3 && Math.abs(b) == 3;
                boolean pared = Math.abs(a) == 3 || Math.abs(b) == 3;
                for (int h = 0; h <= 2; h++) {
                    boolean puerta = b == 3 && a == 0 && h < 2;
                    boolean ventana = h == 1 && (Math.abs(a) == 3 && b == 0 || b == -3 && a == 0);
                    if (esquina) l.poner(x + a, y + h, z + b, poste());
                    else if (pared && !puerta && !ventana) {
                        l.poner(x + a, y + h, z + b, h == 0 ? Blocks.SPRUCE_PLANKS.defaultBlockState()
                                : Contenido.LONA.get().defaultBlockState());
                    }
                }
                // Techo de lona a dos aguas.
                l.poner(x + a, y + 3 + (3 - Math.abs(a)) / 2, z + b, Contenido.LONA.get().defaultBlockState());
                if (Math.abs(b) == 3) {
                    for (int h = 3; h < 3 + (3 - Math.abs(a)) / 2; h++) {
                        l.poner(x + a, y + h, z + b, Contenido.LONA.get().defaultBlockState());
                    }
                }
            }
        }
        l.poner(x, y + 3, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        l.poner(x, y + 4, z, Contenido.LONA.get().defaultBlockState());
        BlockState manta = r.nextBoolean() ? Blocks.RED_CARPET.defaultBlockState() : Blocks.LIGHT_GRAY_CARPET.defaultBlockState();
        l.poner(x - 2, y, z - 2, Blocks.HAY_BLOCK.defaultBlockState());
        l.poner(x - 2, y, z - 1, manta);
        l.poner(x + 2, y, z - 2, Blocks.BARREL.defaultBlockState());
        l.poner(x + 2, y + 1, z - 2, Blocks.POTTED_FERN.defaultBlockState());
        l.poner(x + 2, y, z - 1, Blocks.CRAFTING_TABLE.defaultBlockState());
        l.poner(x, y, z, manta);
        for (int a = -3; a <= 3; a++) l.poner(x + a, y + 2, z + 4, Contenido.GUIRNALDA.get().defaultBlockState());
        l.poner(x - 2, y, z + 4, Blocks.POTTED_POPPY.defaultBlockState());
    }

    /** Plaza con brasero, bancos y guirnaldas entre postes. */
    private static void plaza(Lienzo l, int x, int y, int z) {
        for (int a = -5; a <= 5; a++) {
            for (int b = -5; b <= 5; b++) {
                if (a * a + b * b > 27) continue;
                base(l, x + a, y, z + b, (a + b) % 3 == 0 ? Blocks.COARSE_DIRT.defaultBlockState()
                        : Blocks.DIRT_PATH.defaultBlockState());
            }
        }
        l.poner(x, y - 1, z, Blocks.STONE_BRICKS.defaultBlockState());
        l.poner(x, y, z, Contenido.BRASERO.get().defaultBlockState());
        for (Direction d : Direction.Plane.HORIZONTAL) {
            l.poner(x + d.getStepX() * 2, y, z + d.getStepZ() * 2, Blocks.SPRUCE_SLAB.defaultBlockState());
        }
        for (int a = -3; a <= 3; a += 6) {
            for (int b = -3; b <= 3; b += 6) {
                for (int h = 0; h <= 3; h++) l.poner(x + a, y + h, z + b, fence(h));
            }
        }
        for (int i = -2; i <= 2; i++) {
            l.poner(x + i, y + 3, z - 3, Contenido.GUIRNALDA.get().defaultBlockState());
            l.poner(x + i, y + 3, z + 3, Contenido.GUIRNALDA.get().defaultBlockState());
        }
    }

    private static BlockState fence(int altura) {
        BlockState valla = Blocks.SPRUCE_FENCE.defaultBlockState();
        return altura == 3 ? valla.setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true) : valla;
    }

    /** Pequeño cultivo cercado con una acequia. */
    private static void huerto(Lienzo l, int x, int y, int z, RandomSource r) {
        for (int a = -4; a <= 4; a++) {
            for (int b = -3; b <= 3; b++) {
                boolean borde = Math.abs(a) == 4 || Math.abs(b) == 3;
                if (borde) {
                    base(l, x + a, y, z + b, Blocks.COARSE_DIRT.defaultBlockState());
                    if (!(a == 0 && b == 3)) {
                        boolean enX = Math.abs(b) == 3;
                        BlockState valla = Blocks.SPRUCE_FENCE.defaultBlockState()
                                .setValue(CrossCollisionBlock.EAST, enX && a < 4).setValue(CrossCollisionBlock.WEST, enX && a > -4)
                                .setValue(CrossCollisionBlock.SOUTH, Math.abs(a) == 4 && b < 3)
                                .setValue(CrossCollisionBlock.NORTH, Math.abs(a) == 4 && b > -3);
                        l.poner(x + a, y, z + b, valla);
                    }
                } else if (b == 0) {
                    base(l, x + a, y, z + b, Blocks.WATER.defaultBlockState());
                } else {
                    base(l, x + a, y, z + b, Blocks.FARMLAND.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
                    l.poner(x + a, y, z + b, (a % 2 == 0 ? Blocks.WHEAT : Blocks.CARROTS).defaultBlockState()
                            .setValue(a % 2 == 0 ? net.minecraft.world.level.block.CropBlock.AGE
                                    : net.minecraft.world.level.block.CropBlock.AGE, 3 + r.nextInt(5)));
                }
            }
        }
    }

    private Asentamiento() { }
}
