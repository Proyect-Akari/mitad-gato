package com.tercerimpacto.sigilo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Cámara de seguridad: se apaga con pulso fino y vuelve sola a los dos minutos. */
public class CamaraBlock extends Block {
    public CamaraBlock(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(BlockStateProperties.LIT);
    }

    @Override
    protected void tick(BlockState estado, ServerLevel nivel, BlockPos pos, RandomSource azar) {
        nivel.setBlockAndUpdate(pos, estado.setValue(BlockStateProperties.LIT, true));
    }
}
