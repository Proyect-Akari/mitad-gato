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

    static void sentar(Level nivel, BlockPos pos, Player jugadora, double altura) {
        if (jugadora.isPassenger() || !nivel.getEntitiesOfClass(Asiento.class,
                new net.minecraft.world.phys.AABB(pos)).isEmpty()) return;
        Asiento a = new Asiento(Muebles.ASIENTO.get(), nivel);
        a.setPos(pos.getX() + 0.5, pos.getY() + altura, pos.getZ() + 0.5);
        nivel.addFreshEntity(a);
        jugadora.startRiding(a);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && getPassengers().isEmpty()) discard();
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
