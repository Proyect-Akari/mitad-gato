package com.tercerimpacto.enemigo;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Base de Fallas y Ángeles: Campo A.T., botín y utilidades de ataque. */
public abstract class Enemigo extends Monster {
    private static final EntityDataAccessor<Integer> GOLPE =
            SynchedEntityData.defineId(Enemigo.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CARGA =
            SynchedEntityData.defineId(Enemigo.class, EntityDataSerializers.INT);

    protected static final ParticleOptions ROJO = new DustParticleOptions(0xFF2030, 1.4F);
    protected static final ParticleOptions AMBAR = new DustParticleOptions(0xFF9A20, 1.6F);

    private float campo = -1;
    private int sinGolpes;

    protected Enemigo(EntityType<? extends Monster> tipo, Level nivel) {
        super(tipo, nivel);
    }

    /** Puntos de Campo A.T.; 0 = sin campo. */
    protected float campoMaximo() {
        return 0;
    }

    public float campo() {
        if (campo < 0) campo = campoMaximo();
        return campo;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        super.defineSynchedData(datos);
        datos.define(GOLPE, 0);
        datos.define(CARGA, 0);
    }

    /** Ticks que quedan de destello del escudo. */
    public int golpe() {
        return entityData.get(GOLPE);
    }

    /** Aviso de ataque, para la animación. */
    public int carga() {
        return entityData.get(CARGA);
    }

    protected void carga(int valor) {
        entityData.set(CARGA, valor);
    }

    /** La carga disruptora apaga el Campo A.T. durante un rato. */
    public void anularCampo(int ticks) {
        if (campoMaximo() <= 0) return;
        campo = 0;
        sinGolpes = 200 - ticks;
        destellar();
    }

    public void destellar() {
        entityData.set(GOLPE, 14);
    }

    @Override
    public boolean hurtServer(ServerLevel nivel, DamageSource fuente, float cantidad) {
        sinGolpes = Math.min(sinGolpes, 0);
        if (campo() > 0 && !fuente.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            float alCampo = cantidad, alCuerpo = cantidad * 0.15F;
            if (fuente.getEntity() instanceof net.minecraft.server.level.ServerPlayer p && fuente.getDirectEntity() == p) {
                float pasa = com.tercerimpacto.equipo.Combate.penetracion(p.getMainHandItem());
                cantidad = com.tercerimpacto.equipo.Combate.golpe(p, this, cantidad);
                alCampo = cantidad * (1 + 4 * pasa);
                alCuerpo = cantidad * (0.15F + 0.6F * pasa);
            }
            if (fuente.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) {
                alCampo *= 1 + 0.25F * com.tercerimpacto.progreso.Progreso.ver(p, "mej_campo")
                        + com.tercerimpacto.progreso.Progreso.ver(p, "sincro") / 100.0F;
            }
            if (fuente.getEntity() instanceof net.minecraft.server.level.ServerPlayer p
                    && com.tercerimpacto.progreso.Progreso.ver(p, "disruptor") > com.tercerimpacto.progreso.Progreso.segundos(p)) {
                alCampo *= 3;
            }
            if (fuente.getEntity() instanceof com.tercerimpacto.vehiculo.Unidad) {
                alCampo = cantidad * 3;
                alCuerpo = cantidad * 0.4F;
            }
            campo = Math.max(0, campo - alCampo);
            destellar();
            if (campo <= 0) {
                sonar(SoundEvents.GLASS_BREAK, 2.0F, 0.5F);
                particulas(nivel, ParticleTypes.END_ROD, 60, getBbWidth());
            } else {
                sonar(SoundEvents.AMETHYST_BLOCK_HIT, 2.0F, 0.6F);
            }
            cantidad = alCuerpo;
        }
        return super.hurtServer(nivel, fuente, cantidad * vulnerabilidad());
    }

    /** Multiplicador de daño (núcleo expuesto). */
    protected float vulnerabilidad() {
        return 1;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel nivel) {
            if (nivel.getDifficulty() == Difficulty.PEACEFUL) {
                discard();
                return;
            }
            if (golpe() > 0) entityData.set(GOLPE, golpe() - 1);
            // El campo se regenera tras 10 segundos sin recibir golpes.
            if (++sinGolpes > 200 && campo() < campoMaximo()) {
                campo = campoMaximo();
                destellar();
                sonar(SoundEvents.BEACON_ACTIVATE, 1.0F, 1.6F);
            }
        }
    }

    protected void sonar(SoundEvent sonido, float volumen, float tono) {
        level().playSound(null, getX(), getY(), getZ(), sonido, SoundSource.HOSTILE, volumen, tono);
    }

    protected void particulas(ServerLevel nivel, ParticleOptions tipo, int n, double radio) {
        nivel.sendParticles(tipo, getX(), getY() + getBbHeight() / 2, getZ(), n, radio, radio, radio, 0.1);
    }

    /** Lo que deja al morir. */
    protected ItemStack botin() {
        return new ItemStack(Enemigos.FRAGMENTO.get(), random.nextInt(2));
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel nivel, DamageSource fuente, boolean porJugador) {
        super.dropCustomDeathLoot(nivel, fuente, porJugador);
        ItemStack pila = botin();
        if (!pila.isEmpty()) spawnAtLocation(nivel, pila);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput salida) {
        super.addAdditionalSaveData(salida);
        salida.putFloat("campo_at", campo());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput entrada) {
        super.readAdditionalSaveData(entrada);
        campo = entrada.getFloatOr("campo_at", campoMaximo());
    }

    protected static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder base(double vida, double velocidad,
            double dano) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, vida)
                .add(Attributes.MOVEMENT_SPEED, velocidad).add(Attributes.ATTACK_DAMAGE, dano)
                .add(Attributes.FOLLOW_RANGE, 40);
    }
}
