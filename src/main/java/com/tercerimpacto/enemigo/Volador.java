package com.tercerimpacto.enemigo;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Enemigo que flota: sin gravedad y movido a mano. */
public abstract class Volador extends Enemigo {
    protected int reloj;
    private Vec3 ronda;

    protected Volador(EntityType<? extends Monster> tipo, Level nivel) {
        super(tipo, nivel);
        setNoGravity(true);
    }

    @Override
    public boolean causeFallDamage(double altura, float factor, DamageSource fuente) {
        return false;
    }

    @Override
    protected void customServerAiStep(ServerLevel nivel) {
        super.customServerAiStep(nivel);
        reloj++;
        if (ronda == null) ronda = position();
        Player p = nivel.getNearestPlayer(getX(), getY(), getZ(), 56,
                e -> e instanceof Player j && !j.isCreative() && !j.isSpectator() && j.isAlive());
        if (p == null) {
            // Planea en círculos sobre su sitio.
            double a = (tickCount + getId() * 37) * 0.02;
            volar(ronda.add(Math.cos(a) * 9, Math.sin(a * 2) * 1.5, Math.sin(a) * 9), 0.15);
        } else {
            combatir(nivel, p);
            mirar(p.getX(), p.getZ());
        }
    }

    protected abstract void combatir(ServerLevel nivel, Player p);

    protected void volar(Vec3 destino, double velocidad) {
        Vec3 d = destino.subtract(position());
        double largo = d.length();
        Vec3 v = largo < 0.3 ? Vec3.ZERO : d.scale(Math.min(velocidad, largo * 0.2) / largo);
        setDeltaMovement(getDeltaMovement().scale(0.6).add(v.scale(0.5)));
    }

    protected void mirar(double x, double z) {
        float giro = (float) (Math.toDegrees(Math.atan2(z - getZ(), x - getX())) - 90);
        setYRot(giro);
        yBodyRot = giro;
        yHeadRot = giro;
    }

    protected boolean aLaVista(Vec3 desde, Vec3 hasta) {
        return level().clip(new ClipContext(desde, hasta, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() == HitResult.Type.MISS;
    }
}
