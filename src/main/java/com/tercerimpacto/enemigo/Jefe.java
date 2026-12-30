package com.tercerimpacto.enemigo;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.tercerimpacto.mundo.Sitio;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.vehiculo.Unidad;

/**
 * Jefes gigantes: caminan sobre el terreno sin romperlo, avisan cada ataque (pisotón, rayo o lluvia) y se
 * vuelven más rápidos al perder vida.
 */
public class Jefe extends Enemigo {
    public static final int PISOTON = 1, RAYO = 2, LLUVIA = 3, AVISO = 50;
    // 4 y 5 quedan para las poses de aturdido y de duelo.
    public static final int EMBESTIDA = 6, ANDANADA = 7, BARRIDO = 8, GARRA = 9;
    private static final class Orbe {
        Vec3 p, v;
        int vida = 90;
        Orbe(Vec3 p, Vec3 v) { this.p = p; this.v = v; }
    }
    private final List<Orbe> orbes = new ArrayList<>();
    private final java.util.Set<Integer> alcanzados = new java.util.HashSet<>();
    private Vec3 rumbo = Vec3.ZERO;
    private int ultimo;
    private final ServerBossEvent barra;
    private final List<Vec3> marcas = new ArrayList<>();
    private Vec3 apunta = Vec3.ZERO;
    private Vec3 destino;
    private int aturdido;
    private boolean enDuelo;
    private int ataque, reloj, espera = 80, fase = 1;

