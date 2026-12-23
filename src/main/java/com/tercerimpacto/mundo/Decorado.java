package com.tercerimpacto.mundo;

import java.util.function.BiFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Envuelve un método de dibujo como "feature" del juego. */
final class Decorado extends Feature<NoneFeatureConfiguration> {
    interface Dibujo {
        boolean dibujar(Lienzo lienzo, BlockPos origen, RandomSource azar);
    }

    private final Dibujo dibujo;

    Decorado(Dibujo dibujo) {
        super(NoneFeatureConfiguration.CODEC);
        this.dibujo = dibujo;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c) {
        return dibujo.dibujar(new Lienzo(c.level(), c.chunkGenerator()), c.origin(), c.random());
    }
}
