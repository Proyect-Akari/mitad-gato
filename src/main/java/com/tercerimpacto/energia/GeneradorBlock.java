package com.tercerimpacto.energia;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Generador portátil: cada carbón son dos minutos de corriente, hasta veinte. */
public class GeneradorBlock extends Block {
    public static final IntegerProperty CARGA = IntegerProperty.create("carga", 0, 120);
    private static final int PASO = 200;

    public GeneradorBlock(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(CARGA, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(CARGA);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player j, BlockHitResult golpe) {
        if (!(nivel instanceof ServerLevel s)) return InteractionResult.SUCCESS;
        int carga = estado.getValue(CARGA);
        var mano = j.getMainHandItem();
        if ((mano.is(Items.CHARCOAL) || mano.is(Items.COAL)) && carga <= 108) {
            if (!j.isCreative()) mano.shrink(1);
            carga += 12;
            s.setBlockAndUpdate(pos, estado.setValue(CARGA, carga));
            s.scheduleTick(pos, this, PASO);
        }
        int focos = Red.repartir(s, pos, carga > 0);
        j.displayClientMessage(Component.literal("Generador: " + carga / 6 + " min · " + focos + " focos conectados"
                + (carga == 0 ? " · cargalo con carbón" : "")), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState estado, ServerLevel nivel, BlockPos pos, RandomSource azar) {
        int carga = Math.max(0, estado.getValue(CARGA) - 1);
        nivel.setBlockAndUpdate(pos, estado.setValue(CARGA, carga));
        var baterias = new java.util.ArrayList<BlockPos>();
        Red.repartir(nivel, pos, true, baterias);
        boolean reserva = false;
        for (BlockPos b : baterias) {
            BlockState e = nivel.getBlockState(b);
            int guardada = e.getValue(BateriaBlock.CARGA);
            if (carga > 0 && guardada < 30) {
                nivel.setBlockAndUpdate(b, e.setValue(BateriaBlock.CARGA, guardada + 1));
            } else if (carga == 0 && guardada > 0 && !reserva) {
                nivel.setBlockAndUpdate(b, e.setValue(BateriaBlock.CARGA, guardada - 1));
                reserva = true;
            }
        }
        if (carga == 0 && !reserva) Red.repartir(nivel, pos, false);
        else nivel.scheduleTick(pos, this, PASO);
    }
}