    public Jefe(EntityType<? extends Monster> tipo, Level nivel) {
        super(tipo, nivel);
        noPhysics = true;
        setNoGravity(true);
        setPersistenceRequired();
        xpReward = 500;
        barra = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_20);
    }

    public static AttributeSupplier.Builder atributos(double vida, double escala) {
        return base(vida, 0.2, 20).add(Attributes.SCALE, escala).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 160);
    }

    private boolean flota() {
        return getType() == Enemigos.OFANIM.get();
    }

    public boolean atacando() {
        return ataque != 0;
    }

    public int fase() {
        return fase;
    }

    public void enDuelo(boolean si) {
        enDuelo = si;
        orbes.clear();
        ataque = 0;
        espera = 90;
        carga(si ? 501 : 0);
    }

    public void aturdir(int ticks) {
        orbes.clear();
        aturdido = ticks;
        ataque = 0;
        carga(401);
    }

    /** Durante una operación avanza hacia ahí salvo que alguien se le ponga cerca. */
    public void marchar(Vec3 adonde) {
        destino = adonde;
    }

    @Override
    protected float campoMaximo() {
        return getType() == Enemigos.OFANIM.get() ? 400 : getType() == Enemigos.BEHEMOT.get() ? 350 : 300;
    }

    @Override
    protected void registerGoals() { }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;
    }

    private Entity presa(ServerLevel nivel) {
        ServerPlayer cerca = null;
        double mejor = 160 * 160;
        for (ServerPlayer p : nivel.players()) {
            double d = distanceToSqr(p.getX(), getY(), p.getZ());
            if (!p.isSpectator() && p.isAlive() && d < mejor) {
                cerca = p;
                mejor = d;
            }
        }
        return cerca == null ? null : cerca.getVehicle() instanceof Unidad u ? u : cerca;
    }

    private void mirar(Vec3 p) {
        float giro = (float) Math.toDegrees(Math.atan2(-(p.x - getX()), p.z - getZ()));
        float nuevo = net.minecraft.util.Mth.approachDegrees(getYRot(), giro, 3);
        setYRot(nuevo);
        yBodyRot = yHeadRot = nuevo;
    }

    @Override
    protected void customServerAiStep(ServerLevel nivel) {
        barra.setProgress(getHealth() / getMaxHealth());
        barra.setName(Component.empty().append(getDisplayName()).append(campo() > 0 ? " · Campo A.T. " + (int) campo() : " · núcleo expuesto"));
        int ahora = getHealth() > getMaxHealth() / 2 ? 1 : getHealth() > getMaxHealth() / 4 ? 2 : 3;
        if (ahora > fase) {
            fase = ahora;
            sonar(SoundEvents.WARDEN_ROAR, 8.0F, 0.5F);
            nube(nivel, ParticleTypes.EXPLOSION_EMITTER, position().add(0, getBbHeight() / 2, 0), 8, 6);
        }
        // En un duelo empuja clavado en el lugar; aturdido no hace nada.
        if (enDuelo || aturdido > 0) {
            setDeltaMovement(0, 0, 0);
            if (aturdido > 0) {
                if (--aturdido == 0) carga(0);
                else if (aturdido % 8 == 0) nube(nivel, ParticleTypes.CRIT, position().add(0, getBbHeight(), 0), 20, getBbWidth() / 2);
            } else if (nivel.getEntitiesOfClass(Unidad.class, getBoundingBox().inflate(250), u -> u.duelo() >= 0 && u.rival() == getId()).isEmpty()) {
                enDuelo(false);
            }
            return;
        }
        Entity presa = presa(nivel);
        int suelo = Sitio.suelo(nivel, getBlockX(), getBlockZ(), getBlockY() + 12).getY();
        double altura = suelo + (flota() ? 6 + Math.sin(tickCount * 0.03) * 3 : 0);
        Vec3 paso = Vec3.ZERO;
        if (destino != null && ataque == 0 && (presa == null || presa.distanceToSqr(this) > 45 * 45)) {
            mirar(destino);
            Vec3 hacia = destino.subtract(position()).multiply(1, 0, 1);
            if (hacia.length() > 8) paso = hacia.normalize().scale(0.045 + fase * 0.01);
        } else if (presa != null) {
            mirar(presa.position());
            Vec3 hacia = presa.position().subtract(position()).multiply(1, 0, 1);
            if (ataque == 0 && hacia.length() > getBbWidth() / 2 + 10) paso = hacia.normalize().scale(0.1 + fase * 0.03);
        }
        setDeltaMovement(paso.x, Math.clamp((altura - getY()) * 0.15, -0.6, 0.6), paso.z);
        if (!flota() && paso.lengthSqr() > 0 && tickCount % 16 == 0) {
            sonar(SoundEvents.WARDEN_STEP, 8.0F, 0.5F);
            nube(nivel, ParticleTypes.CAMPFIRE_COSY_SMOKE, position().add(0, 0.5, 0), 20, getBbWidth() / 2);
        }
        volarOrbes(nivel, presa);
        if (ataque == 0) {
            if (presa != null && --espera <= 0) empezar(elegir(presa), presa);
        } else {
            avanzar(nivel, presa);
        }
    }

    /** De cerca araña o pisa; de lejos dispara o se le viene encima. Nunca repite el mismo dos veces. */
    private int elegir(Entity presa) {
        double d = Math.sqrt(presa.distanceToSqr(getX(), presa.getY(), getZ()));
        int[] opciones = d < getBbWidth() / 2 + 22
                ? new int[] {GARRA, GARRA, PISOTON, BARRIDO, ANDANADA}
                : new int[] {RAYO, LLUVIA, EMBESTIDA, EMBESTIDA, ANDANADA, BARRIDO};
        int cual;
        do {
            cual = opciones[random.nextInt(opciones.length)];
        } while (cual == ultimo);
        return cual;
    }

    /** Las unidades tienen mucho aguante: contra ellas los golpes pesan más. */
    private void danar(ServerLevel nivel, LivingEntity v, float dano) {
        v.hurtServer(nivel, nivel.damageSources().mobAttack(this), v instanceof Unidad ? dano * 1.5F : dano);
    }

    private void volarOrbes(ServerLevel nivel, Entity presa) {
        for (var it = orbes.iterator(); it.hasNext();) {
            Orbe o = it.next();
            // Persiguen un poco: hay que moverse de verdad, cubrirse o saltar por encima.
            if (presa != null && o.vida > 45) {
                Vec3 hacia = presa.position().add(0, presa.getBbHeight() / 2, 0).subtract(o.p).normalize();
                o.v = o.v.scale(0.9).add(hacia.scale(0.19)).normalize().scale(1.5 + fase * 0.15);
            }
            o.p = o.p.add(o.v);
            nube(nivel, ROJO, o.p, 6, 0.7);
            nube(nivel, ParticleTypes.END_ROD, o.p, 1, 0.2);
            boolean choco = false;
            for (LivingEntity v : nivel.getEntitiesOfClass(LivingEntity.class, new AABB(o.p, o.p).inflate(1.5))) {
                if (v == this || v instanceof Enemigo) continue;
                danar(nivel, v, 10);
                choco = true;
            }
            var pos = net.minecraft.core.BlockPos.containing(o.p);
            if (choco || --o.vida <= 0 || !nivel.getBlockState(pos).getCollisionShape(nivel, pos).isEmpty()) {
                nube(nivel, ParticleTypes.EXPLOSION, o.p, 3, 1);
                sonar(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 1.6F);
                it.remove();
            }
        }
    }

    /** Golpe que alcanza una sola vez por ataque a cada blanco; si una unidad lo resiste, hay duelo. */
    private boolean alcanzar(ServerLevel nivel, LivingEntity v, float dano) {
        if (v == this || v instanceof Enemigo || !alcanzados.add(v.getId())) return false;
        if (v instanceof Unidad u && u.intentarDuelo(this, u.resistiendo())) return true;
        danar(nivel, v, dano);
        return false;
    }

    private void empezar(int cual, Entity presa) {
        ultimo = cual;
        alcanzados.clear();
        ataque = cual;
        reloj = 0;
        apunta = presa.position();
        marcas.clear();
        sonar(SoundEvents.RAVAGER_ROAR, 8.0F, 0.5F);
        if (cual == LLUVIA) {
            for (int i = 0; i < 3 + fase * 2; i++) {
                marcas.add(apunta.add(i == 0 ? 0 : random.nextInt(31) - 15, 0, i == 0 ? 0 : random.nextInt(31) - 15));
            }
        }
    }

    private Vec3 ojo() {
        Vec3 f = Vec3.directionFromRotation(0, yBodyRot);
        return position().add(f.scale(getBbWidth() / 2)).add(0, getBbHeight() * (flota() ? 0.5 : 0.8), 0);
    }

    private void avanzar(ServerLevel nivel, Entity presa) {
        int duracion = AVISO + 30;
        reloj++;
        carga(ataque * 100 + Math.min(99, reloj));
        if (ataque == RAYO) {
            // Apunta mientras carga y se fija un momento antes de disparar.
            if (reloj < AVISO - 12 && presa != null) apunta = presa.position().add(0, presa.getBbHeight() / 2, 0);
            Vec3 desde = ojo(), hasta = apunta;
            if (reloj < AVISO) {
                // Energía que se junta en espiral delante del ojo.
                double r = 9 * (1 - reloj / (double) AVISO) + 1;
                for (int i = 0; i < 4; i++) {
                    double a = reloj * 0.45 + i * Math.PI / 2;
                    nube(nivel, ParticleTypes.ELECTRIC_SPARK, desde.add(Math.cos(a) * r, Math.sin(a * 1.3) * r * 0.5, Math.sin(a) * r), 1, 0);
                }
                nube(nivel, ROJO, desde, 4 + reloj / 6, reloj / 40.0);
            }
            if (reloj < AVISO && reloj % 3 == 0) {
                linea(nivel, ROJO, desde, hasta, 1.5);
                nube(nivel, ParticleTypes.END_ROD, desde, 8, 2);
            }
            if (reloj >= AVISO && reloj < AVISO + 14 && reloj % 2 == 0) {
                linea(nivel, ParticleTypes.END_ROD, desde, hasta, 0.8);
                linea(nivel, ParticleTypes.FLAME, desde, hasta, 1.6);
            }
            if (reloj == AVISO) {
                sonar(SoundEvents.WARDEN_SONIC_BOOM, 8.0F, 0.7F);
                nube(nivel, ParticleTypes.EXPLOSION_EMITTER, hasta, 4, 3);
                herir(nivel, hasta, 7, 24);
            }
        } else if (ataque == PISOTON) {
            duracion = AVISO + 40;
            double alcance = getBbWidth() / 2 + 30;
            if (reloj < AVISO && reloj % 5 == 0) anillo(nivel, ROJO, position(), alcance);
            if (reloj == AVISO) {
                sonar(SoundEvents.GENERIC_EXPLODE.value(), 8.0F, 0.4F);
                sonar(com.tercerimpacto.Sonidos.PASO.get(), 10.0F, 0.6F);
                nube(nivel, ParticleTypes.CAMPFIRE_COSY_SMOKE, position().add(0, 1, 0), 120, getBbWidth());
                nube(nivel, ParticleTypes.EXPLOSION_EMITTER, position().add(0, 1, 0), 6, getBbWidth() / 2);
            }
            if (reloj >= AVISO) {
                double radio = alcance * (reloj - AVISO) / 30.0;
                if (radio <= alcance) {
                    anillo(nivel, ParticleTypes.EXPLOSION, position(), radio);
                    for (LivingEntity v : nivel.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(alcance, 4, alcance))) {
                        double d = Math.sqrt(v.distanceToSqr(getX(), v.getY(), getZ()));
                        if (v != this && !(v instanceof Enemigo) && Math.abs(d - radio) < 2 && v.onGround()) {
                            if (v instanceof Unidad u && u.intentarDuelo(this, u.resistiendo())) return;
                            danar(nivel, v, 16);
                        }
                    }
                }
            }
        } else if (ataque == EMBESTIDA) {
            int aviso = 30;
            duracion = aviso + 45;
            if (reloj < aviso - 8 && presa != null) {
                rumbo = presa.position().subtract(position()).multiply(1, 0, 1).normalize();
                mirar(presa.position());
            }
            if (reloj < aviso && reloj % 4 == 0) {
                linea(nivel, ROJO, position().add(0, 1, 0), position().add(rumbo.scale(60)).add(0, 1, 0), 2);
            }
            if (reloj == aviso) sonar(SoundEvents.WARDEN_ROAR, 8.0F, 0.8F);
            if (reloj >= aviso && reloj < aviso + 28) {
                double v = 1.7 + fase * 0.25;
                setDeltaMovement(rumbo.x * v, getDeltaMovement().y, rumbo.z * v);
                nube(nivel, ParticleTypes.CAMPFIRE_COSY_SMOKE, position().add(0, 1, 0), 14, getBbWidth() / 2);
                for (LivingEntity e : nivel.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3, 1, 3))) {
                    if (alcanzar(nivel, e, 22)) return;
                }
            }
        } else if (ataque == ANDANADA) {
            int aviso = 25;
            duracion = aviso + 30;
            if (presa != null) mirar(presa.position());
            if (reloj < aviso) nube(nivel, ROJO, ojo().add(0, 4, 0), 10, 5 - reloj / 6.0);
            if (reloj >= aviso && (reloj - aviso) % 4 == 0 && (reloj - aviso) / 4 < 3 + fase * 2 && presa != null) {
                Vec3 sale = ojo().add(random.nextInt(13) - 6, random.nextInt(8), random.nextInt(13) - 6);
                Vec3 hacia = presa.position().add(0, presa.getBbHeight() / 2, 0).subtract(sale).normalize();
                orbes.add(new Orbe(sale, hacia.scale(1.6)));
                sonar(SoundEvents.BLAZE_SHOOT, 6.0F, 0.5F);
            }
        } else if (ataque == BARRIDO) {
            int aviso = 35, largo = 30;
            duracion = aviso + largo + 15;
            if (reloj < aviso - 10 && presa != null) {
                rumbo = presa.position().subtract(position()).multiply(1, 0, 1).normalize();
                mirar(presa.position());
            }
            double base = Math.atan2(rumbo.z, rumbo.x);
            double alto = position().y + 6;
            Vec3 desde = ojo();
            if (reloj < aviso && reloj % 4 == 0) {
                for (int lado : new int[] {-1, 1}) {
                    double a = base + lado * 0.9;
                    linea(nivel, AMBAR, desde, new Vec3(getX() + Math.cos(a) * 70, alto, getZ() + Math.sin(a) * 70), 2.5);
                }
            }
            if (reloj == aviso) sonar(SoundEvents.WARDEN_SONIC_BOOM, 8.0F, 0.5F);
            if (reloj >= aviso && reloj < aviso + largo) {
                double a = base - 0.9 + 1.8 * (reloj - aviso) / largo;
                Vec3 fin = new Vec3(getX() + Math.cos(a) * 70, alto, getZ() + Math.sin(a) * 70);
                linea(nivel, ParticleTypes.FLAME, desde, fin, 1.2);
                linea(nivel, ROJO, desde, fin, 1.5);
                for (LivingEntity e : nivel.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(70, 8, 70))) {
                    double dx = e.getX() - getX(), dz = e.getZ() - getZ();
                    double dif = net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(dz, dx) - a));
                    // Pasa a ras: quien está en el aire por encima se salva.
                    if (Math.abs(dif) < 5 && dx * dx + dz * dz < 70 * 70 && e.getY() < alto + 3) {
                        if (alcanzar(nivel, e, 20)) return;
                    }
                }
            }
        } else if (ataque == GARRA) {
            int aviso = 20;
            duracion = aviso + 18;
            if (reloj < aviso - 5 && presa != null) mirar(presa.position());
            Vec3 frente = Vec3.directionFromRotation(0, yBodyRot);
            Vec3 zona = position().add(frente.scale(getBbWidth() / 2 + 10));
            if (reloj < aviso && reloj % 4 == 0) anillo(nivel, ROJO, zona, 11);
            if (reloj == aviso) {
                sonar(SoundEvents.PLAYER_ATTACK_SWEEP, 8.0F, 0.4F);
                sonar(SoundEvents.GENERIC_EXPLODE.value(), 6.0F, 0.9F);
                nube(nivel, ParticleTypes.EXPLOSION_EMITTER, zona.add(0, 2, 0), 5, 5);
                for (LivingEntity e : nivel.getEntitiesOfClass(LivingEntity.class, new AABB(zona, zona).inflate(11, 14, 11))) {
                    if (alcanzar(nivel, e, 24)) return;
                }
            }
        } else {
            if (reloj < AVISO && reloj % 5 == 0) marcas.forEach(m -> anillo(nivel, AMBAR, m, 4));
            if (reloj > AVISO - 16 && reloj < AVISO) marcas.forEach(m -> linea(nivel, ParticleTypes.FLAME,
                    m.add(0, (AVISO - reloj) * 2.5, 0), m.add(0, (AVISO - reloj) * 2.5 + 3, 0), 0.5));
            if (reloj == AVISO) {
                sonar(SoundEvents.GENERIC_EXPLODE.value(), 8.0F, 0.8F);
                marcas.forEach(m -> {
                    nube(nivel, ParticleTypes.EXPLOSION_EMITTER, m, 1, 0);
                    herir(nivel, m, 4.5, 18);
                });
            }
        }
        if (reloj >= duracion) {
            ataque = 0;
            carga(0);
            // Cuanto más herido, menos respiro; en la última fase encadena.
            espera = fase == 3 && random.nextBoolean() ? 6 : 68 - fase * 16;
        }
    }

    private void herir(ServerLevel nivel, Vec3 donde, double radio, float dano) {
        // Primero se mira si alguna unidad lo aguanta de frente: eso abre el duelo y nadie recibe el golpe.
        if (ataque == RAYO) {
            for (Unidad u : nivel.getEntitiesOfClass(Unidad.class, new AABB(donde, donde).inflate(radio))) {
                if (u.intentarDuelo(this, u.resistiendo())) return;
            }
        }
        for (LivingEntity v : nivel.getEntitiesOfClass(LivingEntity.class, new AABB(donde, donde).inflate(radio))) {
            if (v != this && !(v instanceof Enemigo)) danar(nivel, v, dano);
        }
    }

    private static <T extends ParticleOptions> void nube(ServerLevel nivel, T tipo, Vec3 p, int n, double abre) {
        nivel.sendParticles(tipo, true, true, p.x, p.y, p.z, n, abre, abre / 3, abre, 0.0);
    }

    private static void linea(ServerLevel nivel, ParticleOptions tipo, Vec3 a, Vec3 b, double cada) {
        Vec3 d = b.subtract(a);
        int n = (int) (d.length() / cada);
        for (int i = 0; i <= n; i++) nube(nivel, tipo, a.add(d.scale((double) i / Math.max(1, n))), 1, 0);
    }

    private static void anillo(ServerLevel nivel, ParticleOptions tipo, Vec3 c, double radio) {
        int n = (int) Math.clamp(radio * 3, 12, 90);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            nube(nivel, tipo, c.add(Math.cos(a) * radio, 0.3, Math.sin(a) * radio), 1, 0);
        }
    }

    /** Para la prueba automática: recorre los tres ataques de golpe. */
    public void probar(ServerLevel nivel, Entity blanco) {
        for (int a : new int[] {PISOTON, RAYO, LLUVIA, EMBESTIDA, ANDANADA, BARRIDO, GARRA}) {
            empezar(a, blanco);
            while (ataque != 0) avanzar(nivel, blanco);
        }
        for (int i = 0; i < 100; i++) volarOrbes(nivel, blanco);
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel nivel)) return;
        if (deathTime % 6 == 0) {
            nube(nivel, ParticleTypes.EXPLOSION_EMITTER, position().add(0, random.nextDouble() * getBbHeight(), 0), 2, getBbWidth() / 2);
            sonar(SoundEvents.GENERIC_EXPLODE.value(), 6.0F, 0.6F);
        }
        setPos(getX(), getY() - 0.15, getZ());
        if (deathTime >= 100) {
            // La cruz de luz.
            Vec3 c = position().add(0, 20, 0);
            linea(nivel, ParticleTypes.END_ROD, c.add(0, -15, 0), c.add(0, 40, 0), 0.7);
            linea(nivel, ParticleTypes.END_ROD, c.add(-20, 20, 0), c.add(20, 20, 0), 0.7);
            sonar(SoundEvents.BEACON_DEACTIVATE, 8.0F, 0.5F);
            remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    public void die(net.minecraft.world.damagesource.DamageSource fuente) {
        super.die(fuente);
        if (level() instanceof ServerLevel nivel) {
            for (ServerPlayer p : nivel.players()) {
                if (p.distanceToSqr(this) < 200 * 200) Progreso.premiar(p, 500, 300);
            }
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer j) {
        super.startSeenByPlayer(j);
        barra.addPlayer(j);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer j) {
        super.stopSeenByPlayer(j);
        barra.removePlayer(j);
    }

    @Override
    protected ItemStack botin() {
        return new ItemStack(Enemigos.NUCLEO.get(), 3);
    }
}
