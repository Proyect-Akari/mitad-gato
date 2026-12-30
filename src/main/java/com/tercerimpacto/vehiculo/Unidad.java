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
        if (energia() <= 0 || accion() == POSITRON || lanzando() > 0) return Vec3.ZERO;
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
        if (level().isClientSide()) {
            if (accion() != accionCliente) {
                accionCliente = accion();
                pasoCliente = paso();
            } else if (accionCliente != NADA) {
                pasoCliente++;
            }
            despiertaAntes = despierta;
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
            if (tickCount % 12 == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.001) {
                nivel.playSound(null, blockPosition(), com.tercerimpacto.Sonidos.PASO.get(), SoundSource.NEUTRAL, 2.0F, 1.0F);
                nivel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.3, getZ(), 8, 2, 0.2, 2, 0.01);
            }
        } else {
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
        if (energia() <= 0 || esperaArma() > 0 || accion() != NADA || !(level() instanceof ServerLevel)) return;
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
        if (cual == TAJO) {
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
        if (t >= fin) entityData.set(ACCION, NADA);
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
            if (!frena(fuente.getEntity())) {
                cortar(j, fuente.getEntity());
                golpeada(j, cantidad);
            }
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
                if (!u.frena(e.getSource().getEntity())) {
                    u.cortar(j, e.getSource().getEntity());
                    u.golpeada(j, e.getAmount());
                }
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
