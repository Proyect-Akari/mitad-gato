package com.tercerimpacto.sigilo;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Rejilla de ventilación: solo pasa quien mide menos de un bloque, o sea Akari en cuatro patas. */
public class RejillaBlock extends Block {
    public RejillaBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState estado, BlockGetter nivel, BlockPos pos, CollisionContext contexto) {
        if (contexto instanceof EntityCollisionContext c && c.getEntity() instanceof net.minecraft.world.entity.player.Player p
                && p.getBbHeight() < 1.0F) return Shapes.empty();
        return Shapes.block();
    }
}
