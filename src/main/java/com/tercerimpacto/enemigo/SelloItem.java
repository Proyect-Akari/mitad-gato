package com.tercerimpacto.enemigo;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.tercerimpacto.mundo.Sitio;

/** Llama a un jefe bien lejos, delante de Akari. */
public class SelloItem extends Item {
    private final Supplier<? extends EntityType<?>> tipo;

    public SelloItem(Properties propiedades, Supplier<? extends EntityType<?>> tipo) {
        super(propiedades);
        this.tipo = tipo;
    }

    @Override
    public InteractionResult use(Level mundo, Player j, InteractionHand mano) {
        if (mundo instanceof ServerLevel nivel) {
            Vec3 p = j.position().add(Vec3.directionFromRotation(0, j.getYRot()).scale(55));
            BlockPos donde = Sitio.suelo(nivel, (int) p.x, (int) p.z, j.getBlockY() + 30);
            if (tipo.get().spawn(nivel, donde, EntitySpawnReason.MOB_SUMMONED) == null) {
                j.displayClientMessage(Component.literal("§7El sello no responde (¿dificultad pacífica?)."), true);
            } else {
                j.getItemInHand(mano).consume(1, j);
                j.displayClientMessage(Component.literal("§cPatrón azul. Algo enorme está en pie."), false);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
