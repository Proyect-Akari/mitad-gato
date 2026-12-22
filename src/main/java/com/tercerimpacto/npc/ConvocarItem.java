package com.tercerimpacto.npc;

import java.util.function.Supplier;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Coloca un personaje; ese punto queda como su sector. */
public class ConvocarItem extends Item {
    private final Supplier<EntityType<Personaje>> tipo;

    public ConvocarItem(Properties propiedades, Supplier<EntityType<Personaje>> tipo) {
        super(propiedades);
        this.tipo = tipo;
    }

    @Override
    public InteractionResult useOn(UseOnContext contexto) {
        if (contexto.getLevel() instanceof ServerLevel nivel) {
            tipo.get().spawn(nivel, contexto.getClickedPos().relative(contexto.getClickedFace()),
                    EntitySpawnReason.SPAWN_ITEM_USE);
            contexto.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
