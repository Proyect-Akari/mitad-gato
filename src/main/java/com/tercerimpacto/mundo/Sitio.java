package com.tercerimpacto.mundo;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/** El único asentamiento del mundo: la aldea de WILLE con la nave encima. */
public final class Sitio {
    public static final int MEDIO_U = 64, MEDIO_V = 56;
    private static final Map<Long, Optional<BlockPos>> CENTROS = new ConcurrentHashMap<>();

    /** Centro a ras de suelo (primer bloque libre). Depende solo de la semilla. */
    public static Optional<BlockPos> centro(ServerLevel nivel) {
        if (nivel.dimension() != net.minecraft.world.level.Level.OVERWORLD) return Optional.empty();
        return CENTROS.computeIfAbsent(nivel.getSeed(), semilla -> buscar(nivel));
    }

    private static Optional<BlockPos> buscar(ServerLevel nivel) {
        var fuente = nivel.getChunkSource().getGenerator().getBiomeSource();
        var muestreo = nivel.getChunkSource().randomState().sampler();
        var aldea = Lienzo.bioma("aldea_wille");
        BlockPos mejor = null;
        int puntos = 0;
        // En anillos desde el origen: se queda con el primer sitio donde el bioma cubre toda la aldea.
        for (int r = 0; r <= 60 && puntos < 9; r++) {
            for (int i = -r; i <= r && puntos < 9; i++) {
                for (int j = -r; j <= r && puntos < 9; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != r) continue;
                    int x = i * 64, z = j * 64, n = 0;
                    if (!fuente.getNoiseBiome(x >> 2, 20, z >> 2, muestreo).is(aldea)) continue;
                    for (int a = -1; a <= 1; a++) {
                        for (int b = -1; b <= 1; b++) {
                            if (fuente.getNoiseBiome((x + a * MEDIO_U) >> 2, 20, (z + b * MEDIO_V) >> 2, muestreo).is(aldea)) n++;
                        }
                    }
                    if (n > puntos) {
                        puntos = n;
                        mejor = new BlockPos(x, 0, z);
                    }
                }
            }
        }
        if (mejor == null) return Optional.empty();
        int y = nivel.getChunkSource().getGenerator().getBaseHeight(mejor.getX(), mejor.getZ(),
                Heightmap.Types.WORLD_SURFACE_WG, nivel, nivel.getChunkSource().randomState());
        return Optional.of(mejor.atY(Math.max(y, nivel.getSeaLevel() + 3)));
    }

    /** Primer bloque libre sobre el suelo, sin confundirlo con el casco de la nave que flota arriba. */
    public static BlockPos suelo(ServerLevel nivel, int x, int z, int techo) {
        nivel.getChunk(x >> 4, z >> 4);
        int y = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (y - 1 <= techo) return new BlockPos(x, y, z);
        var p = new BlockPos.MutableBlockPos(x, techo, z);
        while (p.getY() > nivel.getMinY() && !(nivel.getBlockState(p.below()).blocksMotion()
                && !nivel.getBlockState(p).blocksMotion())) p.move(0, -1, 0);
        return p.immutable();
    }

    /** ¿Está dentro de la aldea o de la nave? */
    public static boolean dentro(ServerLevel nivel, BlockPos p) {
        var c = centro(nivel);
        if (c.isEmpty()) return false;
        int u = p.getX() - c.get().getX(), v = p.getZ() - c.get().getZ();
        if (Math.abs(u) <= MEDIO_U && Math.abs(v) <= MEDIO_V && p.getY() >= c.get().getY() - 6 && p.getY() < c.get().getY() + 24) return true;
        return u >= -480 && u <= 540 && Math.abs(v) <= 155 && p.getY() >= Nave.ALTURA - 35;
    }

    private Sitio() { }
}
