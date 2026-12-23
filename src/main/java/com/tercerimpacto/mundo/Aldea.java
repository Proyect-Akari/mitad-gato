package com.tercerimpacto.mundo;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

import com.tercerimpacto.Contenido;

/** La gran aldea de WILLE. u = este, v = sur; la altura 0 es el primer bloque libre. */
final class Aldea {
    static void principal(Obra o) {
        int a = Sitio.MEDIO_U, b = Sitio.MEDIO_V;
        o.caja(-a, 0, -b, a, 22, b, Blocks.AIR);
        o.caja(-a, -6, -b, a, -2, b, Blocks.DIRT);
        o.caja(-a, -1, -b, a, -1, b, Blocks.GRASS_BLOCK);
        // Caminos principales y plaza.
        o.caja(-60, -1, -2, 60, -1, 2, Blocks.DIRT_PATH);
        o.caja(-2, -1, -52, 2, -1, 52, Blocks.DIRT_PATH);
        o.caja(-12, -1, -12, 12, -1, 12, Blocks.STONE_BRICKS);
        o.poner(0, -1, 0, Contenido.ASCENSOR.get());
        for (int u : new int[] {-8, 8}) {
            for (int v : new int[] {-8, 8}) o.poner(u, 0, v, Contenido.BRASERO.get());
        }
        for (int u : new int[] {-12, 12}) {
            for (int v : new int[] {-12, 12}) o.caja(u, 0, v, u, 4, v, Blocks.STRIPPED_SPRUCE_LOG);
            o.caja(u, 4, -11, u, 4, 11, Contenido.GUIRNALDA.get());
        }
        o.caja(-11, 4, -12, 11, 4, -12, Contenido.GUIRNALDA.get());
        o.caja(-11, 4, 12, 11, 4, 12, Contenido.GUIRNALDA.get());

        // Viviendas: dos hileras al norte y una al sur.
        for (int u = -56; u <= 44; u += 20) {
            if (u == -16 || u == 4) continue;
            casa(o, u, -34, 1);
            casa(o, u, -52, 1);
            casa(o, u, 40, -1);
        }
        cabana(o);
        campos(o);
        huerta(o);
        estanque(o);
        maderera(o);

        // Taller, cocina comunal, puesto médico y almacén.
        nave(o, -30, -18, -16, -6);
        o.poner(-27, 0, -15, Blocks.ANVIL);
        o.poner(-25, 0, -15, Blocks.CRAFTING_TABLE);
        o.poner(-23, 0, -15, Blocks.BLAST_FURNACE);
        o.caja(-21, 0, -15, -19, 1, -14, Contenido.CHATARRA.get());

        nave(o, 16, -18, 30, -6);
        for (int u = 19; u <= 25; u += 3) o.poner(u, 0, -15, Blocks.SMOKER);
        o.caja(19, 0, -10, 27, 0, -10, Blocks.SPRUCE_SLAB);
        o.cofre(28, 0, -15, "comedor", Direction.SOUTH);

        nave(o, -30, 6, -16, 18);
        o.caja(-27, 0, 15, -26, 0, 16, Blocks.WHITE_WOOL);
        o.caja(-23, 0, 15, -22, 0, 16, Blocks.WHITE_WOOL);
        o.poner(-19, 0, 16, Blocks.BREWING_STAND);
        o.cofre(-18, 0, 16, "medico", Direction.NORTH);

        nave(o, 16, 6, 30, 18);
        for (int u = 18; u <= 28; u += 4) o.caja(u, 0, 14, u + 1, 2, 16, Blocks.BARREL);
        o.cofre(20, 0, 9, "almacen", Direction.SOUTH);
        o.cofre(26, 0, 9, "almacen", Direction.SOUTH);

        // Garitas en las esquinas y faroles a lo largo de los caminos.
        for (int u : new int[] {-a + 1, a - 1}) {
            for (int v : new int[] {-b + 1, b - 1}) {
                o.caja(u - 1, 0, v - 1, u + 1, 6, v + 1, Contenido.HORMIGON.get());
                o.caja(u, 0, v, u, 5, v, Blocks.AIR);
                o.caja(u, 0, v > 0 ? v - 1 : v + 1, u, 1, v > 0 ? v - 1 : v + 1, Blocks.AIR);
                o.poner(u, 7, v, Contenido.BALIZA_NERV.get());
            }
        }
        for (int u = -54; u <= 54; u += 12) poste(o, u, 4);
        for (int v = -46; v <= 46; v += 12) poste(o, 4, v);
    }

    private static void poste(Obra o, int u, int v) {
        o.caja(u, 0, v, u, 2, v, Blocks.SPRUCE_FENCE);
        o.poner(u, 3, v, Blocks.LANTERN);
    }

