package com.tercerimpacto.mundo;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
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
        // Calles empedradas, con el desgaste repartido sin patrón.
        calle(o, -61, -2, 61, 2);
        calle(o, -2, -54, 2, 54);
        calle(o, -58, -25, 58, -23);
        calle(o, -58, 36, 58, 38);
        plaza(o);

        for (int i = 0; i < Lugares.CASAS.length; i++) {
            int[] c = Lugares.CASAS[i];
            casa(o, c[0], c[1], c[2], i);
        }
        cabana(o);
        torreDeAgua(o, -24, 24);
        mercado(o);
        antena(o, 22, 27);
        muralla(o, a, b);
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
        o.cama(-27, 0, 15, Blocks.WHITE_BED, Direction.SOUTH);
        o.cama(-23, 0, 15, Blocks.WHITE_BED, Direction.SOUTH);
        o.poner(-19, 0, 16, Blocks.BREWING_STAND);
        o.cofre(-18, 0, 16, "medico", Direction.NORTH);

        nave(o, 16, 6, 30, 18);
        for (int u = 18; u <= 28; u += 4) o.caja(u, 0, 14, u + 1, 2, 16, Blocks.BARREL);
        o.cofre(20, 0, 9, "almacen", Direction.SOUTH);
        o.cofre(26, 0, 9, "almacen", Direction.SOUTH);

        detalles(o);

        // Garitas en las esquinas.
        for (int u : new int[] {-a + 1, a - 1}) {
            for (int v : new int[] {-b + 1, b - 1}) {
                o.caja(u - 1, 0, v - 1, u + 1, 6, v + 1, Contenido.HORMIGON.get());
                o.caja(u, 0, v, u, 5, v, Blocks.AIR);
                o.caja(u, 0, v > 0 ? v - 1 : v + 1, u, 1, v > 0 ? v - 1 : v + 1, Blocks.AIR);
                o.poner(u, 7, v, Contenido.BALIZA_NERV.get());
            }
        }
    }

    /** Lo que hace que se note que ahí vive gente. */
    private static void detalles(Obra o) {
        for (int i = 0; i < Lugares.CASAS.length; i++) {
            int u = Lugares.CASAS[i][0], v = Lugares.CASAS[i][1];
            o.poner(u - 1, 0, v + 2, Blocks.BARREL);
            o.poner(u - 1, 0, v + 6, Blocks.WATER_CAULDRON.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 1 + i % 3));
            BlockState lena = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
            o.caja(u + 9, 0, v + 2, u + 9, i % 2, v + 4, lena);
            o.poner(u + 9, 0, v + 6, i % 3 == 0 ? Blocks.HAY_BLOCK : i % 3 == 1 ? Blocks.FLOWERING_AZALEA : Blocks.COMPOSTER);
        }
        int[][] mesas = {{-6, -9}, {0, -9}, {6, -9}};
        var bloques = java.util.List.of(com.tercerimpacto.sistemas.Sistemas.MESA_DE_EMPALMES,
                com.tercerimpacto.sistemas.Sistemas.ESTANTE_DE_CLASIFICACION, com.tercerimpacto.sistemas.Sistemas.BALANZA_DE_DOSIS);
        for (int i = 0; i < 3; i++) o.poner(mesas[i][0], 0, mesas[i][1], bloques.get(i).get());
        o.mueble(9, 0, -9, com.tercerimpacto.mueble.Mueble.DUCHA, Direction.SOUTH);
        arco(o, -55, Direction.NORTH);
        arco(o, 55, Direction.SOUTH);
        jardin(o);
        escuela(o);
        frutales(o);
        invernadero(o);
        patio(o);
        fogon(o);
        molino(o, -10, 47);
        molino(o, 11, 46);
        // Guirnaldas que cruzan las calles.
        for (int u : new int[] {-34, 20, 34}) {
            for (int v : new int[] {-3, 3}) o.caja(u, 0, v, u, 4, v, Blocks.SPRUCE_FENCE);
            o.caja(u, 4, -2, u, 4, 2, Contenido.GUIRNALDA.get());
        }
    }

    private static void arco(Obra o, int v, Direction afuera) {
        for (int u : new int[] {-5, 5}) o.caja(u, 0, v, u, 5, v, Blocks.STRIPPED_SPRUCE_LOG);
        o.caja(-5, 5, v, 5, 5, v, Blocks.SPRUCE_PLANKS);
        for (int u : new int[] {-3, 3}) o.poner(u, 4, v, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        o.cartel(0, 5, v + afuera.getStepZ(), afuera, "ALDEA WILLE", "Aún estamos aquí");
    }

    private static BlockState hojas(Block hoja) {
        return hoja.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
    }

    private static void arbol(Obra o, int u, int v, Block tronco, Block hoja, int alto) {
        for (int du = -3; du <= 3; du++) {
            for (int dv = -3; dv <= 3; dv++) {
                for (int dh = -1; dh <= 2; dh++) {
                    if (du * du + dv * dv + dh * dh * 3 <= 9 + azar(u + du, v + dv + dh) % 3) {
                        o.poner(u + du, alto + dh, v + dv, hojas(hoja));
                    }
                }
            }
        }
        o.caja(u, 0, v, u, alto, v, tronco);
    }

    /** Un cerezo que sobrevivió, con una marca por cada persona que no volvió. */
    private static void jardin(Obra o) {
        o.caja(-16, -1, 17, -5, -1, 33, Blocks.MOSS_BLOCK);
        o.caja(-11, -1, 17, -10, -1, 26, Blocks.DIRT_PATH);
        arbol(o, -10, 29, Blocks.CHERRY_LOG, Blocks.CHERRY_LEAVES, 5);
        for (int v = 19; v <= 25; v += 3) {
            for (int u : new int[] {-15, -13, -8, -6}) {
                o.poner(u, 0, v, Blocks.STONE_BRICK_WALL);
                o.poner(u, 1, v, Blocks.WHITE_CANDLE.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.CandleBlock.LIT, azar(u, v) % 3 > 0));
                o.poner(u, 0, v + 1, azar(v, u) % 2 == 0 ? Blocks.POPPY : Blocks.OXEYE_DAISY);
            }
        }
        for (int u = -12; u <= -8; u += 4) o.poner(u, 0, 32, escalon(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        o.poner(-12, 0, 17, Blocks.SPRUCE_PLANKS);
        o.cartel(-12, 0, 16, Direction.NORTH, "Jardín de los", "que no volvieron");
    }

    private static void escuela(Obra o) {
        o.caja(-19, -1, -50, -6, -1, -36, Blocks.SPRUCE_PLANKS);
        for (int u : new int[] {-19, -6}) {
            for (int v : new int[] {-50, -36}) o.caja(u, 0, v, u, 3, v, Blocks.STRIPPED_SPRUCE_LOG);
        }
        o.caja(-20, 4, -51, -5, 4, -35, Blocks.DARK_OAK_SLAB);
        o.caja(-19, 0, -50, -6, 2, -50, Blocks.SPRUCE_PLANKS);
        o.caja(-16, 1, -49, -9, 2, -49, Blocks.BLACK_CONCRETE);
        o.poner(-7, 0, -49, Blocks.LECTERN);
        o.caja(-18, 0, -49, -18, 1, -46, Blocks.BOOKSHELF);
        for (int v = -45; v <= -39; v += 3) {
            for (int u = -16; u <= -9; u += 3) {
                o.poner(u, 0, v - 1, Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.TrapDoorBlock.HALF,
                                net.minecraft.world.level.block.state.properties.Half.TOP));
                o.poner(u, 0, v, escalon(Blocks.OAK_STAIRS, Direction.SOUTH));
            }
        }
        o.poner(-12, 3, -43, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private static void frutales(Obra o) {
        o.caja(6, -1, -50, 20, -1, -34, Blocks.PODZOL);
        o.caja(12, -1, -50, 14, -1, -25, Blocks.DIRT_PATH);
        for (int u : new int[] {8, 18}) {
            for (int v : new int[] {-46, -37}) arbol(o, u, v, Blocks.OAK_LOG, Blocks.FLOWERING_AZALEA_LEAVES, 4);
        }
        for (int u = 10; u <= 16; u += 2) o.poner(u, 0, -50, Blocks.BEEHIVE);
        for (int v = -48; v <= -36; v += 4) {
            o.poner(11, 0, v, Blocks.SWEET_BERRY_BUSH.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.SweetBerryBushBlock.AGE, 3));
            o.poner(15, 0, v, Blocks.CORNFLOWER);
        }
    }

    private static void invernadero(Obra o) {
        o.caja(-44, -1, -19, -34, -1, -6, Blocks.STONE_BRICKS);
        o.caja(-44, 0, -19, -34, 3, -6, Blocks.GLASS);
        o.caja(-43, 0, -18, -35, 3, -7, Blocks.AIR);
        for (int u : new int[] {-44, -39, -34}) {
            for (int v : new int[] {-19, -6}) o.caja(u, 0, v, u, 4, v, Blocks.STRIPPED_SPRUCE_LOG);
        }
        o.caja(-43, 4, -18, -35, 4, -7, Blocks.GLASS);
        o.caja(-39, 0, -6, -39, 1, -6, Blocks.AIR);
        BlockState tierra = Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
        for (int u : new int[] {-42, -36}) {
            o.caja(u, -1, -17, u, -1, -8, tierra);
            for (int v = -17; v <= -8; v++) {
                o.poner(u, 0, v, Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, azar(u, v) % 8));
            }
        }
        o.caja(-41, -1, -17, -41, -1, -8, Blocks.WATER);
        o.caja(-37, -1, -17, -37, -1, -8, Blocks.WATER);
        for (int v : new int[] {-16, -9}) o.poner(-39, 3, v, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    /** Tendederos, piletas y una hamaca para los chicos. */
    private static void patio(Obra o) {
        Block[] ropa = {Blocks.WHITE_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.RED_WOOL, Blocks.GREEN_WOOL};
        for (int v : new int[] {-18, -14}) {
            for (int u : new int[] {34, 41}) o.caja(u, 0, v, u, 2, v, Blocks.SPRUCE_FENCE);
            o.caja(34, 3, v, 41, 3, v, cerca(true));
            for (int u = 35; u <= 40; u += 2) o.poner(u, 2, v, ropa[azar(u, v) % ropa.length]);
        }
        for (int u = 35; u <= 37; u++) o.poner(u, 0, -10, Blocks.WATER_CAULDRON.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        for (int u : new int[] {39, 43}) o.caja(u, 0, -8, u, 3, -8, Blocks.SPRUCE_FENCE);
        o.caja(39, 4, -8, 43, 4, -8, Blocks.SPRUCE_SLAB);
        o.caja(41, 2, -8, 41, 3, -8, Blocks.IRON_CHAIN);
        o.poner(41, 1, -8, Blocks.SPRUCE_SLAB);
    }

    /** Donde se juntan a la noche. */
    private static void fogon(Obra o) {
        o.caja(26, -1, 22, 34, -1, 33, Blocks.COARSE_DIRT);
        o.poner(30, 0, 28, Blocks.CAMPFIRE);
        BlockState asiento = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int v : new int[] {26, 30}) o.caja(29, 0, v, 31, 0, v, asiento);
        o.caja(27, 0, 23, 33, 0, 23, Blocks.BARREL);
        o.poner(28, 1, 23, Blocks.LANTERN);
        o.poner(32, 1, 23, Blocks.FLOWER_POT);
        o.cartel(30, 0, 24, Direction.SOUTH, "Fogón", "Sin armas");
    }

    private static void molino(Obra o, int u, int v) {
        o.caja(u - 1, 0, v - 1, u + 1, 1, v + 1, Contenido.HORMIGON.get());
        o.caja(u, 2, v, u, 12, v, Blocks.IRON_BARS);
        o.poner(u, 13, v, Contenido.VIGA_OXIDADA.get());
        for (int k = 1; k <= 4; k++) {
            o.poner(u + k, 13, v - 1, Blocks.WHITE_WOOL);
            o.poner(u - k, 13, v - 1, Blocks.WHITE_WOOL);
            o.poner(u, 13 + k, v - 1, Blocks.WHITE_WOOL);
            o.poner(u, 13 - k, v - 1, Blocks.WHITE_WOOL);
        }
        o.poner(u, 13, v - 1, Contenido.BALIZA_NERV.get());
    }

    private static BlockState escalon(Block bloque, Direction sube) {
        return bloque.defaultBlockState().setValue(StairBlock.FACING, sube);
    }

    private static BlockState cerca(boolean alongU) {
        BlockState e = Blocks.SPRUCE_FENCE.defaultBlockState();
        return alongU ? e.setValue(CrossCollisionBlock.EAST, true).setValue(CrossCollisionBlock.WEST, true)
                : e.setValue(CrossCollisionBlock.NORTH, true).setValue(CrossCollisionBlock.SOUTH, true);
    }

    private static int azar(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7fffffff;
    }

    private static void calle(Obra o, int u0, int v0, int u1, int v1) {
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                int n = azar(u, v) % 10;
                o.poner(u, -1, v, n < 4 ? Blocks.COBBLESTONE : n < 6 ? Blocks.GRAVEL : n < 7 ? Blocks.MOSSY_COBBLESTONE
                        : Blocks.DIRT_PATH);
            }
        }
    }

    private static void farol(Obra o, int u, int v) {
        o.poner(u, 0, v, Blocks.COBBLESTONE_WALL);
        o.caja(u, 1, v, u, 2, v, Blocks.SPRUCE_FENCE);
        o.poner(u, 3, v, Blocks.LANTERN);
    }

    private static void plaza(Obra o) {
        for (int u = -13; u <= 13; u++) {
            for (int v = -13; v <= 13; v++) {
                if (Math.abs(u) + Math.abs(v) > 21) continue;
                int n = azar(u, v) % 7;
                Block piso = Math.max(Math.abs(u), Math.abs(v)) == 4 ? Blocks.POLISHED_ANDESITE
                        : n == 0 ? Blocks.CRACKED_STONE_BRICKS : n == 1 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS;
                o.poner(u, -1, v, piso);
            }
        }
        o.poner(0, -1, 0, Contenido.ASCENSOR.get());
        // Fuente al sudoeste.
        o.caja(-10, 0, 4, -5, 0, 9, Blocks.STONE_BRICKS);
        o.caja(-9, 0, 5, -6, 0, 8, Blocks.WATER);
        o.caja(-8, 0, 6, -7, 2, 7, Blocks.STONE_BRICK_WALL);
        o.poner(-8, 3, 6, Blocks.LANTERN);
        o.poner(-7, 3, 7, Blocks.LANTERN);
        // Mesa de mapas bajo toldo, donde Misato organiza el día.
        for (int u : new int[] {4, 9}) {
            for (int v : new int[] {-9, -5}) o.caja(u, 0, v, u, 3, v, Blocks.SPRUCE_FENCE);
        }
        o.caja(3, 4, -10, 10, 4, -4, Blocks.GREEN_WOOL);
        o.mueble(6, 0, -7, com.tercerimpacto.mueble.Mueble.MESA_TACTICA, Direction.SOUTH);
        o.mueble(7, 0, -7, com.tercerimpacto.mueble.Mueble.MESA_TACTICA, Direction.SOUTH);
        o.mueble(8, 0, -7, com.tercerimpacto.mueble.Mueble.RADIO, Direction.SOUTH);
        // Bancos alrededor del brasero.
        o.poner(7, 0, 7, Contenido.BRASERO.get());
        for (int u = 6; u <= 8; u++) {
            o.poner(u, 0, 5, escalon(Blocks.SPRUCE_STAIRS, Direction.NORTH));
            o.poner(u, 0, 9, escalon(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        }
        // Guirnaldas y faroles.
        for (int u : new int[] {-13, 13}) {
            for (int v : new int[] {-7, 7}) o.caja(u, 0, v, u, 4, v, Blocks.STRIPPED_SPRUCE_LOG);
            o.caja(u, 4, -6, u, 4, 6, Contenido.GUIRNALDA.get());
        }
        for (int u = -54; u <= 54; u += 12) farol(o, u, u % 24 == 6 ? -4 : 4);
        for (int v = -46; v <= 46; v += 12) farol(o, v % 24 == 2 ? -4 : 4, v);
    }

    /** Casa de 9x9 con techo a dos aguas; tres estilos según el número. */
    private static void casa(Obra o, int u, int v, int frente, int n) {
        int estilo = n % 3;
        Block muro = estilo == 0 ? Blocks.STRIPPED_BIRCH_WOOD : estilo == 1 ? Blocks.WHITE_TERRACOTTA : Blocks.SPRUCE_PLANKS;
        Block zocalo = estilo == 1 ? Blocks.STONE_BRICKS : Blocks.COBBLESTONE;
        Block teja = estilo == 0 ? Blocks.SPRUCE_STAIRS : estilo == 1 ? Blocks.BRICK_STAIRS : Blocks.DARK_OAK_STAIRS;
        Block cumbre = estilo == 0 ? Blocks.SPRUCE_SLAB : estilo == 1 ? Blocks.BRICK_SLAB : Blocks.DARK_OAK_SLAB;

        o.caja(u, -1, v, u + 8, -1, v + 8, Blocks.SPRUCE_PLANKS);
        o.caja(u, 0, v, u + 8, 3, v + 8, muro);
        o.caja(u, 0, v, u + 8, 0, v + 8, zocalo);
        for (int du : new int[] {0, 8}) {
            for (int dv : new int[] {0, 8}) o.caja(u + du, 0, v + dv, u + du, 3, v + dv, Blocks.STRIPPED_SPRUCE_LOG);
        }
        o.caja(u + 1, 0, v + 1, u + 7, 3, v + 7, Blocks.AIR);
        // Techo y hastiales.
        for (int k = 0; k <= 4; k++) {
            int h = 4 + k, norte = v - 1 + k, sur = v + 9 - k;
            o.caja(u - 1, h, norte, u + 9, h, norte, escalon(teja, Direction.SOUTH));
            o.caja(u - 1, h, sur, u + 9, h, sur, escalon(teja, Direction.NORTH));
            if (sur - norte > 2) {
                o.caja(u, h, norte + 1, u, h, sur - 1, muro.defaultBlockState());
                o.caja(u + 8, h, norte + 1, u + 8, h, sur - 1, muro.defaultBlockState());
            }
        }
        o.caja(u - 1, 8, v + 4, u + 9, 8, v + 4, cumbre);
        // Chimenea.
        o.caja(u + 7, 4, v + 2, u + 7, 8, v + 2, Blocks.BRICKS);
        o.poner(u + 7, 9, v + 2, Blocks.CAMPFIRE);

        int puerta = frente > 0 ? v + 8 : v;
        BlockState hoja = Blocks.SPRUCE_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, frente > 0 ? Direction.NORTH : Direction.SOUTH);
        o.poner(u + 4, 0, puerta, hoja);
        o.poner(u + 4, 1, puerta, hoja.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        o.poner(u + 3, 2, puerta + frente, Blocks.AIR);
        o.poner(u + 4, -1, puerta + frente, Blocks.STONE_BRICKS);
        o.caja(u, 1, v + 4, u, 2, v + 5, Blocks.GLASS);
        o.caja(u + 8, 1, v + 4, u + 8, 2, v + 5, Blocks.GLASS);
        o.caja(u + 1, 1, puerta, u + 2, 1, puerta, Blocks.GLASS);
        o.caja(u + 6, 1, puerta, u + 7, 1, puerta, Blocks.GLASS);
        o.poner(u + 1, 0, puerta + frente, Blocks.POTTED_FERN);
        o.poner(u + 7, 0, puerta + frente, n % 2 == 0 ? Blocks.BARREL : Blocks.COMPOSTER);
        o.caja(u + 1, 3, v + 4, u + 7, 3, v + 4, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        o.poner(u + 4, 2, v + 4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));

        int fondo = frente > 0 ? v + 1 : v + 7;
        for (int lado = 0; lado < 2; lado++) {
            Lugares.Cama c = Lugares.cama(n, lado);
            o.cama(c.u(), 0, c.v(), lado == 0 ? Blocks.RED_BED : n % 2 == 0 ? Blocks.BLUE_BED : Blocks.GRAY_BED,
                    c.cabeza() < 0 ? Direction.NORTH : Direction.SOUTH);
        }
        o.poner(u + 3, 0, fondo, Blocks.BARREL);
        o.poner(u + 4, 0, fondo, Blocks.BOOKSHELF);
        o.poner(u + 4, 1, fondo, Blocks.POTTED_POPPY);
        o.poner(u + 5, 0, fondo, n % 2 == 0 ? Blocks.CRAFTING_TABLE : Blocks.SMOKER);
        o.poner(u + 1, 0, v + 4, Blocks.SPRUCE_STAIRS);
        o.poner(u + 1, 0, v + 5, Blocks.CARTOGRAPHY_TABLE);
        o.caja(u + 3, 0, v + 3, u + 5, 0, v + 5, Blocks.RED_CARPET);
    }

    /** La cabaña amplia de Akari, Asuka y Mari, en el borde este, con porche. */
    private static void cabana(Obra o) {
        o.caja(46, -1, -22, 60, -1, -6, Blocks.SPRUCE_PLANKS);
        o.caja(46, 0, -22, 60, 3, -6, Blocks.STRIPPED_BIRCH_WOOD);
        o.caja(46, 0, -22, 60, 0, -6, Blocks.COBBLESTONE);
        for (int u : new int[] {46, 53, 60}) {
            for (int v : new int[] {-22, -6}) o.caja(u, 0, v, u, 3, v, Blocks.STRIPPED_SPRUCE_LOG);
        }
        o.caja(47, 0, -21, 59, 3, -7, Blocks.AIR);
        o.caja(60, 1, -19, 60, 2, -9, Blocks.GLASS);
        o.caja(46, 1, -17, 46, 2, -15, Blocks.GLASS);
        o.caja(48, 1, -6, 50, 2, -6, Blocks.GLASS);
        o.caja(56, 1, -6, 58, 2, -6, Blocks.GLASS);
        // Puerta doble.
        for (int u = 52; u <= 53; u++) {
            BlockState hoja = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH)
                    .setValue(DoorBlock.HINGE, u == 52 ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT);
            o.poner(u, 0, -6, hoja);
            o.poner(u, 1, -6, hoja.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
        // Porche con barandas.
        o.caja(46, -1, -5, 60, -1, -3, Blocks.SPRUCE_PLANKS);
        for (int u : new int[] {46, 50, 55, 60}) o.caja(u, 0, -3, u, 3, -3, Blocks.SPRUCE_FENCE);
        o.caja(47, 0, -3, 49, 0, -3, cerca(true));
        o.caja(56, 0, -3, 59, 0, -3, cerca(true));
        o.caja(45, 4, -5, 61, 4, -2, Blocks.DARK_OAK_SLAB);
        // Techo a dos aguas.
        for (int k = 0; k <= 8; k++) {
            int h = 4 + k / 1, norte = -23 + k, sur = -5 - k;
            if (norte > sur) break;
            o.caja(45, h, norte, 61, h, norte, escalon(Blocks.DARK_OAK_STAIRS, Direction.SOUTH));
            o.caja(45, h, sur, 61, h, sur, escalon(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
            if (sur - norte > 2) {
                o.caja(46, h, norte + 1, 46, h, sur - 1, Blocks.STRIPPED_BIRCH_WOOD);
                o.caja(60, h, norte + 1, 60, h, sur - 1, Blocks.STRIPPED_BIRCH_WOOD);
            }
        }
        o.caja(58, 4, -19, 58, 12, -19, Blocks.BRICKS);
        o.poner(58, 13, -19, Blocks.CAMPFIRE);
        // Medias paredes entre las camas.
        o.caja(51, 0, -21, 51, 1, -18, Blocks.SPRUCE_PLANKS);
        o.caja(55, 0, -21, 55, 1, -18, Blocks.SPRUCE_PLANKS);
        for (int u : new int[] {50, 56}) o.poner(u, 3, -14, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        for (int u : new int[] {50, 56}) o.caja(u, 4, -14, u, 11, -14, Blocks.IRON_CHAIN);
        o.cama(Lugares.AKARI.u(), 0, Lugares.AKARI.v(), Blocks.GREEN_BED, Direction.NORTH);
        o.cama(Lugares.ASUKA.u(), 0, Lugares.ASUKA.v(), Blocks.RED_BED, Direction.NORTH);
        o.cama(Lugares.MARI.u(), 0, Lugares.MARI.v(), Blocks.PINK_BED, Direction.NORTH);
        o.caja(50, 0, -15, 55, 0, -11, Blocks.BROWN_CARPET);
        o.mueble(52, 0, -15, com.tercerimpacto.mueble.Mueble.SOFA, Direction.SOUTH);
        o.mueble(53, 0, -15, com.tercerimpacto.mueble.Mueble.SOFA, Direction.SOUTH);
        o.mueble(52, 0, -12, com.tercerimpacto.mueble.Mueble.MESA, Direction.NORTH);
        o.mueble(59, 0, -13, com.tercerimpacto.mueble.Mueble.NEVERA, Direction.WEST);
        o.mueble(59, 0, -12, com.tercerimpacto.mueble.Mueble.CAFETERA, Direction.WEST);
        o.mueble(47, 0, -16, com.tercerimpacto.mueble.Mueble.TAQUILLA, Direction.EAST);
        o.cofre(48, 0, -8, "cabana", Direction.NORTH);
        o.poner(50, 0, -8, Blocks.CRAFTING_TABLE);
        o.poner(57, 0, -8, Blocks.SMOKER);
        o.poner(47, 0, -21, Blocks.BOOKSHELF);
        o.poner(59, 0, -21, Blocks.JUKEBOX);
    }

    private static void torreDeAgua(Obra o, int u, int v) {
        for (int du : new int[] {0, 6}) {
            for (int dv : new int[] {0, 6}) o.caja(u + du, 0, v + dv, u + du, 8, v + dv, Blocks.STRIPPED_SPRUCE_LOG);
        }
        o.caja(u, 9, v, u + 6, 9, v + 6, Blocks.SPRUCE_PLANKS);
        o.caja(u, 10, v, u + 6, 13, v + 6, Blocks.SPRUCE_PLANKS);
        o.caja(u + 1, 10, v + 1, u + 5, 13, v + 5, Blocks.WATER);
        o.caja(u, 11, v, u + 6, 11, v + 6, Contenido.VIGA_OXIDADA.get());
        o.caja(u + 1, 11, v + 1, u + 5, 11, v + 5, Blocks.WATER);
        o.caja(u + 1, 14, v + 1, u + 5, 14, v + 5, Blocks.SPRUCE_SLAB);
    }

    /** Puestos con toldos a rayas. */
    private static void mercado(Obra o) {
        Block[] colores = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.CYAN_WOOL};
        for (int n = 0; n < 3; n++) {
            int u = 5 + n * 6, v = 21 + (n % 2) * 3;
            for (int du : new int[] {0, 3}) {
                for (int dv : new int[] {0, 3}) o.caja(u + du, 0, v + dv, u + du, 2, v + dv, Blocks.SPRUCE_FENCE);
            }
            for (int du = 0; du <= 3; du++) o.caja(u + du, 3, v, u + du, 3, v + 3, du % 2 == 0 ? colores[n] : Blocks.WHITE_WOOL);
            o.caja(u + 1, 0, v + 3, u + 2, 0, v + 3, Blocks.BARREL);
            o.poner(u + 1, 1, v + 3, n == 0 ? Blocks.POTTED_FERN : n == 1 ? Blocks.CAKE : Blocks.LANTERN);
            o.poner(u + 1, 0, v + 1, n == 1 ? Blocks.HAY_BLOCK : Blocks.BARREL);
        }
    }

    private static void antena(Obra o, int u, int v) {
        o.caja(u - 2, 0, v - 2, u + 2, 3, v + 2, Contenido.HORMIGON.get());
        o.caja(u - 1, 0, v - 1, u + 1, 2, v + 1, Blocks.AIR);
        o.caja(u, 0, v - 2, u, 1, v - 2, Blocks.AIR);
        o.mueble(u, 0, v + 1, com.tercerimpacto.mueble.Mueble.RADIO, Direction.NORTH);
        o.mueble(u - 1, 0, v + 1, com.tercerimpacto.mueble.Mueble.SERVIDOR, Direction.NORTH);
        o.caja(u, 4, v, u, 18, v, Contenido.VIGA_OXIDADA.get());
        for (int h = 8; h <= 16; h += 4) o.caja(u - 2, h, v, u + 2, h, v, Blocks.IRON_BARS);
        o.poner(u, 19, v, Contenido.BALIZA_NERV.get());
    }

    /** Empalizada con contrafuertes y portones donde salen los caminos. */
    private static void muralla(Obra o, int a, int b) {
        for (int u = -a + 2; u <= a - 2; u++) {
            if (Math.abs(u) <= 4) continue;
            for (int v : new int[] {-b + 1, b - 1}) {
                o.poner(u, 0, v, Blocks.COBBLESTONE);
                o.poner(u, 1, v, u % 6 == 0 ? Blocks.COBBLESTONE.defaultBlockState() : cerca(true));
            }
        }
        for (int v = -b + 2; v <= b - 2; v++) {
            if (Math.abs(v) <= 4) continue;
            for (int u : new int[] {-a + 1, a - 1}) {
                o.poner(u, 0, v, Blocks.COBBLESTONE);
                o.poner(u, 1, v, v % 6 == 0 ? Blocks.COBBLESTONE.defaultBlockState() : cerca(false));
            }
        }
        for (int u : new int[] {-4, 4}) {
            for (int v : new int[] {-b + 1, b - 1}) farol(o, u, v);
        }
        for (int v : new int[] {-4, 4}) {
            for (int u : new int[] {-a + 1, a - 1}) farol(o, u, v);
        }
    }

    /** Arrozales y trigales al sudoeste, con acequias. */
    private static void campos(Obra o) {
        BlockState tierra = Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
        for (int v = 8; v <= 28; v += 4) {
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

    /** Barracón de lona con techo abovedado y puntales, abierto hacia el camino central. */
    private static void nave(Obra o, int u0, int v0, int u1, int v1) {
        o.caja(u0, -1, v0, u1, -1, v1, Blocks.SPRUCE_PLANKS);
        o.caja(u0, 0, v0, u1, 3, v1, Contenido.LONA.get());
        o.caja(u0 + 1, 0, v0 + 1, u1 - 1, 3, v1 - 1, Blocks.AIR);
        o.caja(u0, 4, v0 + 1, u1, 4, v1 - 1, Contenido.LONA.get());
        o.caja(u0 + 1, 4, v0 + 2, u1 - 1, 4, v1 - 2, Blocks.AIR);
        o.caja(u0, 5, v0 + 3, u1, 5, v1 - 3, Contenido.LONA.get());
        for (int u = u0; u <= u1; u += 7) {
            for (int v : new int[] {v0, v1}) o.caja(u, 0, v, u, 4, v, Blocks.STRIPPED_SPRUCE_LOG);
        }
        for (int u = u0 + 3; u < u1 - 2; u += 6) {
            for (int v : new int[] {v0, v1}) o.caja(u, 1, v, u + 1, 2, v, Blocks.GLASS);
        }
        int puerta = v1 < 0 ? v1 : v0, m = (u0 + u1) / 2;
        o.caja(m - 2, 0, puerta, m + 2, 2, puerta, Blocks.AIR);
        o.poner(m, 4, (v0 + v1) / 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private Aldea() { }
}
