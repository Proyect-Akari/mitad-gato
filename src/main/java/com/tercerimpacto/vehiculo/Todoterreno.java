package com.tercerimpacto.vehiculo;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Registro;
import com.tercerimpacto.npc.Rol;

/** Blindado 4x4 de WILLE. Lo conduce Misato en patrulla, o la jugadora si ella confía. */
public class Todoterreno extends PathfinderMob {
    private static final int CONFIANZA = 40;

    public Todoterreno(EntityType<? extends PathfinderMob> tipo, Level nivel) {
        super(tipo, nivel);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.SAFE_FALL_DISTANCE, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        // Solo patrulla cuando Misato va al volante.
        goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 1.0, 20) {
            @Override
            public boolean canUse() {
                return conduceMisato() && super.canUse();
            }
        });
    }

    private boolean conduceMisato() {
        return getFirstPassenger() instanceof Personaje p && p.rol() == Rol.MISATO;
    }

    @Override
    protected InteractionResult mobInteract(Player jugadora, InteractionHand mano) {
        if (jugadora instanceof ServerPlayer j) {
            int confianza = Registro.de(((ServerLevel) level()).getServer()).ficha(Rol.MISATO).memoria
                    .containsKey(j.getUUID()) ? Registro.de(((ServerLevel) level()).getServer())
                    .ficha(Rol.MISATO).memoria.get(j.getUUID()).confianza : 0;
            if (confianza < CONFIANZA && !j.isCreative()) {
                j.displayClientMessage(Component.literal(
                        "Bloqueado. Misato todavía no confía lo suficiente (" + confianza + "/" + CONFIANZA + ")."), true);
            } else {
                if (conduceMisato()) ejectPassengers();
                j.startRiding(this);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected Vec3 getRiddenInput(Player conductora, Vec3 entrada) {
        float adelante = conductora.zza;
        return new Vec3(0, 0, adelante < 0 ? adelante * 0.35F : adelante);
    }

    @Override
    protected void tickRidden(Player conductora, Vec3 entrada) {
        super.tickRidden(conductora, entrada);
        // Se dirige con A y D, como un volante.
        float giro = getYRot() - conductora.xxa * 4.5F;
        setRot(giro, 0);
        yRotO = yBodyRot = yHeadRot = giro;
    }

    @Override
    protected float getRiddenSpeed(Player conductora) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel nivel && tickCount % 4 == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.01) {
            nivel.sendParticles(new DustParticleOptions(0x9A3A24, 1.5F), getX(), getY() + 0.2, getZ(), 6, 0.8, 0.1, 0.8, 0);
        }
        // Misato sube cuando anda cerca y libre; baja si le das una orden.
        if (level() instanceof ServerLevel nivel && tickCount % 100 == 0) {
            var ficha = Registro.de(nivel.getServer()).ficha(Rol.MISATO);
            if (conduceMisato() && (ficha.modo != Registro.Modo.LIBRE || random.nextInt(12) == 0)) {
                ejectPassengers();
            } else if (!isVehicle() && ficha.modo == Registro.Modo.LIBRE && random.nextInt(6) == 0) {
                Personaje p = Registro.buscar(nivel.getServer(), ficha.uuid);
                if (p != null && p.level() == nivel && distanceToSqr(p) < 64) p.startRiding(this);
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel nivel, DamageSource fuente, float cantidad) {
        // Agachada y golpeando, se guarda como llave.
        if (fuente.getEntity() instanceof ServerPlayer j && j.isCrouching()) {
            j.getInventory().placeItemBackInInventory(
                    new net.minecraft.world.item.ItemStack(com.tercerimpacto.Contenido.LLAVE.get()));
            discard();
            return true;
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;
    }
}
