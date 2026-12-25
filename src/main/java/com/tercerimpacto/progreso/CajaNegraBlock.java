package com.tercerimpacto.progreso;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** No se rompe: queda para que cualquiera escuche su registro. */
public class CajaNegraBlock extends Block {
    public CajaNegraBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player jugadora, BlockHitResult golpe) {
        if (jugadora instanceof ServerPlayer j) Registros.leer(j, pos);
        return InteractionResult.SUCCESS;
    }
}
