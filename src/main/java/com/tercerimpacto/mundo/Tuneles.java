package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.TercerImpacto;

/**
 * Corredores de servicio en una rejilla de 80 bloques, a y=40. Se dibujan columna
 * por columna, así encajan entre chunks sin importar el orden de generación.
 */
final class Tuneles {
    static final int PASO = 80;
    static final int PISO = 40;
    private static final ResourceKey<LootTable> BOTIN =
            ResourceKey.create(Registries.LOOT_TABLE, TercerImpacto.id("chests/bunker"));

    static boolean dibujar(Lienzo l, BlockPos o, RandomSource r) {
        BlockState aire = Blocks.CAVE_AIR.defaultBlockState();
        for (int x = o.getX(); x < o.getX() + 16; x++) {
            for (int z = o.getZ(); z < o.getZ() + 16; z++) {
                int dx = Math.floorMod(x, PASO) - 40, dz = Math.floorMod(z, PASO) - 40;
                int cx = Math.floorDiv(x, PASO), cz = Math.floorDiv(z, PASO);
                boolean corredor = Math.abs(dx) <= 2 || Math.abs(dz) <= 2;
                boolean bunker = dx >= 2 && dx <= 8 && dz >= 2 && dz <= 8 && l.azar(cx, cz, 1) < 0.45;
                boolean pozo = Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && l.azar(cx, cz, 2) < 0.6;
                // Bóveda botánica sellada, en el cuadrante opuesto al búnker.
                boolean boveda = dx <= -2 && dx >= -8 && dz <= -2 && dz >= -8 && l.azar(cx, cz, 9) < 0.3;
                // Una sala solo se construye si queda enterrada entera, nunca cortada a la mitad.
                bunker = bunker && enterrada(l, cx * PASO + 42, cz * PASO + 42);
                boveda = boveda && enterrada(l, cx * PASO + 32, cz * PASO + 32);
                if (!corredor && !bunker && !boveda || !l.contaminado(x, z)) continue;
                // En las cuencas bajas el túnel quedaría a la vista: ahí se corta.
                if (!bunker && !boveda && l.suelo(x, z) < PISO + 9) continue;
                if (bunker) sala(l, x, z, dx, dz);
                if (boveda) boveda(l, x, z, dx, dz);
                if (corredor && !(bunker && dx >= 3 && dz >= 3) && !(boveda && dx <= -3 && dz <= -3)) {
                    pasillo(l, x, z, dx, dz, bunker || boveda, aire);
                    compuerta(l, x, z, dx, dz);
                }
                if (pozo) escalera(l, x, z, dx, dz);
            }
        }
        return true;
    }

    /** Mira las esquinas y el centro de una sala de 7x7 que empieza en (x, z). */
    private static boolean enterrada(Lienzo l, int x, int z) {
        for (int a = 0; a <= 6; a += 3) {
            for (int b = 0; b <= 6; b += 3) {
                if (l.terreno(x + a, z + b) < PISO + 9) return false;
            }
        }
        return true;
    }

    private static BlockState muro(Lienzo l, int x, int y, int z) {
        double n = l.azar(x * 31 + y, z, 3);
        return (n < 0.22 ? Contenido.HORMIGON_AGRIETADO : Contenido.HORMIGON).get().defaultBlockState();
    }

