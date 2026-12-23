package com.tercerimpacto.tierra;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import com.tercerimpacto.mundo.Nave;

/** Plataforma de embarque: une la aldea con la bahía de la nave. */
public class AscensorBlock extends Block {
    public AscensorBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player jugadora,
            BlockHitResult golpe) {
        if (jugadora instanceof ServerPlayer j) Nave.viajar(j, pos.getY() < 120);
        return InteractionResult.SUCCESS;
    }
}
