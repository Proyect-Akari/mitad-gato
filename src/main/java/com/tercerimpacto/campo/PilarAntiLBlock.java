package com.tercerimpacto.campo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Purifica un radio que crece con el tiempo. */
public class PilarAntiLBlock extends Block {
    public PilarAntiLBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public void onPlace(BlockState estado, Level nivel, BlockPos pos, BlockState anterior, boolean movido) {
        super.onPlace(estado, nivel, pos, anterior, movido);
        if (nivel instanceof ServerLevel servidor && !anterior.is(this)) {
            CampoLData.de(servidor).agregar(pos, servidor.getGameTime());
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState estado, ServerLevel nivel, BlockPos pos, boolean movido) {
        CampoLData.de(nivel).quitar(pos);
        super.affectNeighborsAfterRemoval(estado, nivel, pos, movido);
    }

    @Override
    public void animateTick(BlockState estado, Level nivel, BlockPos pos, RandomSource azar) {
        nivel.addParticle(ParticleTypes.END_ROD,
                pos.getX() + azar.nextDouble(), pos.getY() + 1.1, pos.getZ() + azar.nextDouble(),
                0.0, 0.05, 0.0);
    }
}
