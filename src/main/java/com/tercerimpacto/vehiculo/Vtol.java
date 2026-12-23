package com.tercerimpacto.vehiculo;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.dialogo.Esperas;

/** Aeronave autónoma: llega, desciende, abre la rampa, deja suministros y se va. */
public class Vtol extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> RAMPA =
            SynchedEntityData.defineId(Vtol.class, EntityDataSerializers.BOOLEAN);

    private Vec3 destino;
    private int fase; // 0 llega, 1 desciende, 2 en tierra, 3 se va
    private int reloj;

    public Vtol(EntityType<? extends PathfinderMob> tipo, Level nivel) {
        super(tipo, nivel);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 200.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        super.defineSynchedData(datos);
        datos.define(RAMPA, false);
    }

    public boolean rampaAbierta() {
        return entityData.get(RAMPA);
    }

    public static void llamar(ServerPlayer jugadora) {
        if (!Esperas.usar(jugadora, "vtol", 12000)) {
            jugadora.displayClientMessage(Component.literal("WILLE: La aeronave sigue ocupada ("
                    + (Esperas.falta(jugadora, "vtol") + 1199) / 1200 + " min)."), false);
            return;
        }
        enviar(jugadora);
        jugadora.displayClientMessage(Component.literal("WILLE: VTOL en camino. Despeja la zona."), false);
    }

    /** Aparece lejos y vuela hacia un punto junto a la jugadora. */
    public static Vtol enviar(ServerPlayer jugadora) {
        ServerLevel nivel = (ServerLevel) jugadora.level();
        var mira = Vec3.directionFromRotation(0, jugadora.getYRot());
        double x = jugadora.getX() + mira.x * 10, z = jugadora.getZ() + mira.z * 10;
        Vtol v = Contenido.VTOL.get().create(nivel, EntitySpawnReason.EVENT);
        if (v == null) return null;
        int suelo = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        v.destino = new Vec3(x, suelo + 0.2, z);
        v.snapTo(x - 40, suelo + 30, z - 40, -45, 0);
        nivel.addFreshEntity(v);
        return v;
    }

    /** De vez en cuando pasa sola sobre las zonas rojas. */
    public static void patrulla(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j) || j.tickCount % 1200 != 0 || j.isSpectator()) return;
        ServerLevel nivel = (ServerLevel) j.level();
        String bioma = nivel.getBiome(j.blockPosition()).getRegisteredName();
        if (bioma.startsWith(TercerImpacto.MOD_ID) && nivel.canSeeSky(j.blockPosition()) && nivel.getRandom().nextInt(12) == 0) {
            enviar(j);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel nivel)) return;
        if (destino == null) {
            discard();
            return;
        }
        reloj++;
        Vec3 meta = switch (fase) {
            case 0 -> destino.add(0, 16, 0);
            case 3 -> destino.add(60, 40, 60);
            default -> destino;
        };
        Vec3 hacia = meta.subtract(position());
        double velocidad = fase == 1 ? 0.15 : 0.6;
        if (fase != 2 && hacia.length() > 0.3) {
            Vec3 paso = hacia.normalize().scale(Math.min(velocidad, hacia.length()));
            setPos(position().add(paso));
            if (paso.horizontalDistanceSqr() > 0.01) {
                float rumbo = (float) Math.toDegrees(Math.atan2(-paso.x, paso.z));
                setYRot(rumbo);
                yBodyRot = yHeadRot = rumbo;
            }
        } else if (fase == 0) {
            fase = 1;
        } else if (fase == 1) {
            fase = 2;
            reloj = 0;
            entityData.set(RAMPA, true);
            nivel.playSound(null, blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.NEUTRAL, 1.5F, 0.5F);
        } else if (fase == 3) {
            discard();
        }
        if (fase == 2) {
            if (reloj == 40) suministrar(nivel);
            if (reloj == 200) {
                entityData.set(RAMPA, false);
                fase = 3;
            }
        }
        deltaMovement();
        if (tickCount % 4 == 0) {
            nivel.playSound(null, blockPosition(), SoundEvents.ELYTRA_FLYING, SoundSource.NEUTRAL, 0.12F, 0.6F);
        }
        double altura = getY() - destino.y;
        if (altura < 10 && fase != 2 || tickCount % 3 == 0) {
            nivel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.5, getZ(), 1, 1.6, 0.1, 1.6, 0.01);
            if (altura < 10) {
                nivel.sendParticles(new DustParticleOptions(0xB03A22, 2.0F), getX(), destino.y + 0.3, getZ(),
                        20, 3.0, 0.2, 3.0, 0.1);
            }
        }
        if (tickCount > 1800) discard();
    }

    private void deltaMovement() {
        setDeltaMovement(Vec3.ZERO);
    }

    private void suministrar(ServerLevel nivel) {
        Vec3 atras = Vec3.directionFromRotation(0, getYRot()).scale(-4);
        for (ItemStack pila : new ItemStack[] {
                new ItemStack(Contenido.RACION.get(), 3), new ItemStack(Contenido.FILTRO.get()),
                new ItemStack(Contenido.NEUTRALIZADOR.get(), 4), new ItemStack(Contenido.SEMILLAS.get())}) {
            nivel.addFreshEntity(new ItemEntity(nivel, getX() + atras.x, destino.y + 1, getZ() + atras.z, pila));
        }
    }

    @Override
    public boolean hurtServer(ServerLevel nivel, DamageSource fuente, float cantidad) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
