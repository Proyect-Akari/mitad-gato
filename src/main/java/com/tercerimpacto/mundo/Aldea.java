package com.tercerimpacto.mundo;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;

import com.tercerimpacto.Contenido;

/** La primera aldea de WILLE, justo bajo la nave. La altura 0 es el primer bloque libre. */
final class Aldea {
    static void principal(Obra o) {
        o.caja(-30, 0, -20, 30, 8, 20, Blocks.AIR);
        o.caja(-30, -4, -20, 30, -2, 20, Blocks.DIRT);
        o.caja(-30, -1, -20, 30, -1, 20, Blocks.GRASS_BLOCK);
        // Plaza, caminos, brasero y plataforma de embarque.
        o.caja(-7, -1, -7, 7, -1, 7, Blocks.STONE_BRICKS);
        o.caja(-24, -1, -1, 17, -1, 1, Blocks.DIRT_PATH);
        o.poner(0, -1, 0, Contenido.ASCENSOR.get());
        o.poner(-5, 0, -5, Contenido.BRASERO.get());
        o.poner(5, 0, 5, Contenido.BRASERO.get());
        o.poner(5, 0, -5, Contenido.BRASERO.get());
        for (int u : new int[] {-7, 7}) {
            for (int v : new int[] {-7, 7}) o.caja(u, 0, v, u, 3, v, Blocks.STRIPPED_SPRUCE_LOG);
            o.caja(u, 3, -6, u, 3, 6, Contenido.GUIRNALDA.get());
        }
        o.caja(-6, 3, -7, 6, 3, -7, Contenido.GUIRNALDA.get());
        o.caja(-6, 3, 7, 6, 3, 7, Contenido.GUIRNALDA.get());

        // Cabaña del borde este: Akari, Asuka y Mari, con ventanal hacia la frontera.
        o.caja(16, -1, -7, 28, -1, 7, Blocks.SPRUCE_PLANKS);
        o.caja(16, 0, -7, 28, 3, 7, Blocks.STRIPPED_BIRCH_WOOD);
        o.caja(17, 0, -6, 27, 3, 6, Blocks.AIR);
        o.caja(28, 1, -5, 28, 2, 5, Blocks.GLASS);
        o.caja(16, 0, 0, 16, 1, 0, Blocks.AIR);
        o.caja(15, 4, -8, 29, 4, 8, Blocks.DARK_OAK_SLAB);
        o.caja(17, 4, -6, 27, 4, 6, Blocks.DARK_OAK_PLANKS);
        for (int u : new int[] {19, 25}) {
            o.poner(u, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        o.caja(18, 0, -6, 19, 0, -5, Blocks.GREEN_WOOL); // Akari
        o.caja(22, 0, -6, 23, 0, -5, Blocks.RED_WOOL);   // Asuka
        o.caja(26, 0, -6, 27, 0, -5, Blocks.PINK_WOOL);  // Mari
        o.cofre(18, 0, 6, "cabana", Direction.NORTH);
        o.poner(20, 0, 6, Blocks.CRAFTING_TABLE);
        o.poner(21, 0, 6, Blocks.SMOKER);
        o.caja(22, 0, -1, 24, 0, 1, Blocks.BROWN_CARPET);

        // Almacén al oeste.
        casilla(o, -27, -7, -17, 7, -17);
        for (int v = -5; v <= 5; v += 5) o.caja(-26, 0, v, -24, 1, v + 1, Blocks.BARREL);
        o.cofre(-20, 0, -5, "almacen", Direction.SOUTH);
        o.cofre(-20, 0, 5, "almacen", Direction.NORTH);

        // Puesto médico y de mando.
        casilla(o, -6, 11, 6, 18, 11);
        o.caja(-4, 0, 16, -3, 0, 17, Blocks.WHITE_WOOL);
        o.caja(3, 0, 16, 4, 0, 17, Blocks.WHITE_WOOL);
        o.poner(0, 0, 17, Blocks.BREWING_STAND);
        o.poner(1, 0, 17, Blocks.CARTOGRAPHY_TABLE);
        o.cofre(-1, 0, 17, "medico", Direction.NORTH);

        // Garitas del perímetro.
        for (int u : new int[] {-29, 29}) {
            for (int v : new int[] {-19, 19}) {
                o.caja(u - 1, 0, v - 1, u + 1, 4, v + 1, Contenido.HORMIGON.get());
                o.caja(u, 0, v, u, 3, v, Blocks.AIR);
                o.caja(u, 0, v > 0 ? v - 1 : v + 1, u, 1, v > 0 ? v - 1 : v + 1, Blocks.AIR);
                o.poner(u, 2, v > 0 ? v - 1 : v + 1, Blocks.IRON_BARS);
                o.poner(u, 5, v, Contenido.BALIZA_NERV.get());
            }
        }
    }

    /** Barracón abierto de lona con postes; la puerta mira a la plaza. */
    private static void casilla(Obra o, int u0, int v0, int u1, int v1, int lado) {
        o.caja(u0, -1, v0, u1, -1, v1, Blocks.SPRUCE_PLANKS);
        o.caja(u0, 0, v0, u1, 3, v1, Contenido.LONA.get());
        o.caja(u0 + 1, 0, v0 + 1, u1 - 1, 3, v1 - 1, Blocks.AIR);
        o.caja(u0, 4, v0, u1, 4, v1, Contenido.LONA.get());
        if (v0 > 0) o.caja(-1, 0, v0, 1, 2, v0, Blocks.AIR);
        else o.caja(u1, 0, -1, u1, 2, 1, Blocks.AIR);
        o.poner((u0 + u1) / 2, 3, (v0 + v1) / 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private Aldea() { }
}
