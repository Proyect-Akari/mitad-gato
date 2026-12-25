package com.tercerimpacto.sistemas;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class PortatilItem extends Item {
    public PortatilItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResult use(Level nivel, Player jugadora, InteractionHand mano) {
        if (jugadora instanceof ServerPlayer j) Portatil.abrir(j, 0);
        return InteractionResult.SUCCESS;
    }
}
