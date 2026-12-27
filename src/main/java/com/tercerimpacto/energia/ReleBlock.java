package com.tercerimpacto.energia;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** Relé: abierto corta la línea. El generador lo nota en su próximo pulso (10 s como mucho). */
public class ReleBlock extends Block {
    public ReleBlock(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(BlockStateProperties.OPEN);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player j, BlockHitResult golpe) {
        if (!nivel.isClientSide()) {
            boolean abierto = !estado.getValue(BlockStateProperties.OPEN);
            nivel.setBlockAndUpdate(pos, estado.setValue(BlockStateProperties.OPEN, abierto));
            nivel.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, abierto ? 0.6F : 1.0F);
            // Al cortar, se apaga enseguida lo que colgaba del relé.
            if (abierto) Red.repartir((net.minecraft.server.level.ServerLevel) nivel, pos, false);
            j.displayClientMessage(Component.literal(abierto ? "Relé abierto: línea cortada." : "Relé cerrado."), true);
        }
        return InteractionResult.SUCCESS;
    }
}
