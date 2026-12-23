package com.tercerimpacto.campo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** La cortina azul de los Pilares de Contención: se atraviesa y zumba. */
public class CortinaBlock extends Block {
    public CortinaBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public void animateTick(BlockState estado, Level nivel, BlockPos pos, RandomSource azar) {
        if (azar.nextInt(120) == 0) {
            nivel.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.5F, 1.6F, false);
        }
        if (azar.nextInt(14) == 0) {
            nivel.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + azar.nextDouble(),
                    pos.getY() + azar.nextDouble(), pos.getZ() + azar.nextDouble(), 0, 0.02, 0);
        }
    }
}
