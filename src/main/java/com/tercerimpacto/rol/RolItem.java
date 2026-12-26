package com.tercerimpacto.rol;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Objetos que no sirven para pelear: sirven para vivir. */
public class RolItem extends Item {
    public enum Tipo { MATE, CAMARA, ARMONICA, PELUCHE, CEPILLO }

    private final Tipo tipo;

    public RolItem(Properties propiedades, Tipo tipo) {
        super(propiedades);
        this.tipo = tipo;
    }

    @Override
    public InteractionResult use(Level nivel, Player jugadora, InteractionHand mano) {
        if (jugadora instanceof ServerPlayer j) Rolplay.usar(j, tipo);
        return InteractionResult.SUCCESS;
    }
}