    private static void pasillo(Lienzo l, int x, int z, int dx, int dz, boolean junto, BlockState aire) {
        boolean interior = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
        l.poner(x, PISO, z, muro(l, x, PISO, z));
        l.poner(x, PISO + 4, z, muro(l, x, PISO + 4, z));
        // Tramos inundados hasta el tobillo.
        boolean inundado = l.azar(Math.floorDiv(x, 16), Math.floorDiv(z, 16), 4) < 0.2;
        for (int y = PISO + 1; y <= PISO + 3; y++) {
            if (!interior) {
                l.poner(x, y, z, muro(l, x, y, z));
                continue;
            }
            l.poner(x, y, z, inundado && y == PISO + 1 ? Blocks.WATER.defaultBlockState() : aire);
        }
        boolean largoX = Math.abs(dz) <= 2 && Math.abs(dx) > 2;
        boolean largoZ = Math.abs(dx) <= 2 && Math.abs(dz) > 2;
        if (junto || !largoX && !largoZ) return;
        Direction.Axis eje = largoX ? Direction.Axis.X : Direction.Axis.Z;
        int lado = largoX ? dz : dx;
        int recorrido = largoX ? x : z;
        if (lado == -1) {
            l.poner(x, PISO + 3, z, Contenido.TUBERIA.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, eje));
        }
        if (lado == 1 && l.azar(x, z, 5) < 0.6) {
            // Cables muertos colgando, a veces arrancados.
            l.poner(x, PISO + 3, z, Contenido.CABLE.get().defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, Math.floorMod(recorrido, 7) == 0 ? Direction.Axis.Y : eje));
        }
    }

    /** Búnker sellado: puerta de hierro con botón, catre, estantes y un cofre. */
    private static void sala(Lienzo l, int x, int z, int dx, int dz) {
        boolean pared = dx == 2 || dx == 8 || dz == 2 || dz == 8;
        l.poner(x, PISO, z, muro(l, x, PISO, z));
        l.poner(x, PISO + 4, z, muro(l, x, PISO + 4, z));
        for (int y = PISO + 1; y <= PISO + 3; y++) {
            l.poner(x, y, z, pared ? muro(l, x, y, z) : Blocks.CAVE_AIR.defaultBlockState());
        }
        if (dx == 2 && dz == 5) {
            BlockState puerta = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
            l.poner(x, PISO + 1, z, puerta);
            l.poner(x, PISO + 2, z, puerta.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
        BlockState boton = Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL);
        if (dx == 1 && dz == 4) l.poner(x, PISO + 2, z, boton.setValue(ButtonBlock.FACING, Direction.WEST));
        if (dx == 3 && dz == 4) l.poner(x, PISO + 2, z, boton.setValue(ButtonBlock.FACING, Direction.EAST));
        if (dx == 7 && dz == 7) {
            l.poner(x, PISO + 1, z, Blocks.CHEST.defaultBlockState());
            RandomizableContainer.setBlockEntityLootTable(l.nivel(), l.nivel().getRandom(),
                    new BlockPos(x, PISO + 1, z), BOTIN);
        }
        if (dx == 7 && (dz == 3 || dz == 4)) l.poner(x, PISO + 1, z, Blocks.GRAY_WOOL.defaultBlockState());
        if (dx == 4 && dz == 7) l.poner(x, PISO + 1, z, Blocks.BARREL.defaultBlockState());
        if (dx == 5 && dz == 7) l.poner(x, PISO + 1, z, Blocks.CRAFTING_TABLE.defaultBlockState());
        if ((dx == 4 || dx == 5) && dz == 7) l.poner(x, PISO + 2, z, Contenido.CHATARRA.get().defaultBlockState());
    }

    /** Compuertas abiertas a 20 bloques de cada cruce, listas para trabarlas. */
    private static void compuerta(Lienzo l, int x, int z, int dx, int dz) {
        boolean alX = dx == 20 && Math.abs(dz) <= 1, alZ = dz == 20 && Math.abs(dx) <= 1;
        if (!alX && !alZ) return;
        BlockState hoja = Contenido.COMPUERTA.get().defaultBlockState()
                .setValue(DoorBlock.FACING, alX ? Direction.EAST : Direction.SOUTH).setValue(DoorBlock.OPEN, true);
        l.poner(x, PISO + 1, z, hoja);
        l.poner(x, PISO + 2, z, hoja.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        l.poner(x, PISO + 3, z, Contenido.VIGA_OXIDADA.get().defaultBlockState());
    }

    /** Bóveda botánica: luz violeta, naranjos injertados y semillas intactas. */
    private static void boveda(Lienzo l, int x, int z, int dx, int dz) {
        boolean pared = dx == -2 || dx == -8 || dz == -2 || dz == -8;
        l.poner(x, PISO, z, muro(l, x, PISO, z));
        l.poner(x, PISO + 4, z, muro(l, x, PISO + 4, z));
        for (int y = PISO + 1; y <= PISO + 3; y++) {
            l.poner(x, y, z, pared ? muro(l, x, y, z) : Blocks.CAVE_AIR.defaultBlockState());
        }
        if (dx == -2 && dz == -5) {
            BlockState puerta = Contenido.COMPUERTA.get().defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST);
            l.poner(x, PISO + 1, z, puerta);
            l.poner(x, PISO + 2, z, puerta.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
        if ((dz == -7 || dz == -3) && dx <= -4 && dx >= -7) {
            l.poner(x, PISO, z, Blocks.FARMLAND.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7));
            l.poner(x, PISO + 1, z, Contenido.NARANJO.get().defaultBlockState()
                    .setValue(com.tercerimpacto.tierra.NaranjoBlock.EDAD, Math.floorMod(x, 2) == 0 ? 3 : 2));
            l.poner(x, PISO + 4, z, Contenido.LAMPARA_UV.get().defaultBlockState());
        }
        if (dx == -7 && dz == -5) {
            l.poner(x, PISO + 1, z, Blocks.CHEST.defaultBlockState());
            RandomizableContainer.setBlockEntityLootTable(l.nivel(), l.nivel().getRandom(), new BlockPos(x, PISO + 1, z),
                    ResourceKey.create(Registries.LOOT_TABLE, TercerImpacto.id("chests/boveda")));
        }
    }

    /** Pozo de acceso con escalera de mano hasta la superficie. */
    private static void escalera(Lienzo l, int x, int z, int dx, int dz) {
        // La escalera va en el centro del cruce y se apoya en el bloque del sur.
        int arriba = l.terreno(x - dx, z - dz);
        if (arriba <= PISO + 6 || arriba <= l.nivel().getSeaLevel()) return;
        BlockState escalera = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
        for (int y = PISO + 1; y <= arriba; y++) {
            if (dx == 0 && dz == 0) l.poner(x, y, z, escalera);
            else if (y > PISO + 4 || dx == 0 && dz == 1) l.poner(x, y, z, muro(l, x, y, z));
        }
        // Brocal con balizas para encontrarlo desde fuera.
        if (dx != 0 && dz != 0) l.poner(x, arriba + 1, z, Contenido.BALIZA_NERV.get().defaultBlockState());
    }

    private Tuneles() { }
}
