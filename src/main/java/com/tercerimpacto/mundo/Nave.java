package com.tercerimpacto.mundo;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;

import com.tercerimpacto.Contenido;

/**
 * Silueta inmóvil de la nave insignia sobre las aldeas. Diseño propio: casco
 * afilado, torre a popa, dos barquillas de motor y una quilla.
 */
public final class Nave {
    public static final int ALTURA = 144;
    private static final int CELDA = 384;
    private static final Map<String, Optional<BlockPos>> CENTROS = new ConcurrentHashMap<>();

    /** Centro de la nave de la celda, si en ella hay una aldea. */
    public static Optional<BlockPos> centro(ServerLevel nivel, ChunkGenerator generador, int celdaX, int celdaZ) {
        return CENTROS.computeIfAbsent(nivel.getSeed() + ":" + celdaX + ":" + celdaZ, clave -> {
            var muestreo = nivel.getChunkSource().randomState().sampler();
            var aldea = Lienzo.bioma("aldea_wille");
            for (int i = 1; i <= 5; i++) {
                for (int j = 1; j <= 5; j++) {
                    int x = celdaX * CELDA + i * 64, z = celdaZ * CELDA + j * 64;
                    if (generador.getBiomeSource().getNoiseBiome(x >> 2, 20, z >> 2, muestreo).is(aldea)) {
                        return Optional.of(new BlockPos(x, ALTURA, z));
                    }
                }
            }
            return Optional.empty();
        });
    }

    static boolean dibujar(Lienzo l, BlockPos o, RandomSource r) {
        ServerLevel nivel = l.nivel().getLevel();
        int celdaX = Math.floorDiv(o.getX(), CELDA), celdaZ = Math.floorDiv(o.getZ(), CELDA);
        boolean puso = false;
        for (int cx = celdaX - 1; cx <= celdaX + 1; cx++) {
            for (int cz = celdaZ - 1; cz <= celdaZ + 1; cz++) {
                Optional<BlockPos> centro = centro(nivel, l.generador(), cx, cz);
                if (centro.isEmpty()) continue;
                BlockPos c = centro.get();
                if (Math.abs(o.getX() + 8 - c.getX()) > 64 || Math.abs(o.getZ() + 8 - c.getZ()) > 32) continue;
                for (int x = o.getX(); x < o.getX() + 16; x++) {
                    for (int z = o.getZ(); z < o.getZ() + 16; z++) {
                        for (int y = ALTURA - 14; y <= ALTURA + 20; y++) {
                            BlockState b = bloque(x - c.getX(), y - ALTURA, z - c.getZ());
                            if (b != null) {
                                l.poner(x, y, z, b);
                                puso = true;
                            }
                        }
                    }
                }
            }
        }
        return puso;
    }

    private static double manga(int u) {
        if (u < -46 || u > 50) return -1;
        if (u > 14) return 11.0 * (50 - u) / 36.0;
        return u < -34 ? 11.0 - (-34 - u) * 0.3 : 11.0;
    }

    private static boolean casco(int u, int h, int v) {
        double m = manga(u);
        if (m < 0 || h > 0) return false;
        double calado = 3 + m * 0.5;
        return -h <= calado && Math.abs(v) <= m * (1 - 0.6 * (-h) / calado);
    }

    private static boolean barquilla(int u, int h, int v) {
        int lado = Math.abs(v) - 19;
        return u >= -44 && u <= -10 && lado * lado + (h + 2) * (h + 2) <= (u > -15 ? 4 : 10);
    }

    private static boolean solido(int u, int h, int v) {
        if (casco(u, h, v) || barquilla(u, h, v)) return true;
        // Alas que unen las barquillas.
        if (h == -2 && Math.abs(v) <= 19 && u >= -30 + Math.abs(v) / 3 && u <= -18) return true;
        // Torre de mando escalonada y mástil.
        if (u >= -32 && u <= -18 && h > 0 && h <= 6 && Math.abs(v) <= 4) return true;
        if (u >= -30 && u <= -22 && h > 6 && h <= 11 && Math.abs(v) <= 2) return true;
        if (u == -28 && v == 0 && h > 11 && h <= 19) return true;
        // Quilla.
        return v == 0 && h < 0 && h >= -13 + Math.abs(u) / 3 && u >= -24 && u <= 16;
    }

    private static BlockState bloque(int u, int h, int v) {
        if (!solido(u, h, v)) return null;
        // Solo la cáscara: por dentro queda hueca.
        if (solido(u + 1, h, v) && solido(u - 1, h, v) && solido(u, h + 1, v)
                && solido(u, h - 1, v) && solido(u, h, v + 1) && solido(u, h, v - 1)) return null;
        boolean motor = u == -44 && barquilla(u, h, v) || u == -46 && h < -1;
        boolean puente = h == 9 && u == -22 || h == 4 && u == -18 && v % 2 == 0;
        boolean posicion = u == 49 || v == 0 && u == -28 && h == 19;
        if (motor || puente || posicion) return Contenido.LUZ_NAVE.get().defaultBlockState();
        boolean franja = h == -2 && casco(u, h, v) || h == 6 && u >= -32 && u <= -18 || u >= 2 && u <= 5 && h == 0;
        return (franja ? Contenido.CASCO_NAVE_FRANJA : Contenido.CASCO_NAVE).get().defaultBlockState();
    }

    private Nave() { }
}
