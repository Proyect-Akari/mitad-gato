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
    private static final EntityDataAccessor<Integer> BARRERA = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> EMPUNADA = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final int DURA = 160;
    public static final int NADA = 0, TAJO = 1, ESTOCADA = 2, POSITRON = 3, CARGA = 45, FUEGO = 40;
    public static final int PUNO_D = 4, PUNO_I = 5, PATADA = 6, SALTO = 7, REMATE = 8, DUELO_MAX = 160;
    private static final EntityDataAccessor<Integer> IMPACTO = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    /** Vuelo con propulsores, llevado por el cliente de la piloto: tics transcurridos, o -1. */
    public int vuelo = -1, listoSalto;
    public boolean picado, aterrizo;
    /** Animación del bloqueo en el cliente. */
    public float guardiaK, guardiaAntes;
    public int impactoCliente;
    private int impactoVisto, esperaSalto;
    private static final EntityDataAccessor<Boolean> GUARDIA = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CARRERA = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DUELO = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DUELO_T = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RIVAL = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    /** En el cliente de la piloto: si está pidiendo correr, y el impulso acumulado (0 a 1). */
    public boolean pideCorrer;
    private float impulso, giroAntes;
    public float zancada, zancadaAntes;
    private double antesX, antesZ, recorrido, caida;
    private int combo, ultimoGolpe, esperaDuelo, ultimoPulso, pulsoPerfecto, dueloCliente = -1;
    private float barraDuelo;
    private boolean pie;
    private static final EntityDataAccessor<Integer> ACCION = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PASO = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> FIN_X = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> FIN_Y = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> FIN_Z = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LANZA = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ALIADA = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CABLE = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockPos> TOMA = SynchedEntityData.defineId(Unidad.class, EntityDataSerializers.BLOCK_POS);
    public static final int CUENTA = 60;
    private boolean cortado;
    private java.util.UUID objetivo;
    private int lanzaCliente, lanzaVista;
    private int surcado;
    private long puesto;
    /** Solo en el cliente: cuánto lleva despierta (0 encorvada, 40 erguida). */
    public int despierta, despiertaAntes;
    private int pasoCliente, accionCliente;

    /** El paso de la acción para dibujar: el cliente lo cuenta solo, porque el del servidor llega de a saltos. */
    public int pasoVista() {
        return level().isClientSide() ? pasoCliente : paso();
    }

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
        b.define(SINCRO, 0).define(ENERGIA, AUTONOMIA).define(INTEGRIDAD, 100).define(ARMA, 0).define(ESCUDO, 0)
                .define(BARRERA, 0).define(EMPUNADA, 0)
                .define(IMPACTO, 0).define(GUARDIA, false).define(CARRERA, 0).define(DUELO, -1).define(DUELO_T, 0).define(RIVAL, 0)
                .define(LANZA, 0).define(ALIADA, 0).define(CABLE, false).define(TOMA, BlockPos.ZERO)
                .define(ACCION, 0).define(PASO, 0).define(FIN_X, 0F).define(FIN_Y, 0F).define(FIN_Z, 0F);
    }

    public int cual() {
        return getType() == Contenido.CENTINELA.get() ? 1 : 0;
    }

    public int sincro() { return entityData.get(SINCRO); }
    public int energia() { return entityData.get(ENERGIA); }
    public int integridad() { return entityData.get(INTEGRIDAD); }
    public int esperaArma() { return entityData.get(ARMA); }
    public int esperaEscudo() { return entityData.get(ESCUDO); }
    public int barreraActiva() { return entityData.get(BARRERA); }
    /** Égida: 0 hoja, 1 lanza. El Centinela siempre lleva el rifle. */
    public int empunada() { return entityData.get(EMPUNADA); }
    public int accion() { return entityData.get(ACCION); }
    public int paso() { return entityData.get(PASO); }

    public boolean guardia() { return entityData.get(GUARDIA); }
    public int duelo() { return entityData.get(DUELO); }
    public int tiempoDuelo() { return level().isClientSide() ? Math.max(0, dueloCliente) : entityData.get(DUELO_T); }
    public int rival() { return entityData.get(RIVAL); }

    /** Cuánto está corriendo, de 0 a 1. */
    public float carrera() {
        return level().isClientSide() && impulso > 0 ? impulso : entityData.get(CARRERA) / 100.0F;
    }

    /** El impulso lo calcula el cliente de la piloto, que es quien mueve la unidad. */
    public void corriendo(int decimos) {
        entityData.set(CARRERA, Math.clamp(decimos * 10, 0, 100));
    }

    public void saltar(ServerPlayer j) {
        if (energia() <= 0 || accion() != NADA || duelo() >= 0 || lanzando() > 0 || tickCount < esperaSalto) return;
        entityData.set(GUARDIA, false);
        entityData.set(ENERGIA, Math.max(0, energia() - 200));
        entityData.set(ACCION, SALTO);
        entityData.set(PASO, 0);
        sonar(com.tercerimpacto.Sonidos.CARGA.get(), 5.0F, 1.8F);
    }

    public void rematar() {
        if (accion() != SALTO) return;
        entityData.set(ACCION, REMATE);
        entityData.set(PASO, 0);
    }

    public void cubrirse(boolean si) {
        entityData.set(GUARDIA, si && energia() > 0 && accion() == NADA && duelo() < 0);
    }

    private void sincronizar(int cambio) {
        entityData.set(SINCRO, Math.clamp(sincro() + cambio, 30, 100));
    }

    /** Puños y patada: el tercer golpe seguido es la patada. */
    public void golpear(ServerPlayer j) {
        if (energia() <= 0 || accion() != NADA || duelo() >= 0 || lanzando() > 0) return;
        combo = tickCount - ultimoGolpe < 34 ? (combo + 1) % 3 : 0;
        ultimoGolpe = tickCount;
        entityData.set(GUARDIA, false);
        entityData.set(ACCION, combo == 0 ? PUNO_D : combo == 1 ? PUNO_I : PATADA);
        entityData.set(PASO, 0);
        sonar(SoundEvents.PISTON_EXTEND, 3.0F, combo == 2 ? 0.5F : 0.8F);
    }

    private void pegar(ServerLevel nivel, Vec3 frente, float dano) {
        Vec3 p = position().add(frente.scale(9)).add(0, 14, 0);
        var zona = new net.minecraft.world.phys.AABB(p, p).inflate(8, 16, 8);
        // Con carrera encima el golpe se vuelve una embestida.
        float total = fuerza(dano) * (1 + carrera());
        boolean acerto = false;
        for (Entity e : nivel.getEntities(this, zona, this::blanco)) {
            acerto = true;
            if (e instanceof com.tercerimpacto.enemigo.Jefe jefe && jefe.atacando() && intentarDuelo(jefe, true)) return;
            e.hurtServer(nivel, nivel.damageSources().mobAttack(this), total);
            chispa(nivel, ParticleTypes.EXPLOSION, e.position().add(0, 14, 0), 6, 3);
        }
        if (acerto) {
            sincronizar(1);
            sonar(SoundEvents.ANVIL_LAND, 3.0F, 0.5F);
        }
    }

    // ===== Duelo de poderes =====

    /** Si la habilidad de un Ángel choca con un golpe, la guardia o el campo, se decide a fuerza. */
    public boolean intentarDuelo(com.tercerimpacto.enemigo.Jefe jefe, boolean chocando) {
        if (duelo() >= 0) return true;
        if (!(getFirstPassenger() instanceof ServerPlayer j) || energia() <= 0 || tickCount < esperaDuelo || !chocando) return false;
        entityData.set(ACCION, NADA);
        entityData.set(GUARDIA, false);
        entityData.set(RIVAL, jefe.getId());
        entityData.set(DUELO_T, 0);
        barraDuelo = 50;
        entityData.set(DUELO, 50);
        jefe.enDuelo(true);
        j.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, jefe.getBoundingBox().getCenter());
        sonar(com.tercerimpacto.Sonidos.CAMPO.get(), 8.0F, 0.6F);
        sonar(com.tercerimpacto.Sonidos.CARGA.get(), 8.0F, 1.3F);
        return true;
    }

    /** ¿Está haciendo algo con lo que chocar? */
    public boolean resistiendo() {
        return guardia() || barreraActiva() > 0 || accion() != NADA;
    }

    /** Cada pulsación empuja; la que cae justo cuando el aro se cierra empuja el triple. */
    public void pulso() {
        if (duelo() < 0 || tickCount - ultimoPulso < 2) return;
        ultimoPulso = tickCount;
        int t = entityData.get(DUELO_T), fase = t % 20;
        float fuerzaPulso = 2.2F * (0.6F + sincro() / 125.0F);
        if ((fase >= 15 || fase <= 3) && pulsoPerfecto != (t + 5) / 20) {
            pulsoPerfecto = (t + 5) / 20;
            fuerzaPulso *= 3;
            sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 4.0F, 1.8F);
        }
        barraDuelo += fuerzaPulso;
    }

    private void seguirDuelo(ServerLevel nivel) {
        Entity e = nivel.getEntity(rival());
        if (!(e instanceof com.tercerimpacto.enemigo.Jefe jefe) || !jefe.isAlive()
                || !(getFirstPassenger() instanceof ServerPlayer j)) {
            if (e instanceof com.tercerimpacto.enemigo.Jefe otro) otro.enDuelo(false);
            entityData.set(DUELO, -1);
            return;
        }
        int t = entityData.get(DUELO_T) + 1;
        entityData.set(DUELO_T, t);
        barraDuelo -= 0.45F + jefe.fase() * 0.08F;
        entityData.set(DUELO, Math.clamp(Math.round(barraDuelo), 0, 100));
        Vec3 mio = position().add(frenteCuerpo().scale(10)).add(0, 22, 0);
        Vec3 medio = mio.lerp(jefe.getBoundingBox().getCenter(), Math.clamp(barraDuelo / 100.0, 0.05, 0.95));
        chispa(nivel, ParticleTypes.ELECTRIC_SPARK, medio, 25, 2);
        if (t % 8 == 0) {
            chispa(nivel, ParticleTypes.EXPLOSION, medio, 3, 3);
            sonar(SoundEvents.AMETHYST_BLOCK_BREAK, 6.0F, 0.5F);
        }
        if (barraDuelo >= 100 || barraDuelo <= 0 || t >= DUELO_MAX) terminarDuelo(nivel, j, jefe, barraDuelo > 50);
    }

    private void terminarDuelo(ServerLevel nivel, ServerPlayer j, com.tercerimpacto.enemigo.Jefe jefe, boolean gana) {
        entityData.set(DUELO, -1);
        esperaDuelo = tickCount + 20 * 20;
        jefe.enDuelo(false);
        Vec3 choque = gana ? jefe.getBoundingBox().getCenter() : position().add(0, 18, 0);
        chispa(nivel, ParticleTypes.EXPLOSION_EMITTER, choque, 10, 6);
        sonar(com.tercerimpacto.Sonidos.DISPARO.get(), 10.0F, gana ? 1.2F : 0.6F);
        if (gana) {
            sincronizar(10);
            jefe.invulnerableTime = 0;
            jefe.hurtServer(nivel, nivel.damageSources().mobAttack(this), fuerza(110));
            jefe.invulnerableTime = 0;
            jefe.hurtServer(nivel, nivel.damageSources().mobAttack(this), fuerza(150));
            jefe.aturdir(100);
        } else {
            sincronizar(-10);
            golpeada(j, 60);
        }
        j.displayClientMessage(net.minecraft.network.chat.Component.literal(gana ? "§6§l¡ROMPISTE SU CAMPO!" : "§c§lTe superó."), true);
    }

    // ===== Pisadas =====

    /** El peso se nota en el suelo: polvo siempre, y al correr quedan huellas hundidas. */
    private void pisar(ServerLevel nivel, double lado, double radio, boolean rompe) {
        Vec3 f = frenteCuerpo();
        Vec3 c = position().add(-f.z * lado, 0, f.x * lado);
        var debajo = nivel.getBlockState(BlockPos.containing(c.x, getY() - 1, c.z));
        if (debajo.isAir()) return;
        nivel.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, debajo), true, true,
                c.x, getY() + 0.5, c.z, rompe ? 90 : 25, radio, 0.4, radio, 0.3);
        nivel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, getY() + 0.3, c.z, rompe ? 16 : 5, radio, 0.2, radio, 0.02);
        nivel.playSound(null, BlockPos.containing(c), com.tercerimpacto.Sonidos.PASO.get(), SoundSource.NEUTRAL,
                rompe ? 5.0F : 2.0F, rompe ? 0.8F : 1.0F);
        if (!rompe) return;
        int r = (int) Math.ceil(radio);
        var p = new BlockPos.MutableBlockPos();
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (x * x + z * z > radio * radio + 1) continue;
            p.set(c.x + x, getY() - 1, c.z + z);
            var arriba = nivel.getBlockState(p.above());
            if (!arriba.isAir() && arriba.canBeReplaced() && arriba.getFluidState().isEmpty()) {
                romper(nivel, p.above(), net.minecraft.world.level.block.Blocks.AIR);
            }
            var e = nivel.getBlockState(p);
            if (e.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) || e.is(net.minecraft.world.level.block.Blocks.DIRT)) {
                romper(nivel, p, net.minecraft.world.level.block.Blocks.COARSE_DIRT);
            } else if (e.is(net.minecraft.world.level.block.Blocks.STONE)) {
                romper(nivel, p, net.minecraft.world.level.block.Blocks.COBBLESTONE);
            } else if (e.is(net.minecraft.world.level.block.Blocks.RED_SAND) || e.is(net.minecraft.world.level.block.Blocks.SAND)) {
                romper(nivel, p, net.minecraft.world.level.block.Blocks.GRAVEL);
            }
        }
        for (Entity e : nivel.getEntities(this, new net.minecraft.world.phys.AABB(c, c).inflate(radio + 3, 3, radio + 3), this::blanco)) {
            e.hurtServer(nivel, nivel.damageSources().mobAttack(this), fuerza(12));
        }
    }

    private void andar(ServerLevel nivel) {
        double dx = getX() - antesX, dz = getZ() - antesZ, d = Math.sqrt(dx * dx + dz * dz);
        antesX = getX();
        antesZ = getZ();
        if (d > 8) d = 0;
        int correr = entityData.get(CARRERA);
        if (lanzando() > 0) return;
        // Caída grande: cráter al aterrizar.
        if (!onGround()) {
            caida = Math.max(caida, getY());
        } else if (caida > 0) {
            if (caida - getY() > 8) pisar(nivel, 0, 5, true);
            caida = 0;
        }
        recorrido += d;
        double tranco = correr > 40 ? 13 : 8;
        if (recorrido >= tranco && onGround()) {
            recorrido = 0;
            pie = !pie;
            pisar(nivel, pie ? 4.5 : -4.5, correr > 70 ? 3.5 : 2.5, correr > 30);
        }
    }

    /** Fin del rayo, relativo a la unidad. */
    public Vec3 finRayo() {
        return new Vec3(entityData.get(FIN_X), entityData.get(FIN_Y), entityData.get(FIN_Z));
    }

    /** Boca del rifle con la unidad rodilla en tierra, relativa a la unidad. */
    public static Vec3 boca(float giro) {
        Vec3 f = Vec3.directionFromRotation(0, giro);
        return f.scale(40).add(-f.z * 4.4, 16, f.x * 4.4);
    }

    public void cambiarArma() {
        if (cual() != 0 || accion() != NADA) return;
        entityData.set(EMPUNADA, 1 - empunada());
        level().playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 3.0F, 0.6F);
    }

    public boolean cable() { return entityData.get(CABLE); }
    public BlockPos toma() { return entityData.get(TOMA); }
    public boolean aliada() { return entityData.get(ALIADA) > 0; }

    /** Cuenta regresiva de la catapulta que ve este lado. */
    public int lanzando() {
        return level().isClientSide() ? lanzaCliente : entityData.get(LANZA);
    }

    /** Arranca la secuencia: tres segundos en la jaula y la catapulta. */
    public void lanzar() {
        entityData.set(LANZA, CUENTA);
        cortado = false;
        sonar(com.tercerimpacto.Sonidos.CATAPULTA.get(), 6.0F, 1.0F);
    }

    /** La otra unidad pelea sola contra ese blanco; con null vuelve a su puesto. */
    public void aliada(Entity blanco) {
        objetivo = blanco == null ? null : blanco.getUUID();
        entityData.set(ALIADA, blanco == null ? 0 : 1);
        entityData.set(ACCION, NADA);
        if (blanco != null) {
            entityData.set(SINCRO, 60);
            entityData.set(ENERGIA, AUTONOMIA);
        }
    }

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
        if (energia() <= 0 || accion() == POSITRON || accion() >= SALTO || vuelo >= 0 || lanzando() > 0 || duelo() >= 0) return Vec3.ZERO;
        float adelante = piloto.zza;
        return new Vec3(piloto.xxa * 0.5F, 0, adelante < 0 ? adelante * 0.4F : adelante);
    }

    @Override
    protected void tickRidden(Player piloto, Vec3 entrada) {
        super.tickRidden(piloto, entrada);
        if (energia() <= 0) return;
        // La unidad la mueve el cliente de la piloto: ahí se aplica el impulso de la catapulta.
        if (level().isClientSide() && lanzando() == 1) setDeltaMovement(0, 2.6, 0);
        float giro = piloto.getYRot();
        if (level().isClientSide()) {
            // La carrera se gana de a poco (antes con más sincronía) y se pierde al frenar, girar o chocar.
            boolean corre = pideCorrer && piloto.zza > 0 && !guardia() && duelo() < 0 && lanzando() == 0;
            impulso = Math.clamp(impulso + (corre ? 0.008F + sincro() / 12000.0F : -0.06F), 0, 1);
            impulso = Math.max(0, impulso - Math.abs(net.minecraft.util.Mth.wrapDegrees(giro - giroAntes)) / 500.0F);
            if (horizontalCollision) impulso *= 0.93F;
            giroAntes = giro;
            if (vuelo >= 0) volar(giro);
        }
        setRot(giro, piloto.getXRot() * 0.3F);
        yRotO = yBodyRot = yHeadRot = giro;
    }

    /** Agacharse, despegar, planear rápido hacia donde se mira y caer en picada. */
    private void volar(float giro) {
        vuelo++;
        Vec3 d = Vec3.directionFromRotation(0, giro);
        double dy = getDeltaMovement().y;
        if (vuelo <= 8) {
            setDeltaMovement(0, Math.min(dy, 0), 0);
        } else if (vuelo == 9) {
            setDeltaMovement(d.x * 1.6, 1.8, d.z * 1.6);
        } else if (!picado && vuelo < 42) {
            setDeltaMovement(d.x * 2.3, Math.max(dy, -0.2), d.z * 2.3);
        } else {
            picado = true;
            setDeltaMovement(d.x * 1.3, -2.6, d.z * 1.3);
        }
        if ((vuelo > 14 && onGround()) || vuelo > 110) {
            vuelo = -1;
            picado = false;
            aterrizo = true;
            setDeltaMovement(0, 0, 0);
        }
    }

    @Override
    protected float getRiddenSpeed(Player piloto) {
        float base = (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (0.6F + sincro() / 200.0F);
        if (guardia()) return base * 0.35F;
        return base * (1 + impulso * impulso * 1.8F);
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
        if (level().isClientSide()) {
            if (accion() != accionCliente) {
                accionCliente = accion();
                pasoCliente = paso();
            } else if (accionCliente != NADA) {
                pasoCliente++;
            }
            despiertaAntes = despierta;
            zancadaAntes = zancada;
            double paso = Math.hypot(getX() - xo, getZ() - zo);
            if (paso > 0.05) zancada += 0.16F + Math.min(1, (float) paso / 2) * 0.2F;
            if (duelo() < 0) dueloCliente = -1;
            else if (dueloCliente < 0 || Math.abs(dueloCliente - entityData.get(DUELO_T)) > 4) dueloCliente = entityData.get(DUELO_T);
            else dueloCliente++;
            if (getControllingPassenger() == null) {
                impulso = 0;
                vuelo = -1;
                picado = false;
            }
            guardiaAntes = guardiaK;
            guardiaK = Math.clamp(guardiaK + (guardia() ? 0.22F : -0.18F), 0, 1);
            if (entityData.get(IMPACTO) != impactoVisto) {
                impactoVisto = entityData.get(IMPACTO);
                impactoCliente = 10;
            } else if (impactoCliente > 0) {
                impactoCliente--;
            }
            despierta = isVehicle() || aliada() ? Math.min(40, despierta + 1) : Math.max(0, despierta - 2);
            int cuenta = entityData.get(LANZA);
            if (cuenta > 0 && lanzaVista == 0) lanzaCliente = cuenta;
            else if (lanzaCliente > 0) lanzaCliente--;
            lanzaVista = cuenta;
        }
        if (!(level() instanceof ServerLevel nivel)) return;
        if (esperaArma() > 0) entityData.set(ARMA, esperaArma() - 1);
        if (esperaEscudo() > 0) entityData.set(ESCUDO, esperaEscudo() - 1);
        if (accion() != NADA) actuar(nivel);
        if (duelo() >= 0) seguirDuelo(nivel);
        int cuenta = entityData.get(LANZA);
        if (cuenta > 0) {
            entityData.set(LANZA, cuenta - 1);
            if (cuenta % 20 == 0) sonar(SoundEvents.NOTE_BLOCK_BIT.value(), 6.0F, 0.8F);
            if (cuenta == 1) {
                sonar(SoundEvents.GENERIC_EXPLODE.value(), 6.0F, 1.4F);
                sonar(com.tercerimpacto.Sonidos.DISPARO.get(), 4.0F, 1.6F);
                chispa(nivel, ParticleTypes.CAMPFIRE_COSY_SMOKE, position().add(0, 1, 0), 150, 6);
                chispa(nivel, ParticleTypes.FLAME, position().add(0, 1, 0), 80, 4);
            }
        }
        if (aliada()) {
            pelear(nivel);
            return;
        }
        if (barreraActiva() > 0) {
            entityData.set(BARRERA, barreraActiva() - 1);
            dibujarBarrera(nivel, DURA - barreraActiva());
        }
        BlockPos casa = BlockPos.of(puesto);
        if (getFirstPassenger() instanceof ServerPlayer j) {
            // El cable umbilical alimenta mientras esté entero y la unidad no se aleje demasiado.
            if (cortado && puesto != 0 && casa.distSqr(blockPosition()) < 8 * 8) {
                cortado = false;
                j.displayClientMessage(net.minecraft.network.chat.Component.literal("§aCable umbilical reconectado."), true);
            }
            boolean cable = puesto != 0 && !cortado && casa.distSqr(blockPosition()) < 64 * 64;
            if (cable != cable()) {
                entityData.set(CABLE, cable);
                if (!cable) sonar(SoundEvents.CHAIN_BREAK, 6.0F, 0.5F);
            }
            entityData.set(TOMA, casa);
            entityData.set(ENERGIA, cable ? Math.min(AUTONOMIA, energia() + 20) : Math.max(0, energia() - 1));
            andar(nivel);
        } else {
            if (guardia()) entityData.set(GUARDIA, false);
            corriendo(0);
            if (cable()) entityData.set(CABLE, false);
            if (puesto != 0 && tickCount % 40 == 0 && casa.distSqr(blockPosition()) > 4) {
                entityData.set(ACCION, NADA);
                snapTo(casa.getX() + 0.5, casa.getY(), casa.getZ() + 0.5, 180, 0);
                setDeltaMovement(Vec3.ZERO);
            }
        }
    }

    /** Sola: se acerca al blanco, lo encara y ataca a su ritmo. Pega menos que Akari. */
    private void pelear(ServerLevel nivel) {
        Entity e = objetivo == null ? null : nivel.getEntity(objetivo);
        if (!(e instanceof LivingEntity v) || !v.isAlive()) {
            aliada(null);
            return;
        }
        Vec3 hacia = e.position().subtract(position()).multiply(1, 0, 1);
        float giro = (float) Math.toDegrees(Math.atan2(-hacia.x, hacia.z));
        setRot(giro, 0);
        yBodyRot = yHeadRot = giro;
        double alcance = e.getBbWidth() / 2 + (cual() == 1 ? 70 : 12);
        if (hacia.length() > alcance && accion() != POSITRON) {
            Vec3 paso = hacia.normalize().scale(0.3);
            move(net.minecraft.world.entity.MoverType.SELF, new Vec3(paso.x, -0.9, paso.z));
        } else if (accion() == NADA && esperaArma() == 0 && hacia.length() <= alcance + 4) {
            int cual = cual() == 1 ? POSITRON : empunada() == 0 ? TAJO : ESTOCADA;
            entityData.set(ACCION, cual);
            entityData.set(PASO, 0);
            entityData.set(ARMA, cual == POSITRON ? 300 : 70);
            surcado = 0;
        }
    }

    private boolean blanco(Entity e) {
        return e != this && e instanceof LivingEntity v && v.isAlive() && (v instanceof Enemy || v instanceof Enemigo);
    }

    private float fuerza(float base) {
        return base * (0.5F + sincro() / 100.0F) * (aliada() ? 0.35F : 1);
    }

    public static final int ALCANCE = 220;

    /** El Ángel que está cerca de la mira, o null. Lo usan el disparo y la cabina para coincidir. */
    public static LivingEntity fijado(Vec3 ojo, Vec3 mira, Iterable<? extends Entity> entidades) {
        LivingEntity mejor = null;
        double error = Double.MAX_VALUE;
        for (Entity e : entidades) {
            if (!(e instanceof LivingEntity v) || !v.isAlive() || !(v instanceof Enemy || v instanceof Enemigo)) continue;
            Vec3 hacia = v.getBoundingBox().getCenter().subtract(ojo);
            double d = hacia.length();
            if (d > ALCANCE || d < 1) continue;
            double angulo = Math.acos(Math.clamp(hacia.scale(1 / d).dot(mira), -1, 1));
            // Cuanto más grande se ve, más margen; siempre al menos unos nueve grados.
            double margen = Math.atan(Math.max(v.getBbWidth(), v.getBbHeight()) / 2 / d) + 0.16;
            if (angulo < margen && angulo / margen < error) {
                error = angulo / margen;
                mejor = v;
            }
        }
        return mejor;
    }

    /** Adónde va el rayo: al Ángel fijado y, si no hay, al punto que marca la mira. */
    private Vec3 puntoApuntado(ServerLevel nivel, ServerPlayer j) {
        Vec3 ojo = j.getEyePosition(), mira = j.getLookAngle();
        LivingEntity v = fijado(ojo, mira, nivel.getEntities(this, new net.minecraft.world.phys.AABB(ojo, ojo).inflate(ALCANCE),
                this::blanco));
        if (v != null) return v.getBoundingBox().getCenter();
        var choque = nivel.clip(new net.minecraft.world.level.ClipContext(ojo, ojo.add(mira.scale(ALCANCE)),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        // Muy cerca el rayo saldría torcido hacia atrás: nunca apunta antes de la boca del rifle.
        double d = Math.max(60, choque.getLocation().distanceTo(ojo));
        return ojo.add(mira.scale(d));
    }

    /** El golpe del rayo es inmediato: alcanza lo que cruza el haz o la línea de la mira. */
    private void impactar(ServerLevel nivel, Vec3 boca, Vec3 fin, Vec3 ojo) {
        var zona = new net.minecraft.world.phys.AABB(position(), position()).inflate(ALCANCE + 40);
        for (Entity e : nivel.getEntities(this, zona, this::blanco)) {
            var caja = e.getBoundingBox().inflate(4);
            boolean cruza = caja.contains(boca) || caja.clip(boca, fin).isPresent()
                    || ojo != null && caja.clip(ojo, fin).isPresent();
            if (cruza) {
                e.hurtServer(nivel, nivel.damageSources().mobAttack(this), fuerza(160));
                chispa(nivel, ParticleTypes.EXPLOSION_EMITTER, e.getBoundingBox().getCenter(), 3, 3);
            }
        }
    }

    /** Empieza el movimiento; el daño llega en el momento del impacto. */
    public void atacar(ServerPlayer j) {
        if (energia() <= 0 || esperaArma() > 0 || accion() != NADA || duelo() >= 0 || !(level() instanceof ServerLevel)) return;
        entityData.set(GUARDIA, false);
        int cual = cual() == 1 ? POSITRON : empunada() == 0 ? TAJO : ESTOCADA;
        entityData.set(ACCION, cual);
        entityData.set(PASO, 0);
        entityData.set(ARMA, cual == TAJO ? 30 : cual == ESTOCADA ? 40 : 200);
        if (cual == POSITRON) {
            surcado = 0;
            sonar(com.tercerimpacto.Sonidos.CARGA.get(), 6.0F, 1.0F);
        } else {
            sonar(SoundEvents.PISTON_EXTEND, 3.0F, 0.5F);
        }
    }

    private void sonar(net.minecraft.sounds.SoundEvent s, float volumen, float tono) {
        level().playSound(null, blockPosition(), s, SoundSource.PLAYERS, volumen, tono);
    }

    private void actuar(ServerLevel nivel) {
        int t = paso() + 1, cual = accion();
        entityData.set(PASO, t);
        Vec3 frente = Vec3.directionFromRotation(0, getYRot());
        Vec3 lado = new Vec3(-frente.z, 0, frente.x);
        int fin = 30;
        if (cual == SALTO) {
            fin = 120;
            if (t == 9) {
                sonar(com.tercerimpacto.Sonidos.DISPARO.get(), 6.0F, 1.5F);
                pisar(nivel, 0, 5, true);
            }
            if (t >= 8) {
                Vec3 atras = position().add(frente.scale(-4)).add(0, 20, 0);
                nivel.sendParticles(ParticleTypes.FLAME, true, true, atras.x, atras.y, atras.z, 14, 1.5, 1.5, 1.5, 0.08);
                nivel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, true, atras.x, atras.y - 2, atras.z, 3, 1, 1, 1, 0.02);
                if (t % 10 == 0) sonar(SoundEvents.FIREWORK_ROCKET_LAUNCH, 5.0F, 0.5F);
            }
        } else if (cual == REMATE) {
            fin = 24;
            if (t == 3) {
                esperaSalto = tickCount + 60;
                pisar(nivel, 0, 6, true);
                Vec3 punto = position().add(frente.scale(8));
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12;
                    chispa(nivel, ParticleTypes.EXPLOSION, punto.add(Math.cos(a) * 12, 1, Math.sin(a) * 12), 1, 0);
                }
                chispa(nivel, ParticleTypes.EXPLOSION_EMITTER, punto.add(0, 3, 0), 4, 4);
                sonar(SoundEvents.GENERIC_EXPLODE.value(), 8.0F, 0.6F);
                for (Entity e : nivel.getEntities(this, new net.minecraft.world.phys.AABB(punto, punto).inflate(14, 24, 14), this::blanco)) {
                    if (e instanceof com.tercerimpacto.enemigo.Jefe jefe && jefe.atacando() && intentarDuelo(jefe, true)) return;
                    e.hurtServer(nivel, nivel.damageSources().mobAttack(this), fuerza(75));
                    sincronizar(2);
                }
            }
        } else if (cual == PUNO_D || cual == PUNO_I) {
            fin = 13;
            if (t == 6) pegar(nivel, frente, 22);
        } else if (cual == PATADA) {
            fin = 24;
            if (t == 11) pegar(nivel, frente, 48);
        } else if (cual == TAJO) {
            fin = 26;
            if (t == 11) sonar(SoundEvents.PLAYER_ATTACK_SWEEP, 6.0F, 0.4F);
            if (t >= 11 && t <= 15) {
                // La estela baja en diagonal, de arriba a la derecha hacia abajo a la izquierda.
                double k = (t - 11) / 4.0, a = 1.3 - 2.6 * k;
                for (double r = 9; r <= 18; r += 1.5) {
                    Vec3 p = position().add(frente.scale(Math.cos(a) * r)).add(lado.scale(Math.sin(a) * r)).add(0, 30 - k * 24, 0);
                    chispa(nivel, ParticleTypes.END_ROD, p, 3, 0.3);
                    if (r > 16) chispa(nivel, ParticleTypes.SWEEP_ATTACK, p, 1, 0);
                }
            }
            if (t == 13) {
                for (Entity e : nivel.getEntities(this, getBoundingBox().inflate(16, 4, 16), this::blanco)) {
                    if (e.position().subtract(position()).multiply(1, 0, 1).normalize().dot(frente) > 0.2) {
                        e.hurtServer(nivel, nivel.damageSources().mobAttack(this), fuerza(34));
                    }
                }
                chispa(nivel, ParticleTypes.EXPLOSION, position().add(frente.scale(14)).add(0, 4, 0), 8, 3);
                sonar(SoundEvents.ANVIL_LAND, 3.0F, 0.5F);
            }
        } else if (cual == ESTOCADA) {
            fin = 32;
            if (t == 14) {
                var tocados = new java.util.HashSet<Entity>();
                for (int d = 6; d <= 40; d += 2) {
                    Vec3 p = position().add(frente.scale(d)).add(0, 8, 0);
                    tocados.addAll(nivel.getEntities(this, new net.minecraft.world.phys.AABB(p, p).inflate(3, 10, 3), this::blanco));
                    chispa(nivel, ParticleTypes.CRIT, p.add(0, 8, 0), 8, 0.5);
                    if (d % 8 == 0) chispa(nivel, ParticleTypes.EXPLOSION, p.add(0, 8, 0), 1, 0);
                }
                tocados.forEach(e -> e.hurtServer(nivel, nivel.damageSources().mobAttack(this), fuerza(60)));
                sonar(SoundEvents.TRIDENT_THROW.value(), 6.0F, 0.5F);
            }
        } else {
            fin = CARGA + FUEGO + 20;
            ServerPlayer j = getFirstPassenger() instanceof ServerPlayer p ? p : null;
            Entity marcado = aliada() && objetivo != null ? nivel.getEntity(objetivo) : null;
            if (j == null && marcado == null) {
                entityData.set(ACCION, NADA);
                return;
            }
            Vec3 desde = position().add(boca(getYRot()));
            if (t <= CARGA) {
                // La puntería sigue a la piloto hasta el disparo.
                Vec3 punto = j != null ? puntoApuntado(nivel, j) : marcado.getBoundingBox().getCenter();
                Vec3 hasta = desde.add(punto.subtract(desde).normalize().scale(ALCANCE)).subtract(position());
                entityData.set(FIN_X, (float) hasta.x);
                entityData.set(FIN_Y, (float) hasta.y);
                entityData.set(FIN_Z, (float) hasta.z);
                for (int i = 0; i < 10; i++) {
                    Vec3 v = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5)
                            .normalize().scale(10 * (1 - t / (double) CARGA) + 1);
                    chispa(nivel, ParticleTypes.ELECTRIC_SPARK, desde.add(v), 1, 0);
                }
                if (t % 9 == 0) sonar(SoundEvents.AMETHYST_BLOCK_RESONATE, 6.0F, 0.5F + t / 30.0F);
            } else if (t <= CARGA + FUEGO) {
                if (t == CARGA + 1) {
                    sonar(com.tercerimpacto.Sonidos.DISPARO.get(), 10.0F, 1.0F);
                    chispa(nivel, ParticleTypes.EXPLOSION_EMITTER, desde, 3, 3);
                    chispa(nivel, ParticleTypes.CAMPFIRE_COSY_SMOKE, position().add(0, 1, 0), 120, 8);
                }
                if (t == CARGA + 1) impactar(nivel, desde, position().add(finRayo()), j == null ? null : j.getEyePosition());
                if (marcado == null) perforar(nivel, desde, position().add(finRayo()), Math.min(ALCANCE, (t - CARGA) * 6));
            }
        }
        if (t >= fin && accion() == cual) entityData.set(ACCION, NADA);
    }

    /** El rayo avanza por tramos: abre un túnel y quema un surco en el suelo. */
    private void perforar(ServerLevel nivel, Vec3 desde, Vec3 hasta, int alcance) {
        Vec3 dir = hasta.subtract(desde).normalize();
        Vec3 lado = new Vec3(-dir.z, 0, dir.x).normalize();
        var p = new BlockPos.MutableBlockPos();
        for (; surcado < alcance; surcado++) {
            Vec3 c = desde.add(dir.scale(surcado));
            if (!nivel.isLoaded(BlockPos.containing(c))) continue;
            for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) {
                if (x * x + y * y + z * z <= 9) romper(nivel, p.set(c.x + x, c.y + y, c.z + z), net.minecraft.world.level.block.Blocks.AIR);
            }
            // Surco: en el suelo que quede debajo del rayo.
            int suelo = nivel.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (int) Math.floor(c.x), (int) Math.floor(c.z));
            if (suelo < c.y && c.y - suelo < 45) {
                for (int w = -3; w <= 3; w++) {
                    int hondo = 3 - Math.abs(w) / 2 - (Math.abs(w) == 3 ? 1 : 0);
                    double x = c.x + lado.x * w, z = c.z + lado.z * w;
                    for (int y = 0; y < hondo; y++) romper(nivel, p.set(x, suelo - 1 - y, z), net.minecraft.world.level.block.Blocks.AIR);
                    p.set(x, suelo - 1 - hondo, z);
                    if (!nivel.getBlockState(p).isAir()) romper(nivel, p, Math.abs(w) < 2 ? net.minecraft.world.level.block.Blocks.MAGMA_BLOCK
                            : net.minecraft.world.level.block.Blocks.BLACKSTONE);
                }
                if (surcado % 5 == 0) chispa(nivel, ParticleTypes.LARGE_SMOKE, new Vec3(c.x, suelo, c.z), 12, 2);
            }
            if (surcado % 24 == 0) chispa(nivel, ParticleTypes.EXPLOSION, c, 3, 2);
        }
    }

    /** Respeta la aldea, los cofres y máquinas, y lo irrompible. */
    private static void romper(ServerLevel nivel, BlockPos p, net.minecraft.world.level.block.Block por) {
        var e = nivel.getBlockState(p);
        if (e.isAir() || e.hasBlockEntity() || e.getDestroySpeed(nivel, p) < 0
                || com.tercerimpacto.mundo.Sitio.dentro(nivel, p)) return;
        nivel.setBlock(p, por.defaultBlockState(), 2);
    }

    private static <T extends net.minecraft.core.particles.ParticleOptions> void chispa(ServerLevel nivel, T tipo, Vec3 p,
            int cuantas, double abre) {
        nivel.sendParticles(tipo, true, true, p.x, p.y, p.z, cuantas, abre, abre, abre, 0.0);
    }

    // ===== Campo A.T. =====

    /** Despliega el campo delante de la unidad. */
    public void desplegar() {
        entityData.set(BARRERA, DURA);
        level().playSound(null, blockPosition(), com.tercerimpacto.Sonidos.CAMPO.get(), SoundSource.PLAYERS, 4.0F, 1.0F);
        level().playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 4.0F, 0.5F);
    }

    public void barrera(ServerPlayer j) {
        if (energia() <= 0 || esperaEscudo() > 0 || !(level() instanceof ServerLevel)) return;
        entityData.set(ESCUDO, 20 * 30);
        entityData.set(ENERGIA, Math.max(0, energia() - 20 * 20));
        desplegar();
    }

    private Vec3 frenteCuerpo() {
        return Vec3.directionFromRotation(0, yBodyRot);
    }

    /** Un punto del plano del campo: x a lo ancho, y a lo alto, hondo hacia adelante. */
    private Vec3 enCampo(double x, double y, double hondo) {
        Vec3 f = frenteCuerpo();
        return position().add(f.scale(13 + hondo)).add(-f.z * x, 18 + y, f.x * x);
    }

    private void octagono(ServerLevel nivel, double radio, double giro, int color, float grosor, double cx, double cy) {
        var polvo = new net.minecraft.core.particles.DustParticleOptions(color, grosor);
        for (int l = 0; l < 8; l++) {
            double a = giro + l * Math.PI / 4, b = a + Math.PI / 4;
            int pasos = Math.max(2, (int) (radio * 0.9));
            for (int i = 0; i < pasos; i++) {
                double t = (double) i / pasos;
                chispa(nivel, polvo, enCampo(cx + radio * (Math.cos(a) * (1 - t) + Math.cos(b) * t),
                        cy + radio * (Math.sin(a) * (1 - t) + Math.sin(b) * t), 0), 1, 0);
            }
        }
    }

    /** Aparece anillo por anillo, late girando y al final se rompe. */
    private void dibujarBarrera(ServerLevel nivel, int t) {
        if (t % 3 != 0) return;
        if (t >= DURA - 3) {
            for (int i = 0; i < 90; i++) {
                double a = i * Math.PI / 45, r = 4 + random.nextDouble() * 12;
                chispa(nivel, ParticleTypes.END_ROD, enCampo(Math.cos(a) * r, Math.sin(a) * r, random.nextDouble() * 3), 1, 0.3);
            }
            nivel.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.0F, 0.6F);
            return;
        }
        int[] colores = {0xFFF2C0, 0xFFC24A, 0xFF8A1E, 0xE8551A};
        double latido = Math.sin(t * 0.25) * 0.5;
        for (int anillo = 0; anillo < 4; anillo++) {
            double crece = Math.clamp((t - anillo * 5) / 12.0, 0, 1);
            if (crece <= 0) continue;
            double radio = (3.5 + anillo * 3.6) * crece + latido;
            octagono(nivel, radio, Math.PI / 8 + (anillo % 2 == 0 ? 1 : -1) * t * 0.006, colores[anillo], anillo == 3 ? 3.0F : 2.0F, 0, 0);
        }
        // Una onda recorre el campo de adentro hacia afuera.
        if (t > 30) octagono(nivel, (t % 30) * 0.5 + 1, Math.PI / 8, 0xFFFFFF, 1.2F, 0, 0);
    }

    /** ¿El campo frena este golpe? Solo cubre el frente. */
    private boolean frena(Entity origen) {
        if (barreraActiva() <= 0 || origen == null || !(level() instanceof ServerLevel nivel)) return false;
        Vec3 hacia = origen.position().subtract(position()).multiply(1, 0, 1).normalize();
        if (hacia.dot(frenteCuerpo()) < 0.2) return false;
        double x = random.nextDouble() * 10 - 5, y = random.nextDouble() * 10 - 5;
        for (double r = 1; r <= 4; r += 1.5) octagono(nivel, r, Math.PI / 8, 0xFFFFFF, 2.5F, x, y);
        chispa(nivel, ParticleTypes.ELECTRIC_SPARK, enCampo(x, y, 0.5), 40, 1.5);
        nivel.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 4.0F, 0.5F);
        return true;
    }

    private void cortar(ServerPlayer piloto, Entity quien) {
        if (quien == null || !cable()) return;
        Vec3 hacia = quien.position().subtract(position()).multiply(1, 0, 1).normalize();
        if (hacia.dot(frenteCuerpo()) > -0.2) return;
        cortado = true;
        piloto.displayClientMessage(net.minecraft.network.chat.Component.literal("§c§lCABLE UMBILICAL CORTADO · volvé a tu puesto para reconectar"), false);
    }

    /** La guardia solo cubre de frente y aguanta más cuanta más sincronía hay. */
    private float cubierto(Entity origen, float cantidad) {
        if (!guardia() || origen == null) return cantidad;
        Vec3 hacia = origen.position().subtract(position()).multiply(1, 0, 1).normalize();
        if (hacia.dot(frenteCuerpo()) < 0) return cantidad;
        sonar(SoundEvents.SHIELD_BLOCK.value(), 5.0F, 0.5F);
        entityData.set(IMPACTO, entityData.get(IMPACTO) + 1);
        if (level() instanceof ServerLevel nivel) {
            Vec3 c = position().add(frenteCuerpo().scale(7)).add(0, 22, 0), lado = new Vec3(-frenteCuerpo().z, 0, frenteCuerpo().x);
            for (int i = 0; i < 36; i++) {
                double a = i * Math.PI / 18;
                Vec3 q = c.add(lado.scale(Math.cos(a) * 7)).add(0, Math.sin(a) * 7, 0);
                nivel.sendParticles(ParticleTypes.ELECTRIC_SPARK, true, true, q.x, q.y, q.z, 2, 0.2, 0.2, 0.2, 0.1);
            }
        }
        sincronizar(1);
        return cantidad * (0.55F - sincro() / 250.0F);
    }

    private void recibir(ServerPlayer j, Entity origen, float cantidad) {
        if (duelo() >= 0 || frena(origen)) return;
        cortar(j, origen);
        float queda = cubierto(origen, cantidad);
        if (queda == cantidad) sincronizar(-2);
        golpeada(j, queda);
    }

    private void golpeada(ServerPlayer piloto, float cantidad) {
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
            recibir(j, fuente.getEntity(), cantidad);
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
                u.recibir(j, e.getSource().getEntity(), e.getAmount());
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
