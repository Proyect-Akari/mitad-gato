package com.tercerimpacto.vehiculo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

import com.tercerimpacto.Contenido;

/** Despliega el 4x4 donde apuntes. */
public class LlaveItem extends Item {
    public LlaveItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (c.getLevel() instanceof ServerLevel nivel) {
            var punto = c.getClickedPos().relative(c.getClickedFace());
            if (Contenido.TODOTERRENO.get().spawn(nivel, punto, EntitySpawnReason.SPAWN_ITEM_USE) != null) {
                c.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
