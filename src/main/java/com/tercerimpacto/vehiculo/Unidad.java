package com.tercerimpacto.vehiculo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.enemigo.Enemigo;
import com.tercerimpacto.mundo.Unidades;

/** Gigante de WILLE que Akari pilota. Sin piloto vuelve a su puesto y no hace nada. */
public class Unidad extends PathfinderMob {
    public static final int AUTONOMIA = 20 * 300;
    private static final EntityDataAccessor<Integer> SINCRO = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ENERGIA = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> INTEGRIDAD = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ARMA = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ESCUDO = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private long puesto;

    public Unidad(EntityType<? extends PathfinderMob> tipo, Level nivel) {
        super(tipo, nivel);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 400.0)
                .add(Attributes.SCALE, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.45)
                .add(Attributes.STEP_HEIGHT, 3.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 64.0)
                .add(Attributes.CAMERA_DISTANCE, 3.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(SINCRO, 0).define(ENERGIA, AUTONOMIA).define(INTEGRIDAD, 100).define(ARMA, 0).define(ESCUDO, 0);
    }

    public int cual() {
        return getType() == Contenido.CENTINELA.get() ? 1 : 0;
    }

    public int sincro() { return entityData.get(SINCRO); }
    public int energia() { return entityData.get(ENERGIA); }
    public int integridad() { return entityData.get(INTEGRIDAD); }
    public int esperaArma() { return entityData.get(ARMA); }
    public int esperaEscudo() { return entityData.get(ESCUDO); }

    public void puesto(BlockPos p) {
        puesto = p.asLong();
    }

    public void activar(int sincro, int integridad) {
        entityData.set(SINCRO, sincro);
        entityData.set(INTEGRIDAD, integridad);
        entityData.set(ENERGIA, AUTONOMIA);
    }

    @Override
    protected InteractionResult mobInteract(Player jugadora, InteractionHand mano) {
        if (jugadora instanceof ServerPlayer j && !isVehicle()) Unidades.abordar(j, this);
        return InteractionResult.SUCCESS;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p ? p : null;
    }

    @Override
    protected Vec3 getRiddenInput(Player piloto, Vec3 entrada) {
        if (energia() <= 0) return Vec3.ZERO;
        float adelante = piloto.zza;
        return new Vec3(piloto.xxa * 0.5F, 0, adelante < 0 ? adelante * 0.4F : adelante);
    }

    @Override
    protected void tickRidden(Player piloto, Vec3 entrada) {
        super.tickRidden(piloto, entrada);
        if (energia() <= 0) return;
        float giro = piloto.getYRot();
        setRot(giro, piloto.getXRot() * 0.3F);
        yRotO = yBodyRot = yHeadRot = giro;
    }

