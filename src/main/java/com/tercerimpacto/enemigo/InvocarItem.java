package com.tercerimpacto.enemigo;

import java.util.function.Supplier;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Para probar: hace aparecer un enemigo (solo desde el inventario creativo). */
public class InvocarItem extends Item {
    private final Supplier<? extends EntityType<?>> tipo;

    public InvocarItem(Properties propiedades, Supplier<? extends EntityType<?>> tipo) {
        super(propiedades);
        this.tipo = tipo;
    }

    @Override
    public InteractionResult useOn(UseOnContext contexto) {
        if (contexto.getLevel() instanceof ServerLevel nivel) {
            tipo.get().spawn(nivel, contexto.getClickedPos().relative(contexto.getClickedFace()), EntitySpawnReason.SPAWN_ITEM_USE);
        }
        return InteractionResult.SUCCESS;
    }
}
