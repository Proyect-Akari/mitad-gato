package com.tercerimpacto.cordura;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** La figura sin rostro. Solo existe en la pantalla de quien la ve. */
public class Figura extends Entity {
    public Figura(EntityType<? extends Figura> tipo, Level nivel) {
        super(tipo, nivel);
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