    @Override
    protected float getRiddenSpeed(Player piloto) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (0.6F + sincro() / 200.0F);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity quien) {
        return position().add(0, 0.2, 0);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel nivel)) return;
        if (esperaArma() > 0) entityData.set(ARMA, esperaArma() - 1);
        if (esperaEscudo() > 0) entityData.set(ESCUDO, esperaEscudo() - 1);
        BlockPos casa = BlockPos.of(puesto);
        if (getFirstPassenger() instanceof ServerPlayer) {
            // Cerca del puesto va enchufada al cable umbilical; lejos tira de la batería interna.
            boolean cable = puesto != 0 && casa.distSqr(blockPosition()) < 64 * 64;
            entityData.set(ENERGIA, cable ? Math.min(AUTONOMIA, energia() + 20) : Math.max(0, energia() - 1));
            if (tickCount % 12 == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.001) {
                nivel.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_STEP, SoundSource.NEUTRAL, 2.0F, 0.5F);
                nivel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.3, getZ(), 8, 2, 0.2, 2, 0.01);
            }
        } else if (puesto != 0 && tickCount % 40 == 0 && casa.distSqr(blockPosition()) > 4) {
            snapTo(casa.getX() + 0.5, casa.getY(), casa.getZ() + 0.5, 180, 0);
            setDeltaMovement(Vec3.ZERO);
        }
    }

    private boolean blanco(Entity e) {
        return e != this && e instanceof LivingEntity v && v.isAlive() && (v instanceof Enemy || v instanceof Enemigo);
    }

    private float fuerza(float base) {
        return base * (0.5F + sincro() / 100.0F);
    }

    /** Ataque: la Égida barre lo que tiene delante; el Centinela dispara a lo lejos. */
    public void atacar(ServerPlayer j) {
        if (energia() <= 0 || esperaArma() > 0 || !(level() instanceof ServerLevel nivel)) return;
        swing(InteractionHand.MAIN_HAND, true);
        if (cual() == 0) {
            entityData.set(ARMA, 25);
            Vec3 frente = Vec3.directionFromRotation(0, j.getYRot());
            for (Entity e : nivel.getEntities(this, getBoundingBox().inflate(14, 4, 14), this::blanco)) {
                if (e.position().subtract(position()).multiply(1, 0, 1).normalize().dot(frente) > 0.2) {
                    e.hurtServer(nivel, nivel.damageSources().mobAttack(this), fuerza(30));
                }
            }
            nivel.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.5F, 0.6F);
            Vec3 golpe = position().add(frente.scale(11));
            nivel.sendParticles(ParticleTypes.EXPLOSION, golpe.x, golpe.y + 4, golpe.z, 8, 3, 2, 3, 0);
        } else {
            entityData.set(ARMA, 70);
            Vec3 ojo = j.getEyePosition(), mira = j.getLookAngle();
            for (int d = 4; d < 96; d += 2) {
                Vec3 p = ojo.add(mira.scale(d));
                nivel.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                var cerca = nivel.getEntities(this, new net.minecraft.world.phys.AABB(p, p).inflate(2), this::blanco);
                if (!cerca.isEmpty()) {
                    cerca.getFirst().hurtServer(nivel, nivel.damageSources().mobAttack(this), fuerza(70));
                    nivel.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 6, 1, 1, 1, 0);
                    break;
                }
                if (nivel.getBlockState(BlockPos.containing(p)).blocksMotion()) break;
            }
            nivel.playSound(null, blockPosition(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 2.0F, 0.7F);
        }
    }

    /** Barrera: unos segundos casi sin daño. */
    public void barrera(ServerPlayer j) {
        if (energia() <= 0 || esperaEscudo() > 0 || !(level() instanceof ServerLevel nivel)) return;
        entityData.set(ESCUDO, 20 * 30);
        entityData.set(ENERGIA, Math.max(0, energia() - 20 * 20));
        addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 20 * 8, 3));
        nivel.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0F, 1.4F);
        nivel.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 10, getZ(), 120, 5, 8, 5, 0.02);
    }

    private void golpeada(ServerPlayer piloto, float cantidad) {
        if (hasEffect(MobEffects.RESISTANCE)) cantidad *= 0.2F;
        int resta = Math.max(1, Math.round(cantidad / 2));
        entityData.set(INTEGRIDAD, Math.max(0, integridad() - resta));
        Unidades.anotar(piloto, cual(), 100 - integridad());
        level().playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_HURT, SoundSource.PLAYERS, 1.5F, 0.6F);
        if (integridad() <= 0) {
            piloto.stopRiding();
            piloto.displayClientMessage(net.minecraft.network.chat.Component.literal("§cLa unidad cayó. Hay que repararla."), false);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel nivel, DamageSource fuente, float cantidad) {
        if (fuente.getEntity() != this && getFirstPassenger() instanceof ServerPlayer j && fuente.getEntity() != j
                && invulnerableTime == 0) {
            invulnerableTime = 20;
            golpeada(j, cantidad);
            return true;
        }
        return false;
    }

    /** Dentro de la cabina los golpes los recibe el blindaje, no Akari. */
    public static void proteger(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer j && j.getVehicle() instanceof Unidad u) {
            e.setCanceled(true);
            if (e.getSource().getEntity() != null && u.invulnerableTime == 0) {
                u.invulnerableTime = 20;
                u.golpeada(j, e.getAmount());
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput salida) {
        super.addAdditionalSaveData(salida);
        salida.putLong("puesto", puesto);
        salida.putInt("sincro", sincro());
        salida.putInt("energia", energia());
        salida.putInt("integridad", integridad());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput entrada) {
        super.readAdditionalSaveData(entrada);
        puesto = entrada.getLongOr("puesto", 0);
        entityData.set(SINCRO, entrada.getIntOr("sincro", 0));
        entityData.set(ENERGIA, entrada.getIntOr("energia", AUTONOMIA));
        entityData.set(INTEGRIDAD, entrada.getIntOr("integridad", 100));
    }
}
