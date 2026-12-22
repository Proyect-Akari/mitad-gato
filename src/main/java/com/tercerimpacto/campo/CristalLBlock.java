package com.tercerimpacto.campo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Pisarlo lastima y contamina. Agacharse evita el daño. */
public class CristalLBlock extends Block {
    public CristalLBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public void stepOn(Level nivel, BlockPos pos, BlockState estado, Entity entidad) {
        if (entidad instanceof ServerPlayer jugadora && !jugadora.isSteppingCarefully()
                && !jugadora.isCreative() && jugadora.tickCount % 10 == 0) {
            CampoL.sumar(jugadora, 4);
            CampoL.danar(jugadora, 1.0F);
        }
        super.stepOn(nivel, pos, estado, entidad);
    }
}
