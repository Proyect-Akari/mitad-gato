package com.tercerimpacto.tierra;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Corriente de aire de los conductos: flota, sube mirando arriba y baja agachada o mirando abajo. */
public class ConductoBlock extends Block {
    private static final double SUBIDA = 0.5, BAJADA = -0.6;

    public ConductoBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected RenderShape getRenderShape(BlockState estado) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter nivel, BlockPos pos, CollisionContext contexto) {
        return Shapes.empty();
    }

    @Override
    protected void entityInside(BlockState estado, Level nivel, BlockPos pos, Entity entidad,
            InsideBlockEffectApplier efectos, boolean preciso) {
        if (!(entidad instanceof Player jugadora) || jugadora.isSpectator() || jugadora.getAbilities().flying) return;
        float mirada = jugadora.getXRot(); // negativo = hacia arriba
        double vy = jugadora.isShiftKeyDown() || mirada > 50 ? BAJADA : mirada < -25 ? SUBIDA : 0;
        Vec3 v = jugadora.getDeltaMovement();
        jugadora.setDeltaMovement(v.x, vy, v.z);
        jugadora.resetFallDistance();
    }

    @Override
    public void animateTick(BlockState estado, Level nivel, BlockPos pos, RandomSource azar) {
        if (azar.nextInt(6) == 0) {
            nivel.addParticle(ParticleTypes.END_ROD, pos.getX() + azar.nextDouble(), pos.getY() + azar.nextDouble(),
                    pos.getZ() + azar.nextDouble(), 0, 0.08, 0);
        }
    }
}
