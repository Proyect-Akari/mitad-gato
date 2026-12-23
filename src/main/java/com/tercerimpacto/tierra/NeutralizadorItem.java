package com.tercerimpacto.tierra;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;

import com.tercerimpacto.Contenido;

/** Lava la tierra roja: queda tierra que se puede arar y sembrar. */
public class NeutralizadorItem extends Item {
    public NeutralizadorItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        var nivel = c.getLevel();
        boolean algo = false;
        for (BlockPos p : BlockPos.betweenClosed(c.getClickedPos().offset(-1, 0, -1), c.getClickedPos().offset(1, 0, 1))) {
            BlockState limpio = limpiar(nivel.getBlockState(p));
            if (limpio == null) continue;
            algo = true;
            if (nivel instanceof ServerLevel s) {
                s.setBlockAndUpdate(p, limpio);
                s.sendParticles(ParticleTypes.SPLASH, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 8, 0.3, 0.1, 0.3, 0);
                s.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 3, 0.3, 0.2, 0.3, 0);
            }
        }
        if (!algo) return InteractionResult.PASS;
        nivel.playSound(c.getPlayer(), c.getClickedPos(), SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 0.8F);
        if (c.getPlayer() == null || !c.getPlayer().isCreative()) c.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }

    private static BlockState limpiar(BlockState antes) {
        if (antes.is(Contenido.TIERRA_ROJA.get()) || antes.is(Contenido.ARENA_CARMESI.get())
                || antes.is(Contenido.SAL_ROJA.get())) return Blocks.DIRT.defaultBlockState();
        // El sustrato oscuro ya es fértil: queda arado y húmedo.
        if (antes.is(Contenido.SUSTRATO_OSCURO.get())) {
            return Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
        }
        return null;
    }
}
