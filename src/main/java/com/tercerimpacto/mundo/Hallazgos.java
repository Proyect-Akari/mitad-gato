package com.tercerimpacto.mundo;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.levelgen.Heightmap;

import com.tercerimpacto.Contenido;

/**
 * Sitios para explorar en la tierra muerta. Hay como mucho uno por celda de 320 bloques,
 * en un lugar que solo depende de la semilla, así el detector los encuentra sin cargar nada.
 */
public final class Hallazgos {
    public static final int CELDA = 320;

    public enum Tipo {
        CONVOY("un convoy de WILLE"), REFUGIO("un refugio"), UNIDAD("algo colosal"),
        TORRE("una torre de señales"), LABORATORIO("un laboratorio de campo"),
        HELICOPTERO("un transporte caído"), BOVEDA("una bóveda botánica"), BOMBEO("una estación de bombeo"),
        PUESTO("un puesto de guardia"), MEMORIAL("un memorial improvisado");

        public final String nombre;

        Tipo(String nombre) {
            this.nombre = nombre;
        }
    }

    public record Hallazgo(Tipo tipo, BlockPos centro, int cx, int cz) {
        /** Dónde está la caja negra de este sitio. */
        public BlockPos caja() {
            return switch (tipo) {
                case CONVOY -> centro.offset(0, 0, 4);
                case REFUGIO -> centro.offset(2, 0, -1);
                case UNIDAD -> centro.offset(0, 0, 8);
                case TORRE -> centro.offset(1, 17, 1);
                case LABORATORIO -> centro.offset(2, 0, -2);
                case HELICOPTERO -> centro.offset(-3, 0, 3);
                case BOVEDA -> centro.offset(2, 0, -2);
                case BOMBEO -> centro.offset(4, 0, 3);
                case PUESTO -> centro.offset(1, 0, 1);
                case MEMORIAL -> centro.offset(0, 0, 3);
            };
        }
    }

