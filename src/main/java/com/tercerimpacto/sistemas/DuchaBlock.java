package com.tercerimpacto.sistemas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import com.tercerimpacto.Datos;
import com.tercerimpacto.cordura.Cordura;
import com.tercerimpacto.dialogo.Esperas;

/** Lava el polvo rojo: saca la contaminación y aclara la cabeza. */
public class DuchaBlock extends Block {
    public DuchaBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player jugadora, BlockHitResult golpe) {
        if (jugadora instanceof ServerPlayer j && nivel instanceof ServerLevel mundo) {
            if (!Esperas.usar(j, "ducha", 2400)) {
                j.displayClientMessage(Component.literal("El tanque de agua caliente todavía se está llenando."), true);
                return InteractionResult.SUCCESS;
            }
            j.setData(Datos.EXPOSICION, 0);
            j.clearFire();
            Cordura.sumar(j, 12);
            mundo.sendParticles(ParticleTypes.FALLING_WATER, j.getX(), j.getY() + 2.2, j.getZ(), 120, 0.3, 0.1, 0.3, 0);
            mundo.sendParticles(ParticleTypes.CLOUD, j.getX(), j.getY() + 0.6, j.getZ(), 20, 0.4, 0.4, 0.4, 0.01);
            mundo.playSound(null, pos, SoundEvents.WEATHER_RAIN, SoundSource.BLOCKS, 1.0F, 1.2F);
            j.displayClientMessage(Component.literal("El agua sale roja un rato. Después, clara."), true);
        }
        return InteractionResult.SUCCESS;
    }
}
