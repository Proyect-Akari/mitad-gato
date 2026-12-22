package com.tercerimpacto.campo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Cortante: lastima a quien va sin calzado. */
public class CristalLBlock extends Block {
    public CristalLBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public void stepOn(Level nivel, BlockPos pos, BlockState estado, Entity entidad) {
        if (entidad instanceof ServerPlayer jugadora && !jugadora.isSteppingCarefully()
                && !jugadora.isCreative() && jugadora.tickCount % 10 == 0
                && jugadora.getItemBySlot(EquipmentSlot.FEET).isEmpty()) {
            CampoL.sumar(jugadora, 4);
            CampoL.danar(jugadora, 1.0F);
            jugadora.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
            ((ServerLevel) nivel).sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                    jugadora.getX(), jugadora.getY() + 0.1, jugadora.getZ(), 6, 0.2, 0.05, 0.2, 0.0);
        }
        super.stepOn(nivel, pos, estado, entidad);
    }
}