    public static Optional<Hallazgo> en(ServerLevel nivel, int cx, int cz) {
        long h = nivel.getSeed() ^ (cx * 341873128712L) ^ (cz * 132897987541L) ^ 0x5151L;
        var azar = RandomSource.create(h);
        if (azar.nextInt(10) >= 8) return Optional.empty();
        int x = cx * CELDA + 60 + azar.nextInt(200), z = cz * CELDA + 60 + azar.nextInt(200);
        Tipo tipo = Tipo.values()[azar.nextInt(Tipo.values().length)];
        var generador = nivel.getChunkSource().getGenerator();
        var biomas = generador.getBiomeSource();
        var muestreo = nivel.getChunkSource().randomState().sampler();
        for (int dx = -12; dx <= 12; dx += 12) {
            for (int dz = -12; dz <= 12; dz += 12) {
                if (!biomas.getNoiseBiome((x + dx) >> 2, 20, (z + dz) >> 2, muestreo).is(Lienzo.CONTAMINADO)) {
                    return Optional.empty();
                }
            }
        }
        var aldea = Sitio.centro(nivel);
        if (aldea.isPresent() && Math.abs(x - aldea.get().getX()) < 140 && Math.abs(z - aldea.get().getZ()) < 130) {
            return Optional.empty();
        }
        int y = generador.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, nivel, nivel.getChunkSource().randomState());
        if (y <= nivel.getSeaLevel()) return Optional.empty();
        return Optional.of(new Hallazgo(tipo, new BlockPos(x, y, z), cx, cz));
    }

    static boolean dibujar(Lienzo l, BlockPos origen, RandomSource r) {
        ServerLevel nivel = l.nivel().getLevel();
        var h = en(nivel, Math.floorDiv(origen.getX(), CELDA), Math.floorDiv(origen.getZ(), CELDA));
        if (h.isEmpty()) return false;
        BlockPos c = h.get().centro();
        Obra o = new Obra(l, c, origen.getX() & ~15, origen.getZ() & ~15);
        if (!o.toca(-13, 13) || c.getZ() + 13 < o.minZ() || c.getZ() - 13 >= o.minZ() + 16) return false;
        switch (h.get().tipo()) {
            case CONVOY -> convoy(o);
            case REFUGIO -> refugio(o);
            case UNIDAD -> unidad(o);
            case TORRE -> torre(o);
            case LABORATORIO -> laboratorio(o);
            case HELICOPTERO -> helicoptero(o);
            case BOVEDA -> boveda(o);
            case BOMBEO -> bombeo(o);
            case PUESTO -> puesto(o);
            case MEMORIAL -> memorial(o);
        }
        BlockPos caja = h.get().caja().subtract(c);
        o.poner(caja.getX(), caja.getY(), caja.getZ(), Contenido.CAJA_NEGRA.get());
        return true;
    }

    /** Aplana el terreno del sitio para que nada quede flotando. */
    private static void base(Obra o, int radio, net.minecraft.world.level.block.Block piso) {
        for (int u = -radio; u <= radio; u++) {
            for (int v = -radio; v <= radio; v++) {
                if (u * u + v * v > radio * radio + 2) continue;
                o.caja(u, -5, v, u, -2, v, Contenido.ROCA_PETRIFICADA.get());
                o.poner(u, -1, v, piso);
                o.caja(u, 0, v, u, 10, v, Blocks.AIR);
            }
        }
    }

    private static void camion(Obra o, int u, int v, boolean volcado) {
        for (int du : new int[] {0, 5}) {
            for (int dv : new int[] {0, 2}) o.poner(u + du, volcado ? 1 : 0, v + dv, Blocks.BLACKSTONE);
        }
        o.caja(u, volcado ? 0 : 1, v, u + 5, volcado ? 0 : 1, v + 2, Contenido.VIGA_OXIDADA.get());
        o.caja(u + 4, 2, v, u + 5, 3, v + 2, Contenido.CASCO_NAVE.get());
        o.caja(u + 5, 3, v, u + 5, 3, v + 2, Blocks.TINTED_GLASS);
        o.caja(u, 2, v, u + 2, 2, v, Contenido.LONA.get());
        o.caja(u, 2, v + 2, u + 1, 2, v + 2, Contenido.LONA.get());
    }

    private static void convoy(Obra o) {
        base(o, 11, Contenido.ASFALTO.get());
        camion(o, -9, -5, false);
        camion(o, 1, -3, true);
        o.caja(-3, 0, 2, -2, 1, 3, Blocks.BARREL);
        o.poner(-6, 0, 3, Contenido.CHATARRA.get());
        o.caja(7, 0, 2, 8, 0, 4, Contenido.CHATARRA.get());
        o.poner(-1, 0, 6, Contenido.BALIZA_NERV.get());
        o.cofre(-4, 0, 3, "convoy", Direction.SOUTH);
        o.cofre(-7, 2, -4, "convoy", Direction.SOUTH);
    }

    private static void refugio(Obra o) {
        base(o, 8, Contenido.TIERRA_ROJA.get());
        for (int v = -4; v <= 1; v++) {
            o.poner(-3, 0, v, Contenido.LONA.get());
            o.poner(3, 0, v, Contenido.LONA.get());
            o.poner(-3, 1, v, Contenido.LONA.get());
            o.poner(3, 1, v, Contenido.LONA.get());
            o.caja(-2, 2, v, 2, 2, v, Contenido.LONA.get());
        }
        o.caja(-3, 0, -5, 3, 2, -5, Contenido.LONA.get());
        o.poner(-2, 0, -3, Blocks.GRAY_WOOL);
        o.poner(-2, 0, -2, Blocks.GRAY_WOOL);
        o.poner(2, 0, -4, Blocks.BARREL);
        o.poner(0, 1, -4, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        o.cofre(-2, 0, -4, "refugio", Direction.SOUTH);
        o.poner(0, 0, 4, Blocks.CAMPFIRE.defaultBlockState().setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
        o.poner(-2, 0, 4, Blocks.SPRUCE_STAIRS);
        o.caja(5, 0, 3, 5, 1, 3, Blocks.SPRUCE_FENCE);
        o.poner(5, 2, 3, Contenido.BALIZA_NERV.get());
    }

    /** Una mano acorazada que todavía asoma del suelo. */
    private static void unidad(Obra o) {
        base(o, 12, Contenido.ARENA_CARMESI.get());
        var armadura = Blocks.PURPLE_TERRACOTTA;
        var junta = Blocks.BLACK_CONCRETE;
        // Muñeca angosta y palma ancha y plana: de frente se tiene que leer como una mano.
        o.caja(-2, -1, -1, 2, 4, 1, armadura);
        o.caja(-3, 4, -1, 3, 5, 1, junta);
        o.caja(-6, 6, -1, 6, 10, 0, armadura);
        o.caja(-2, 7, 1, 2, 9, 1, Blocks.LIME_TERRACOTTA);
        int[] altos = {7, 10, 9, 6};
        for (int d = 0; d < 4; d++) {
            for (int tramo = 0; tramo < altos[d]; tramo++) {
                // Los dedos se abren en abanico y se curvan apenas hacia adelante.
                int u = -6 + d * 4 + (d < 2 ? -1 : 1) * (tramo / 5);
                int v = -1 + tramo * tramo / 30;
                o.caja(u, 11 + tramo, v, u + 1, 11 + tramo, v + 1, tramo % 4 == 3 ? junta : armadura);
            }
        }
        // Pulgar abierto hacia un costado.
        for (int k = 0; k < 6; k++) o.caja(7 + k / 2, 7 + k, -1, 8 + k / 2, 7 + k, 0, k % 4 == 3 ? junta : armadura);
        for (int[] p : new int[][] {{-8, 6}, {9, 5}, {-9, -5}, {6, -8}}) {
            o.caja(p[0], 0, p[1], p[0], 2, p[1], Contenido.CRISTALIZADO.get());
            o.poner(p[0], 3, p[1], Contenido.CRISTAL_L.get());
        }
        o.cofre(3, 0, 5, "restos", Direction.SOUTH);
    }

    private static void torre(Obra o) {
        base(o, 7, Contenido.HORMIGON_AGRIETADO.get());
        for (int u : new int[] {-2, 2}) {
            for (int v : new int[] {-2, 2}) o.caja(u, 0, v, u, 16, v, Contenido.VIGA_OXIDADA.get());
        }
        for (int h = 5; h <= 15; h += 5) {
            for (int k = -1; k <= 1; k++) {
                o.poner(k, h, -2, Blocks.IRON_BARS);
                o.poner(k, h, 2, Blocks.IRON_BARS);
                o.poner(-2, h, k, Blocks.IRON_BARS);
                o.poner(2, h, k, Blocks.IRON_BARS);
            }
        }
        o.caja(-2, 16, -2, 2, 16, 2, Contenido.CASCO_NAVE.get());
        o.caja(0, 0, 0, 0, 15, 0, Contenido.HORMIGON.get());
        o.caja(0, 0, 1, 0, 16, 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        o.caja(0, 17, -1, 0, 24, -1, Contenido.VIGA_OXIDADA.get());
        o.poner(0, 25, -1, Contenido.BALIZA_NERV.get());
        o.cofre(-2, 17, -2, "senal", Direction.SOUTH);
    }

    private static void laboratorio(Obra o) {
        base(o, 9, Contenido.HORMIGON.get());
        o.caja(-5, 0, -4, 5, 4, 3, Contenido.HORMIGON.get());
        o.caja(-4, 0, -3, 4, 3, 2, Blocks.AIR);
        o.caja(-1, 0, 3, 0, 1, 3, Blocks.AIR);
        o.caja(-4, 1, 3, -3, 2, 3, Blocks.TINTED_GLASS);
        o.caja(2, 4, -2, 4, 4, 0, Blocks.AIR);
        o.poner(3, 0, 0, Contenido.HORMIGON_AGRIETADO.get());
        o.mueble(-4, 0, -3, com.tercerimpacto.mueble.Mueble.SERVIDOR, Direction.SOUTH);
        o.mueble(-3, 0, -3, com.tercerimpacto.mueble.Mueble.SERVIDOR, Direction.SOUTH);
        o.mueble(-1, 0, -3, com.tercerimpacto.mueble.Mueble.MONITOR, Direction.SOUTH);
        o.mueble(0, 0, -3, com.tercerimpacto.mueble.Mueble.MICROSCOPIO, Direction.SOUTH);
        o.poner(4, 0, 2, Blocks.BREWING_STAND);
        o.poner(0, 3, 0, Contenido.LUZ_NAVE.get());
        o.cofre(-4, 0, 2, "laboratorio_campo", Direction.EAST);
    }

    private static void helicoptero(Obra o) {
        base(o, 11, Contenido.ARENA_CARMESI.get());
        o.caja(-4, 0, -2, 3, 2, 1, Contenido.CASCO_NAVE.get());
        o.caja(-3, 1, -1, 2, 1, 0, Blocks.AIR);
        o.caja(-1, 1, 1, 0, 2, 1, Blocks.AIR);
        o.caja(4, 1, -1, 9, 1, 0, Contenido.VIGA_OXIDADA.get());
        o.caja(9, 2, -1, 9, 4, -1, Contenido.CASCO_NAVE_FRANJA.get());
        o.caja(-5, 0, -1, -5, 1, 0, Blocks.TINTED_GLASS);
        o.caja(-8, 3, 0, 6, 3, 0, Blocks.IRON_BARS);
        o.caja(-1, 3, -6, -1, 3, 3, Blocks.IRON_BARS);
        o.poner(6, 0, 5, Blocks.CAMPFIRE);
        o.cofre(-2, 0, 3, "convoy", Direction.SOUTH);
        o.cofre(5, 0, -4, "restos", Direction.SOUTH);
    }

    private static void boveda(Obra o) {
        base(o, 9, Contenido.HORMIGON_AGRIETADO.get());
        o.caja(-4, 0, -4, 4, 4, 4, Contenido.HORMIGON.get());
        o.caja(-3, 0, -3, 3, 3, 3, Blocks.AIR);
        o.caja(0, 0, 4, 0, 1, 4, Blocks.AIR);
        o.caja(-3, -1, -3, 3, -1, -2, Blocks.MOSS_BLOCK);
        for (int u = -3; u <= 3; u += 2) o.poner(u, 0, -3, u % 3 == 0 ? Blocks.AZALEA : Blocks.FERN);
        o.poner(0, 3, 0, Blocks.SEA_LANTERN);
        o.caja(-1, 4, -1, 1, 4, 1, Blocks.TINTED_GLASS);
        o.cofre(-3, 0, 2, "boveda", Direction.EAST);
    }

    private static void bombeo(Obra o) {
        base(o, 10, Contenido.HORMIGON.get());
        o.caja(-7, -1, -4, -1, -1, 4, Blocks.WATER);
        o.caja(-8, 0, -5, 0, 0, -5, Contenido.HORMIGON_AGRIETADO.get());
        o.caja(2, 0, -4, 5, 4, -1, Contenido.VIGA_OXIDADA.get());
        o.caja(3, 1, -3, 4, 3, -2, Blocks.AIR);
        o.caja(-1, 2, -2, 1, 2, -2, Blocks.IRON_BARS);
        o.poner(5, 5, -1, Contenido.BALIZA_NERV.get());
        o.poner(3, 0, 2, Blocks.CAULDRON);
        o.cofre(2, 0, 3, "refugio", Direction.SOUTH);
    }

    private static void puesto(Obra o) {
        base(o, 9, Contenido.ASFALTO.get());
        for (int u = -5; u <= 5; u++) {
            if (Math.abs(u) > 1) {
                o.poner(u, 0, -5, Blocks.MUD_BRICK_WALL);
                o.poner(u, 0, 5, Blocks.MUD_BRICK_WALL);
            }
        }
        for (int u : new int[] {-4, 3}) {
            o.caja(u, 0, -3, u + 1, 3, -2, Contenido.HORMIGON.get());
            o.poner(u, 4, -3, Blocks.IRON_BARS);
        }
        o.poner(-1, 0, 2, Blocks.BARREL);
        o.poner(3, 0, 3, Contenido.CHATARRA.get());
        o.cofre(-3, 0, 2, "convoy", Direction.SOUTH);
    }

    private static void memorial(Obra o) {
        base(o, 8, Contenido.TIERRA_ROJA.get());
        for (int u = -5; u <= 5; u += 2) {
            for (int v = -4; v <= 0; v += 4) {
                o.caja(u, 0, v, u, 1, v, Blocks.SPRUCE_FENCE);
                o.poner(u, 0, v + 1, Blocks.CANDLE);
            }
        }
        o.caja(-1, 0, -6, 1, 3, -6, Contenido.HORMIGON.get());
        o.poner(0, 4, -6, Contenido.BALIZA_NERV.get());
        o.cofre(3, 0, 3, "refugio", Direction.SOUTH);
    }

    private Hallazgos() { }
}
