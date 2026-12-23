package com.tercerimpacto.tierra;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import com.tercerimpacto.Contenido;

/** Compuerta pesada de viaducto: se traba con la barra de válvula. */
public class CompuertaBlock extends DoorBlock {
    public static final BooleanProperty TRABADA = BooleanProperty.create("trabada");

    public CompuertaBlock(Properties propiedades) {
        super(BlockSetType.COPPER, propiedades);
        registerDefaultState(defaultBlockState().setValue(TRABADA, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> constructor) {
        super.createBlockStateDefinition(constructor);
        constructor.add(TRABADA);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack pila, BlockState estado, Level nivel, BlockPos pos, Player jugadora,
            InteractionHand mano, BlockHitResult golpe) {
        if (!pila.is(Contenido.BARRA_VALVULA.get())) {
            return super.useItemOn(pila, estado, nivel, pos, jugadora, mano, golpe);
        }
        if (!nivel.isClientSide()) {
            boolean trabar = !estado.getValue(TRABADA);
            // Traba las dos mitades y las hojas vecinas.
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
                BlockState s = nivel.getBlockState(p);
                if (s.is(this)) nivel.setBlock(p, s.setValue(TRABADA, trabar).setValue(OPEN, trabar ? false : s.getValue(OPEN)), 2);
            }
            nivel.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.5F, trabar ? 0.7F : 1.1F);
            jugadora.displayClientMessage(Component.literal(trabar ? "Compuerta trabada." : "Compuerta destrabada."), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player jugadora,
            BlockHitResult golpe) {
        if (estado.getValue(TRABADA)) {
            if (!nivel.isClientSide()) jugadora.displayClientMessage(Component.literal("Está trabada."), true);
            return InteractionResult.SUCCESS;
        }
        return super.useWithoutItem(estado, nivel, pos, jugadora, golpe);
    }
}
