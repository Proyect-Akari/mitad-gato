package com.tercerimpacto.tierra;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

import com.tercerimpacto.Contenido;

/** Portainjerto maduro de naranjo: da fruta sin esperar años y vuelve a brotar. */
public class NaranjoBlock extends Block {
    public static final IntegerProperty EDAD = BlockStateProperties.AGE_3;

    public NaranjoBlock(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(EDAD, 0));
    }

    @Override
    protected boolean canSurvive(BlockState estado, net.minecraft.world.level.LevelReader nivel, BlockPos pos) {
        BlockState abajo = nivel.getBlockState(pos.below());
        return abajo.is(net.minecraft.tags.BlockTags.DIRT) || abajo.is(net.minecraft.world.level.block.Blocks.FARMLAND);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> constructor) {
        constructor.add(EDAD);
    }

    @Override
    protected void randomTick(BlockState estado, ServerLevel nivel, BlockPos pos, RandomSource azar) {
        if (estado.getValue(EDAD) < 3 && azar.nextInt(4) == 0 && Cultivos.sano(nivel, pos)) {
            nivel.setBlockAndUpdate(pos, estado.setValue(EDAD, estado.getValue(EDAD) + 1));
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player jugadora,
            BlockHitResult golpe) {
        if (estado.getValue(EDAD) < 3) return InteractionResult.PASS;
        if (!nivel.isClientSide()) {
            popResource(nivel, pos, new ItemStack(com.tercerimpacto.sistemas.Sistemas.NARANJA_SUCIA.get(), 1 + nivel.getRandom().nextInt(3)));
            if (jugadora instanceof net.minecraft.server.level.ServerPlayer j) com.tercerimpacto.progreso.Diario.evento(j, "cosechar", 1);
            nivel.setBlockAndUpdate(pos, estado.setValue(EDAD, 2));
            nivel.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }
}
