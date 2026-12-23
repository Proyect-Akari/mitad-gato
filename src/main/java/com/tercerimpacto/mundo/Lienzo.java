package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import com.tercerimpacto.TercerImpacto;

/** Utilidades para dibujar estructuras durante la generación del mundo. */
record Lienzo(WorldGenLevel nivel, ChunkGenerator generador) {
    static final TagKey<Biome> CONTAMINADO = TagKey.create(Registries.BIOME, TercerImpacto.id("contaminado"));

    static ResourceKey<Biome> bioma(String nombre) {
        return ResourceKey.create(Registries.BIOME, TercerImpacto.id(nombre));
    }

    void poner(int x, int y, int z, BlockState estado) {
        nivel.setBlock(new BlockPos(x, y, z), estado, 2);
    }

    BlockState ver(int x, int y, int z) {
        return nivel.getBlockState(new BlockPos(x, y, z));
    }

    boolean es(int x, int z, ResourceKey<Biome> clave) {
        return nivel.getBiome(new BlockPos(x, nivel.getSeaLevel() + 2, z)).is(clave);
    }

    boolean contaminado(int x, int z) {
        return nivel.getBiome(new BlockPos(x, nivel.getSeaLevel() + 2, z)).is(CONTAMINADO);
    }

    /** Primer bloque libre sobre el terreno, contando lo ya generado. */
    int suelo(int x, int z) {
        return nivel.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
    }

    /** Altura del terreno según el generador: igual desde cualquier chunk. */
    int terreno(int x, int z) {
        RandomState estado = nivel.getLevel().getChunkSource().randomState();
        return generador.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, nivel, estado);
    }

    /** ¿Hay suelo firme (no agua ni aire) debajo? */
    boolean firme(int x, int y, int z) {
        BlockState abajo = ver(x, y - 1, z);
        return !abajo.isAir() && abajo.getFluidState().isEmpty();
    }

    /** Número pseudoaleatorio estable entre 0 y 1 para una posición. */
    double azar(int x, int z, int sal) {
        long h = nivel.getSeed() ^ (x * 341873128712L) ^ (z * 132897987541L) ^ (sal * 42317861L);
        h = (h ^ (h >>> 30)) * 0xbf58476d1ce4e5b9L;
        h = (h ^ (h >>> 27)) * 0x94d049bb133111ebL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }
}
