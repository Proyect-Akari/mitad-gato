package com.tercerimpacto.energia;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Guarda corriente mientras el generador anda y la devuelve cuando se queda sin carbón. */
public class BateriaBlock extends Block {
    public static final IntegerProperty CARGA = IntegerProperty.create("carga", 0, 30);

    public BateriaBlock(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(CARGA, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(CARGA);
    }
}
