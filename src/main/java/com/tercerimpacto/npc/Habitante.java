package com.tercerimpacto.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.EnumSet;

/** Gente de la aldea y tripulación de la nave. No aparecen en el celular. */
public class Habitante extends PathfinderMob implements Trabajador {
    private final Encargos encargos = new Encargos();
    private static final EntityDataAccessor<Integer> OFICIO =
            SynchedEntityData.defineId(Habitante.class, EntityDataSerializers.INT);
    private BlockPos casa;
    private int puesto = -1;

    public Habitante(EntityType<? extends PathfinderMob> tipo, Level nivel) {
        super(tipo, nivel);
        setPersistenceRequired();
        if (getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation camino) {
            camino.setCanOpenDoors(true);
        }
        for (EquipmentSlot s : EquipmentSlot.values()) setDropChance(s, 0.0F);
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 56.0);
    }

    private static final String[] NOMBRES = {"Aoi", "Bruno", "Kenji", "Lucía", "Midori", "Ramiro", "Sakura", "Tadeo",
            "Hana", "Julián", "Ren", "Carmen", "Daichi", "Elena", "Yui", "Mateo", "Noa", "Pilar", "Sora", "Iván", "Emi",
            "Lautaro", "Koji", "Abril", "Mei"};

    public void asignar(Oficio oficio, BlockPos casa, int puesto) {
        entityData.set(OFICIO, oficio.ordinal());
        this.casa = casa;
        this.puesto = puesto;
        setCustomName(Component.literal(puesto < 0 ? oficio.nombre : NOMBRES[puesto % NOMBRES.length] + " · " + oficio.nombre));
    }

    public Oficio oficio() {
        return Oficio.values()[Math.floorMod(entityData.get(OFICIO), Oficio.values().length)];
    }

    @Override
    public Encargos encargos() {
        return encargos;
    }

    @Override
    public String nombreVisible() {
        return oficio().nombre;
    }

    @Override
    public Oficio oficioVisible() {
        return oficio();
    }

    @Override
    protected void customServerAiStep(ServerLevel nivel) {
        super.customServerAiStep(nivel);
        if (deDia() && getTarget() == null && !isSleeping()) Iniciativa.pensar(this, nivel);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        super.defineSynchedData(datos);
        datos.define(OFICIO, 0);
    }

    private boolean deDia() {
        long hora = level().getDayTime() % 24000;
        return hora < 12500 || hora > 23500;
    }

    /** Quienes viven en tierra duermen de noche; soldados y operadoras hacen guardia. */
    private boolean horaDeDormir() {
        long hora = level().getDayTime() % 24000;
        return hora >= 14000 && hora < 23500 && oficio() != Oficio.SOLDADO && oficio() != Oficio.OPERADORA;
    }

    private BlockPos cama() {
        var camas = com.tercerimpacto.mundo.Lugares.ALDEANOS;
        // Los puestos de tierra son los primeros de la lista y caben todos.
        return puesto >= 0 && puesto < Poblacion.EN_TIERRA ? DormirGoal.cabecera(this, camas[puesto % camas.length]) : null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true));
        goalSelector.addGoal(1, new DormirGoal(this, this::cama, () -> horaDeDormir() && getTarget() == null && !encargos.pedido()));
        goalSelector.addGoal(2, new EncargoGoal(this));
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.3) {
            @Override
            public boolean canUse() {
                return oficio() != Oficio.SOLDADO && super.canUse();
            }
        });
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(3, new TareaGoal(this, this::oficio, () -> casa,
                () -> getTarget() == null && !isSleeping() && (deDia() || oficio() == Oficio.OPERADORA || oficio() == Oficio.SOLDADO)));
        goalSelector.addGoal(4, new VolverGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true) {
            @Override
            public boolean canUse() {
                return oficio() == Oficio.SOLDADO && super.canUse();
            }
        });
    }

    /** Sin tarea: vuelve a su zona y pasea un poco. */
    private class VolverGoal extends Goal {
        VolverGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return casa != null && !isSleeping() && getNavigation().isDone() && getRandom().nextInt(80) == 0;
        }

        @Override
        public void start() {
            int r = deDia() ? 6 : 2;
            getNavigation().moveTo(casa.getX() + 0.5 + getRandom().nextInt(2 * r + 1) - r, casa.getY(),
                    casa.getZ() + 0.5 + getRandom().nextInt(2 * r + 1) - r, 0.7);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player jugadora, InteractionHand mano) {
        if (mano == InteractionHand.MAIN_HAND && jugadora instanceof ServerPlayer j) {
            getLookControl().setLookAt(jugadora);
            if (oficio() == Oficio.ALMACENERO && j.isShiftKeyDown()) {
                com.tercerimpacto.mundo.Obras.entregar(j);
                return InteractionResult.SUCCESS;
            }
            if (Trueque.cambiar(j, this, j.getMainHandItem())) return InteractionResult.SUCCESS;
            if (com.tercerimpacto.rol.Rolplay.semillas(j, this) || com.tercerimpacto.rol.Rolplay.gesto(j, this)) {
                return InteractionResult.SUCCESS;
            }
            int honor = com.tercerimpacto.social.Honor.nivel(j);
            if (honor == 0) {
                j.displayClientMessage(Component.literal(oficio().nombre + ": No tengo nada para vos."), false);
                return InteractionResult.SUCCESS;
            }
            String[] frases = oficio().frases;
            String frase = honor == 1 ? "Te estoy mirando. Que sea rápido."
                    : honor == 4 ? "¡Akari! Para vos siempre hay algo." : frases[getRandom().nextInt(frases.length)];
            j.displayClientMessage(Component.literal(oficio().nombre + ": " + frase), false);
            Trueque.abrir(j, this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel nivel, DamageSource fuente, float cantidad) {
        if (fuente.getEntity() instanceof ServerPlayer j) {
            if (j.isCreative()) {
                liberar(nivel);
                discard();
                return true;
            }
            j.displayClientMessage(Component.literal(oficio().nombre + ": ¡Eh! ¿Qué te pasa?"), false);
            if (com.tercerimpacto.dialogo.Esperas.usar(j, "golpe", 100)) com.tercerimpacto.social.Honor.sumar(j, -5, "golpeaste a alguien");
            return false;
        }
        return super.hurtServer(nivel, fuente, cantidad);
    }

    private void liberar(ServerLevel nivel) {
        if (puesto >= 0) Poblacion.de(nivel.getServer()).libre(nivel, puesto);
    }

    @Override
    public void die(DamageSource fuente) {
        super.die(fuente);
        if (level() instanceof ServerLevel nivel) {
            encargos.soltarTodo(this, nivel);
            liberar(nivel);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distancia) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput salida) {
        super.addAdditionalSaveData(salida);
        salida.putInt("oficio", entityData.get(OFICIO));
        salida.putInt("puesto", puesto);
        encargos.guardar(salida);
        if (casa != null) salida.store("casa", BlockPos.CODEC, casa);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput entrada) {
        super.readAdditionalSaveData(entrada);
        entityData.set(OFICIO, entrada.getIntOr("oficio", 0));
        puesto = entrada.getIntOr("puesto", -1);
        encargos.leer(entrada);
        casa = entrada.read("casa", BlockPos.CODEC).orElse(null);
    }
}