    /** Casa prefabricada de 9x9; frente = hacia dónde mira la puerta en v. */
    private static void casa(Obra o, int u, int v, int frente) {
        o.caja(u, -1, v, u + 8, -1, v + 8, Blocks.SPRUCE_PLANKS);
        o.caja(u, 0, v, u + 8, 3, v + 8, Contenido.LONA.get());
        for (int du : new int[] {0, 8}) {
            for (int dv : new int[] {0, 8}) o.caja(u + du, 0, v + dv, u + du, 3, v + dv, Blocks.STRIPPED_SPRUCE_LOG);
        }
        o.caja(u + 1, 0, v + 1, u + 7, 3, v + 7, Blocks.AIR);
        int puerta = frente > 0 ? v + 8 : v;
        o.caja(u + 4, 0, puerta, u + 4, 1, puerta, Blocks.AIR);
        o.caja(u, 1, v + 3, u, 1, v + 5, Blocks.GLASS);
        o.caja(u + 8, 1, v + 3, u + 8, 1, v + 5, Blocks.GLASS);
        o.caja(u - 1, 4, v - 1, u + 9, 4, v + 9, Blocks.DARK_OAK_SLAB);
        o.caja(u + 1, 4, v + 1, u + 7, 4, v + 7, Blocks.DARK_OAK_PLANKS);
        o.poner(u + 4, 3, v + 4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        int fondo = frente > 0 ? v + 1 : v + 7;
        o.caja(u + 1, 0, fondo, u + 2, 0, fondo, Blocks.RED_WOOL);
        o.caja(u + 6, 0, fondo, u + 7, 0, fondo, Blocks.LIGHT_GRAY_WOOL);
        o.poner(u + 4, 0, fondo, Blocks.BARREL);
        o.poner(u + 1, 0, v + 4, Blocks.CRAFTING_TABLE);
    }

    /** La cabaña amplia de Akari, Asuka y Mari, en el borde este. */
    private static void cabana(Obra o) {
        o.caja(46, -1, -22, 60, -1, -6, Blocks.SPRUCE_PLANKS);
        o.caja(46, 0, -22, 60, 3, -6, Blocks.STRIPPED_BIRCH_WOOD);
        o.caja(47, 0, -21, 59, 3, -7, Blocks.AIR);
        o.caja(60, 1, -19, 60, 2, -9, Blocks.GLASS);
        o.caja(52, 0, -6, 53, 1, -6, Blocks.AIR);
        o.caja(45, 4, -23, 61, 4, -5, Blocks.DARK_OAK_SLAB);
        o.caja(47, 4, -21, 59, 4, -7, Blocks.DARK_OAK_PLANKS);
        o.poner(50, 3, -14, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        o.poner(56, 3, -14, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        o.caja(48, 0, -21, 49, 0, -20, Blocks.GREEN_WOOL);
        o.caja(52, 0, -21, 53, 0, -20, Blocks.RED_WOOL);
        o.caja(56, 0, -21, 57, 0, -20, Blocks.PINK_WOOL);
        o.cofre(48, 0, -8, "cabana", Direction.NORTH);
        o.poner(50, 0, -8, Blocks.CRAFTING_TABLE);
        o.poner(57, 0, -8, Blocks.SMOKER);
    }

    /** Arrozales y trigales al sudoeste, con acequias. */
    private static void campos(Obra o) {
        BlockState tierra = Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
        for (int v = 8; v <= 36; v += 4) {
            o.caja(-60, -1, v, -36, -1, v + 2, tierra);
            o.caja(-60, -1, v + 3, -36, -1, v + 3, Blocks.WATER);
            o.caja(-60, 0, v, -36, 0, v + 2, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 2 + v % 3 * 2));
        }
    }

    private static void huerta(Obra o) {
        BlockState tierra = Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
        for (int v = 8; v <= 32; v += 6) {
            o.caja(36, -1, v, 48, -1, v, tierra);
            o.caja(36, -1, v + 1, 48, -1, v + 1, Blocks.WATER);
            o.caja(36, 0, v, 48, 0, v, Blocks.CARROTS.defaultBlockState().setValue(CropBlock.AGE, 4));
        }
    }

    private static void estanque(Obra o) {
        o.caja(52, -2, 14, 62, -1, 30, Blocks.WATER);
        o.caja(50, -1, 21, 54, -1, 23, Blocks.SPRUCE_PLANKS);
    }

    /** Pila de troncos para la leñadora. */
    private static void maderera(Obra o) {
        for (int v = -18; v <= -8; v += 5) {
            o.caja(-56, 0, v, -50, 1, v + 1, Blocks.SPRUCE_LOG);
        }
        o.poner(-46, 0, -12, Blocks.STONECUTTER);
    }

    /** Barracón de lona abierto hacia el camino central. */
    private static void nave(Obra o, int u0, int v0, int u1, int v1) {
        o.caja(u0, -1, v0, u1, -1, v1, Blocks.SPRUCE_PLANKS);
        o.caja(u0, 0, v0, u1, 3, v1, Contenido.LONA.get());
        o.caja(u0 + 1, 0, v0 + 1, u1 - 1, 3, v1 - 1, Blocks.AIR);
        o.caja(u0, 4, v0, u1, 4, v1, Contenido.LONA.get());
        int puerta = v1 < 0 ? v1 : v0, m = (u0 + u1) / 2;
        o.caja(m - 2, 0, puerta, m + 2, 2, puerta, Blocks.AIR);
        o.poner(m, 3, (v0 + v1) / 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private Aldea() { }
}
