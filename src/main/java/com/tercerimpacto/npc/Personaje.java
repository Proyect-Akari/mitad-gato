package com.tercerimpacto.npc;

import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import net.minecraft.world.entity.LivingEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Datos;
import com.tercerimpacto.Ropa;
import com.tercerimpacto.dialogo.Conversaciones;

/** NPC con horario, memoria persistente y reacciones. */
public class Personaje extends PathfinderMob implements Trabajador {
    private final Encargos encargos = new Encargos();
    private BlockPos sector;
    private BlockPos ultimaVista;
    private Rutina rutina = Rutina.TRABAJO;
    private int alerta;
    private UUID escoltada;
    private int ticksEscolta;
    private int enfriamiento;
    private UUID persigue;
    private int sinVer;
    private int reposo;

    public Personaje(EntityType<? extends PathfinderMob> tipo, Level nivel) {
        super(tipo, nivel);
        setPersistenceRequired();
        if (getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation camino) {
            camino.setCanOpenDoors(true);
        }
        if (!nivel.isClientSide()) {
            Rol r = rol();
            if (r == Rol.GUARDIA) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
            if (r == Rol.ASUKA || r == Rol.MARI) setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            if (r == Rol.ASUKA || r == Rol.MARI) getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(7.0);
            for (EquipmentSlot s : EquipmentSlot.values()) setDropChance(s, 0.0F);
        }
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 80.0);
    }

    public Rol rol() {
        for (Map.Entry<Rol, java.util.function.Supplier<EntityType<Personaje>>> e : Contenido.PERSONAJES.entrySet()) {
            if (e.getValue().get() == getType()) return e.getKey();
        }
        return Rol.GUARDIA;
    }

    public Relacion relacion(Player jugadora) {
        Registro registro = Registro.de(level().getServer());
        registro.setDirty();
        return registro.ficha(rol()).memoria.computeIfAbsent(jugadora.getUUID(), id -> new Relacion());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true));
        goalSelector.addGoal(1, new DormirGoal(this, this::cama,
                () -> rutina == Rutina.DORMIR && persigue == null && getTarget() == null
                        && ficha().modo == Registro.Modo.LIBRE && !encargos.pedido()));
        goalSelector.addGoal(2, new EncargoGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(3, new CuidarGoal());
        goalSelector.addGoal(3, new SeguirGoal());
        // Cuando están libres, buscan material y fabrican cosas.
        goalSelector.addGoal(4, new TareaGoal(this, this::oficio, () -> lugar(Rutina.TRABAJO),
                () -> persigue == null && rol() != Rol.GUARDIA && getTarget() == null && ficha().modo == Registro.Modo.LIBRE
                        && (rutina == Rutina.TRABAJO || rutina == Rutina.PATRULLA)));
        goalSelector.addGoal(5, new RutinaGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true) {
            @Override
            public boolean canUse() {
                return rol().combate && super.canUse();
            }
        });
    }

    private com.tercerimpacto.mundo.Lugares.Cama camaPropia() {
        return switch (rol()) {
            case RITSUKO -> com.tercerimpacto.mundo.Lugares.RITSUKO;
            case MISATO -> com.tercerimpacto.mundo.Lugares.MISATO;
            case ASUKA -> com.tercerimpacto.mundo.Lugares.ASUKA;
            case MARI -> com.tercerimpacto.mundo.Lugares.MARI;
            default -> com.tercerimpacto.mundo.Lugares.GUARDIA;
        };
    }

    private BlockPos cama() {
        return DormirGoal.cabecera(this, camaPropia());
    }

    /** Sitio de la aldea para cada momento; fuera de la aldea se queda alrededor de su sector. */
    private BlockPos lugar(Rutina cual) {
        if (sector == null) return null;
        var centro = level() instanceof ServerLevel nivel ? com.tercerimpacto.mundo.Sitio.centro(nivel).orElse(null) : null;
        if (centro == null || !centro.closerThan(blockPosition(), 110) || !centro.closerThan(sector, 90)) {
            return switch (cual) {
                case TRABAJO -> sector.offset(4, 0, 0);
                case COMEDOR -> sector.offset(0, 0, 4);
                default -> sector;
            };
        }
        int[] p = switch (cual) {
            case TRABAJO -> switch (rol()) {
                case RITSUKO -> new int[] {-23, 11};
                case MISATO -> new int[] {7, -5};
                case ASUKA -> new int[] {-23, -11};
                case MARI -> new int[] {-46, -15};
                default -> new int[] {0, 46};
            };
            case COMEDOR -> new int[] {18 + rol().ordinal() * 2, -12};
            case PATRULLA -> rol() == Rol.GUARDIA ? new int[] {0, 45} : new int[] {0, 0};
            default -> new int[] {-3 + rol().ordinal() * 2, 3};
        };
        return centro.offset(p[0], 0, p[1]);
    }

    /** Asuka y Mari salen detrás de Akari cuando la ven, y la pierden si se aleja o se esconde. */
    private class CuidarGoal extends Goal {
        CuidarGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return persigue != null && getTarget() == null && protegida() != null;
        }

        @Override
        public void tick() {
            ServerPlayer j = protegida();
            if (j == null) return;
            getLookControl().setLookAt(j);
            double d = distanceToSqr(j);
            if (d > 16) {
                if (tickCount % 10 == 0 || getNavigation().isDone()) {
                    // Aprieta el paso si quedó atrás, pero una carrera sostenida la deja atrás.
                    getNavigation().moveTo(j, d > 144 ? 1.35 : 1.1);
                }
            } else {
                getNavigation().stop();
            }
        }
    }

    private ServerPlayer protegida() {
        if (persigue == null) return null;
        ServerPlayer j = level().getServer().getPlayerList().getPlayer(persigue);
        return j != null && j.level() == level() && j.isAlive() && !j.isSpectator() ? j : null;
    }

    /** Se llama cada medio segundo. */
    private void vigilarAkari(ServerLevel nivel) {
        if (rol() != Rol.ASUKA && rol() != Rol.MARI) return;
        if (ficha().modo != Registro.Modo.LIBRE || encargos.ocupado()) {
            persigue = null;
            return;
        }
        if (persigue != null) {
            ServerPlayer j = protegida();
            if (j == null) {
                persigue = null;
                return;
            }
            double distancia = distanceTo(j);
            boolean ve = distancia < 8 || hasLineOfSight(j);
            sinVer = ve ? 0 : sinVer + (j.isCrouching() ? 2 : 1);
            // La pierde por distancia o tras unos ocho segundos sin verla.
            if (distancia > 64 || sinVer > 16) {
                decir(j, rol() == Rol.ASUKA ? "¿Dónde se metió esta gata idiota...?" : "Se me escurrió, gatita. Ya aparecerás.");
                persigue = null;
                reposo = 60;
                getNavigation().stop();
            }
            return;
        }
        if (reposo > 0) {
            reposo--;
            return;
        }
        for (ServerPlayer j : nivel.players()) {
            if (j.isCreative() || j.isSpectator() || !j.isAlive()) continue;
            double alcance = j.isCrouching() ? 16 : 48;
            double distancia = distanceTo(j);
            // Dormida solo se despierta si le pasan muy cerca.
            if (rutina == Rutina.DORMIR && distancia > 6) continue;
            if (distancia > alcance || (distancia > 10 && !hasLineOfSight(j))) continue;
            persigue = j.getUUID();
            sinVer = 0;
            decir(j, rol() == Rol.ASUKA ? "¡Akari! Ahí estás. No te muevas de mi vista."
                    : "Te encontré, gatita. Hoy te acompaño.");
            return;
        }
    }

    private Oficio oficio() {
        return switch (rol()) {
            case RITSUKO -> Oficio.MEDICA;
            case MISATO -> Oficio.OPERADORA;
            case ASUKA -> Oficio.MECANICO;
            case MARI -> Oficio.LENADOR;
            default -> Oficio.SOLDADO;
        };
    }

    @Override
    public Encargos encargos() {
        return encargos;
    }

    @Override
    public String nombreVisible() {
        return rol().nombre;
    }

    @Override
    public Oficio oficioVisible() {
        return oficio();
    }

    private Registro.Ficha ficha() {
        return Registro.de(level().getServer()).ficha(rol());
    }

    private ServerPlayer duenia() {
        Registro.Ficha f = ficha();
        return f.duenia == null ? null : level().getServer().getPlayerList().getPlayer(f.duenia);
    }

    /** Deja lo que esté haciendo y corre hacia ella. */
    void acudir(ServerPlayer j) {
        if (isSleeping()) stopSleeping();
        if (encargos.ocupado()) encargos.reemplazar(java.util.List.of());
        ficha().modo = Registro.Modo.LIBRE;
        persigue = j.getUUID();
        sinVer = 0;
        reposo = 0;
        getNavigation().moveTo(j, 1.45);
    }

    /** Orden recibida por el celular. */
    public void ordenar(ServerPlayer jugadora, Registro.Modo modo) {
        Registro registro = Registro.de(level().getServer());
        Registro.Ficha f = registro.ficha(rol());
        f.modo = modo;
        f.duenia = jugadora.getUUID();
        if (modo == Registro.Modo.QUIETO) {
            sector = blockPosition();
            f.casa = sector;
        }
        registro.setDirty();
        getNavigation().stop();
        setTarget(null);
    }

    private class SeguirGoal extends Goal {
        SeguirGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (ficha().modo == Registro.Modo.LIBRE || getTarget() != null) return false;
            return ficha().modo == Registro.Modo.QUIETO || duenia() != null;
        }

        @Override
        public void tick() {
            if (ficha().modo == Registro.Modo.QUIETO) {
                getNavigation().stop();
                return;
            }
            ServerPlayer d = duenia();
            if (d == null) return;
            getLookControl().setLookAt(d);
            if (distanceToSqr(d) > 12) {
                if (tickCount % 10 == 0 || getNavigation().isDone()) getNavigation().moveTo(d, d.isSprinting() ? 1.5 : 1.15);
            } else {
                getNavigation().stop();
            }
        }
    }

    /** Asuka, Mari y quien la acompañe atacan lo que amenace a la jugadora. */
    private void proteger(ServerLevel nivel) {
        boolean guardaespaldas = rol() == Rol.ASUKA || rol() == Rol.MARI || ficha().modo == Registro.Modo.SEGUIR;
        ServerPlayer d = duenia();
        if (protegida() != null) d = protegida();
        if (d == null) d = (ServerPlayer) nivel.getNearestPlayer(this, 16);
        if (!guardaespaldas || rol() == Rol.RITSUKO || d == null || d.level() != nivel) return;
        if (getTarget() != null && getTarget().isAlive()) return;
        ServerPlayer protegida = d;
        LivingEntity amenaza = protegida.getLastHurtByMob();
        if (amenaza == null || !amenaza.isAlive() || amenaza instanceof Personaje || distanceToSqr(amenaza) > 576) {
            amenaza = nivel.getEntitiesOfClass(Monster.class, protegida.getBoundingBox().inflate(14, 6, 14), Monster::isAlive)
                    .stream().min(java.util.Comparator.comparingDouble(protegida::distanceToSqr)).orElse(null);
        }
        if (amenaza != null) setTarget(amenaza);
    }

    @Override
    public void die(DamageSource fuente) {
        super.die(fuente);
        if (level() instanceof ServerLevel mundo) encargos.soltarTodo(this, mundo);
        if (level() instanceof ServerLevel nivel && getUUID().equals(ficha().uuid)) {
            Registro.de(nivel.getServer()).murio(nivel, rol());
        }
    }

    /** Va al punto que corresponde a su estado actual. */
    private class RutinaGoal extends Goal {
        private int espera;
        private int esquina;

        RutinaGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return sector != null && getTarget() == null && !isSleeping() && rutina != Rutina.DORMIR;
        }

        @Override
        public void tick() {
            if (--espera > 0) return;
            espera = 20;
            if (rutina == Rutina.ESCOLTA && escoltada != null) {
                Player p = level().getPlayerByUUID(escoltada);
                if (p != null && distanceToSqr(p) > 9) getNavigation().moveTo(p, 1.1);
                return;
            }
            if (rutina == Rutina.ALERTA && ultimaVista != null) {
                ir(ultimaVista, 1.15);
                return;
            }
            BlockPos base = lugar(rutina);
            if (base == null) return;
            BlockPos destino = base;
            if (rutina == Rutina.PATRULLA) {
                int r = rol() == Rol.GUARDIA ? 8 : 10;
                destino = base.offset(esquina < 2 ? r : -r, 0, esquina == 1 || esquina == 2 ? r : -r);
                if (getNavigation().isDone()) esquina = (esquina + 1) % 4;
            }
            if (distanceToSqr(Vec3.atBottomCenterOf(destino)) > 4) ir(destino, 0.8);
        }

        private void ir(BlockPos p, double velocidad) {
            getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, velocidad);
        }
    }

    public boolean autoriza(ServerPlayer jugadora) {
        if (relacion(jugadora).banderas.contains("autorizada")) return true;
        if (jugadora.getInventory().contains(s -> s.is(Contenido.PLACA_BIOMETRICA.get()))) return true;
        if (jugadora.getInventory().contains(s -> s.is(com.tercerimpacto.equipo.Equipo.PLACA_GUARDIA.get()))
                && getRandom().nextInt(40) != 0) {
            return true;
        }
        // Disfraz: gorra y bufanda puestas, más placa provisional encima.
        return jugadora.getItemBySlot(EquipmentSlot.HEAD).is(Ropa.GORRA.get())
                && jugadora.getInventory().contains(s -> s.is(Contenido.PLACA_PROVISIONAL.get()));
    }

    /** Vista en cono, y oído para quien corre. Agacharse acorta la distancia. */
    private boolean percibe(Player jugadora) {
        double alcance = jugadora.isCrouching() ? 6 : 14;
        double distancia = distanceTo(jugadora);
        if (jugadora.isSprinting() && distancia < 8) return true;
        if (distancia > alcance || !hasLineOfSight(jugadora)) return false;
        Vec3 hacia = jugadora.position().subtract(position()).normalize();
        return Vec3.directionFromRotation(0, getYHeadRot()).dot(hacia) > 0.3 || distancia < 2.5;
    }

    private void decir(ServerPlayer jugadora, String frase) {
        jugadora.displayClientMessage(Component.literal(rol().nombre + ": " + frase), false);
    }

    /** Golpe o disparo aturdidor: nunca mata. */
    private void reducir(ServerPlayer jugadora, float dano) {
        float real = Math.min(dano, jugadora.getHealth() - 2.0F);
        if (real > 0) jugadora.hurtServer((ServerLevel) level(), damageSources().mobAttack(this), real);
        swing(InteractionHand.MAIN_HAND);
    }

    private void regalar(ServerPlayer jugadora, Item item, String frase) {
        // Misma espera que en los diálogos.
        String clave = rol().id + ":" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
        if (!com.tercerimpacto.dialogo.Esperas.usar(jugadora, clave, 12000)) return;
        jugadora.getInventory().placeItemBackInInventory(new ItemStack(item));
        decir(jugadora, frase);
    }

    @Override
    protected void customServerAiStep(ServerLevel nivel) {
        super.customServerAiStep(nivel);
        if (sector == null) sector = blockPosition();
        if (enfriamiento > 0) enfriamiento--;
        if (ticksEscolta > 0 && --ticksEscolta == 0) escoltada = null;
        if (tickCount % 10 != 0) return;

        // Solo puede existir uno de cada personaje.
        Registro registro = Registro.de(nivel.getServer());
        Registro.Ficha f = registro.ficha(rol());
        if (f.uuid == null && f.vuelve == 0) {
            f.uuid = getUUID();
            registro.setDirty();
        } else if (!getUUID().equals(f.uuid)) {
            discard();
            return;
        }
        if (f.casa == null) {
            f.casa = sector;
            registro.setDirty();
        }
        if (tickCount % 40 == 0 && getHealth() < getMaxHealth()) heal(1.0F);
        if (ficha().modo == Registro.Modo.LIBRE && persigue == null && getTarget() == null && !isSleeping()
                && alerta < 30 && rol() != Rol.GUARDIA && (rutina == Rutina.TRABAJO || rutina == Rutina.PATRULLA)) {
            Iniciativa.pensar(this, nivel);
        }
        vigilarAkari(nivel);
        proteger(nivel);

        rutina = alerta >= 30 ? Rutina.ALERTA
                : escoltada != null ? Rutina.ESCOLTA
                : Rutina.segunHora(rol(), nivel.getDayTime() % 24000);

        boolean vio = false;
        for (ServerPlayer jugadora : nivel.players()) {
            if (jugadora.isCreative() || jugadora.isSpectator() || distanceToSqr(jugadora) > 400) continue;
            if ((rutina == Rutina.DORMIR || isSleeping()) && distanceTo(jugadora) > 4) continue;
            if (!percibe(jugadora)) continue;
            ultimaVista = jugadora.blockPosition();
            Relacion r = relacion(jugadora);

            boolean vigila = rol() == Rol.GUARDIA || (rol() == Rol.MISATO && r.confianza < 20);
            if (vigila && (!autoriza(jugadora) || r.banderas.contains("agresion"))) {
                vio = true;
                vigilar(nivel, jugadora);
            } else if (rol() == Rol.ASUKA) {
                asuka(jugadora, r);
            } else if (rol() == Rol.MARI && jugadora.getData(Datos.CORDURA) < 60 && distanceTo(jugadora) < 6) {
                regalar(jugadora, Contenido.TE.get(),
                        "Mira cómo tienes las orejas; tanto ruido te satura. Toma, está caliente.");
            }
        }
        if (!vio) alerta = Math.max(0, alerta - 3);
    }

    private void vigilar(ServerLevel nivel, ServerPlayer jugadora) {
        int antes = alerta;
        alerta = Math.min(100, alerta + 8);
        if (antes < 24 && alerta >= 24) decir(jugadora, "Identificación. Ahora.");
        if (antes < 70 && alerta >= 70) {
            decir(jugadora, "¡Intrusa en el sector! ¡Refuerzos!");
            nivel.getEntitiesOfClass(Personaje.class, getBoundingBox().inflate(24), o -> o != this && o.rol() == Rol.GUARDIA)
                    .forEach(o -> {
                        o.alerta = Math.max(o.alerta, 60);
                        o.ultimaVista = jugadora.blockPosition();
                    });
            // Mari corta el paso de quien huye.
            nivel.getEntitiesOfClass(Personaje.class, getBoundingBox().inflate(32), o -> o.rol() == Rol.MARI)
                    .forEach(o -> o.getNavigation().moveTo(jugadora.getX() + jugadora.getLookAngle().x * 6,
                            jugadora.getY(), jugadora.getZ() + jugadora.getLookAngle().z * 6, 1.3));
        }
        if (alerta >= 70 && enfriamiento == 0 && distanceTo(jugadora) < 14 && hasLineOfSight(jugadora)) {
            enfriamiento = 40;
            getLookControl().setLookAt(jugadora);
            Vec3 desde = getEyePosition();
            Vec3 paso = jugadora.getEyePosition().subtract(desde).scale(0.1);
            for (int i = 1; i <= 10; i++) {
                Vec3 p = desde.add(paso.scale(i));
                nivel.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y - 0.2, p.z, 2, 0, 0, 0, 0);
            }
            playSound(SoundEvents.CROSSBOW_SHOOT, 1.0F, 1.4F);
            reducir(jugadora, 2.0F);
            jugadora.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2));
        }
    }

    private void asuka(ServerPlayer jugadora, Relacion r) {
        if (distanceTo(jugadora) > 8) return;
        if (jugadora.getItemBySlot(EquipmentSlot.CHEST).is(Ropa.CHAQUETA_ROJA.get())) {
            getNavigation().moveTo(jugadora, 1.3);
            if (enfriamiento == 0 && distanceTo(jugadora) < 3) {
                enfriamiento = 200;
                r.confiar(-10);
                decir(jugadora, "¿Esa es MI chaqueta? Sácatela. YA.");
                reducir(jugadora, 2.0F);
            }
        } else if (jugadora.getData(Datos.CORDURA) < 40 && distanceTo(jugadora) < 6) {
            regalar(jugadora, Contenido.RACION.get(), "Toma. Está caliente. Come y no digas nada.");
        }
    }

    /** La jugadora abrió un cofre que Asuka considera suyo. */
    public void cofreAbierto(ServerPlayer jugadora, BlockPos cofre) {
        if (rol() != Rol.ASUKA || sector == null || jugadora.isCreative()) return;
        if (!cofre.closerThan(sector, 6) || !percibe(jugadora)) return;
        Relacion r = relacion(jugadora);
        r.tomoPrestado = true;
        r.confiar(-10);
        getNavigation().moveTo(jugadora, 1.3);
        decir(jugadora, "Las manos fuera de mis cosas, rata callejera.");
        reducir(jugadora, 2.0F);
    }

    public void escoltar(ServerPlayer jugadora) {
        escoltada = jugadora.getUUID();
        ticksEscolta = 2400;
    }

    public void volverHostil(ServerPlayer jugadora) {
        alerta = 100;
        ultimaVista = jugadora.blockPosition();
        relacion(jugadora).banderas.add("agresion");
    }

    @Override
    protected InteractionResult mobInteract(Player jugadora, InteractionHand mano) {
        if (mano == InteractionHand.MAIN_HAND && jugadora instanceof ServerPlayer akari
                && com.tercerimpacto.equipo.Entregas.mostrar(akari, this)) {
            return InteractionResult.SUCCESS;
        }
        if (mano == InteractionHand.MAIN_HAND && jugadora instanceof ServerPlayer servidora) {
            getNavigation().stop();
            getLookControl().setLookAt(jugadora);
            Conversaciones.abrir(servidora, this);
        }
        return InteractionResult.SUCCESS;
    }

    /** Los golpes de la jugadora no los matan, pero se recuerdan. */
    @Override
    public boolean hurtServer(ServerLevel nivel, DamageSource fuente, float cantidad) {
        if (fuente.getEntity() instanceof ServerPlayer jugadora) {
            if (jugadora.isCreative()) {
                discard();
                return true;
            }
            relacion(jugadora).confiar(-15);
            if (com.tercerimpacto.dialogo.Esperas.usar(jugadora, "golpe", 100)) {
                com.tercerimpacto.social.Honor.sumar(jugadora, -5, "golpeaste a alguien");
            }
            if (rol().vigila) volverHostil(jugadora);
            else decir(jugadora, "Basta. Vuelve a hacer eso y llamo a la guardia.");
            if (rol() == Rol.ASUKA) reducir(jugadora, 3.0F);
            return false;
        }
        return super.hurtServer(nivel, fuente, cantidad);
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput salida) {
        super.addAdditionalSaveData(salida);
        salida.store("routineState", Codec.STRING, rutina.name());
        salida.putInt("alertLevel", alerta);
        encargos.guardar(salida);
        if (sector != null) salida.store("sector", BlockPos.CODEC, sector);
        if (ultimaVista != null) salida.store("lastSeenPos", BlockPos.CODEC, ultimaVista);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput entrada) {
        super.readAdditionalSaveData(entrada);
        entrada.read("routineState", Codec.STRING).ifPresent(s -> rutina = Rutina.valueOf(s));
        alerta = entrada.getIntOr("alertLevel", 0);
        encargos.leer(entrada);
        sector = entrada.read("sector", BlockPos.CODEC).orElse(null);
        ultimaVista = entrada.read("lastSeenPos", BlockPos.CODEC).orElse(null);
    }
}
