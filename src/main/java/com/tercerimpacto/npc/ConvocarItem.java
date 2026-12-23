package com.tercerimpacto.npc;

import java.util.function.Supplier;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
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
            for (Rol rol : Rol.values()) {
                if (com.tercerimpacto.Contenido.PERSONAJES.get(rol).get() != tipo.get()) continue;
                var punto = contexto.getClickedPos().relative(contexto.getClickedFace());
                Personaje p = Registro.traer(nivel, rol, punto);
                if (p != null) {
                    Registro registro = Registro.de(nivel.getServer());
                    registro.ficha(rol).casa = punto;
                    registro.setDirty();
                }
            }
        }
        return InteractionResult.SUCCESS;
    }
}
