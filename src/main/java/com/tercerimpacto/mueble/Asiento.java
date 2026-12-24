package com.tercerimpacto.mueble;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Entidad invisible sobre la que la jugadora se sienta. */
public class Asiento extends Entity {
    public Asiento(EntityType<?> tipo, Level nivel) {
        super(tipo, nivel);
        noPhysics = true;
    }

    public static void sentar(Level nivel, BlockPos pos, Player jugadora, double altura) {
        if (nivel.isClientSide() || jugadora.isPassenger() || !nivel.getEntitiesOfClass(Asiento.class,
                new net.minecraft.world.phys.AABB(pos)).isEmpty()) return;
        Asiento a = new Asiento(Muebles.ASIENTO.get(), nivel);
        a.setPos(pos.getX() + 0.5, pos.getY() + altura, pos.getZ() + 0.5);
        nivel.addFreshEntity(a);
        jugadora.startRiding(a);
    }

    /** Al levantarse queda de pie junto al asiento, nunca dentro del mueble ni de la pared. */
    @Override
    public net.minecraft.world.phys.Vec3 getDismountLocationForPassenger(net.minecraft.world.entity.LivingEntity quien) {
        BlockPos base = blockPosition();
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos p = base.relative(d);
            if (level().getBlockState(p).getCollisionShape(level(), p).isEmpty()
                    && level().getBlockState(p.above()).getCollisionShape(level(), p.above()).isEmpty()
                    && !level().getBlockState(p.below()).getCollisionShape(level(), p.below()).isEmpty()) {
                return net.minecraft.world.phys.Vec3.atBottomCenterOf(p);
            }
        }
        return new net.minecraft.world.phys.Vec3(getX(), base.getY() + 0.6, getZ());
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (getPassengers().isEmpty()
                || level().getBlockState(blockPosition()).isAir())) discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) { }

    @Override
    public boolean hurtServer(ServerLevel nivel, DamageSource fuente, float cantidad) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput entrada) { }

    @Override
    protected void addAdditionalSaveData(ValueOutput salida) { }
}
