package com.tercerimpacto.equipo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;

import com.tercerimpacto.Contenido;

/** Corta cables gruesos, mallas metálicas y telarañas de un solo tajo. */
public class CortadorItem extends Item {
    public CortadorItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        var estado = c.getLevel().getBlockState(c.getClickedPos());
        if (!estado.is(Contenido.CABLE.get()) && !estado.is(Blocks.IRON_BARS) && !estado.is(Blocks.IRON_CHAIN)
                && !estado.is(Blocks.COBWEB)) {
            return InteractionResult.PASS;
        }
        if (c.getLevel() instanceof ServerLevel nivel && c.getPlayer() != null) {
            nivel.destroyBlock(c.getClickedPos(), true, c.getPlayer());
            nivel.playSound(null, c.getClickedPos(), SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 0.7F);
            c.getItemInHand().hurtAndBreak(1, c.getPlayer(), c.getHand());
            c.getPlayer().displayClientMessage(Component.literal("Cortado."), true);
        }
        return InteractionResult.SUCCESS;
    }
}
