package com.tercerimpacto.cordura;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BraseroBlock extends Block {
    public BraseroBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public void animateTick(BlockState estado, Level nivel, BlockPos pos, RandomSource azar) {
        nivel.addParticle(ParticleTypes.FLAME,
                pos.getX() + 0.2 + azar.nextDouble() * 0.6, pos.getY() + 1.05,
                pos.getZ() + 0.2 + azar.nextDouble() * 0.6, 0.0, 0.01, 0.0);
    }
}
