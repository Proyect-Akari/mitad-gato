package com.tercerimpacto.sigilo;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.tercerimpacto.npc.Habitante;
import com.tercerimpacto.npc.Oficio;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Rol;

/** Por la espalda, agachada y con las manos vacías: se noquea o se le saca el arma. */
public final class Sigilo {
    private static final String MARCA = "ti_noqueado";
    private static final Map<Mob, Long> DORMIDOS = new HashMap<>();

    private static boolean guardia(Entity e) {
        return e instanceof Personaje p && p.rol() == Rol.GUARDIA || e instanceof Habitante h && h.oficio() == Oficio.SOLDADO;
    }

    private static boolean porLaEspalda(ServerPlayer j, Entity e) {
        var mira = net.minecraft.world.phys.Vec3.directionFromRotation(0, e.getYHeadRot());
        var hacia = j.position().subtract(e.position()).multiply(1, 0, 1).normalize();
        return mira.dot(hacia) < -0.3;
    }

    private static boolean puede(ServerPlayer j, Entity e) {
        return j.isShiftKeyDown() && j.getMainHandItem().isEmpty() && guardia(e) && porLaEspalda(j, e);
    }

    public static void golpe(AttackEntityEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer j) || !puede(j, ev.getTarget())) return;
        ev.setCanceled(true);
        noquear(j, (Mob) ev.getTarget());
    }

    public static void noquear(ServerPlayer j, Mob m) {
        m.getNavigation().stop();
        m.setTarget(null);
        m.setNoAi(true);
        m.setPose(Pose.SLEEPING);
        m.getPersistentData().putBoolean(MARCA, true);
        DORMIDOS.put(m, m.level().getGameTime() + 1200);
        m.level().playSound(null, m.blockPosition(), SoundEvents.ARMOR_STAND_HIT, SoundSource.PLAYERS, 0.8F, 0.8F);
        j.displayClientMessage(Component.literal("§7Cae sin hacer ruido. Tenés un minuto."), true);
    }

    public static void desarmar(PlayerInteractEvent.EntityInteract ev) {
        if (ev.getHand() != InteractionHand.MAIN_HAND || !(ev.getEntity() instanceof ServerPlayer j)
                || !puede(j, ev.getTarget()) || !(ev.getTarget() instanceof Mob m) || m.getMainHandItem().isEmpty()) return;
        ev.setCanceled(true);
        ev.setCancellationResult(InteractionResult.SUCCESS);
        // El arma no se la queda: solo las municiones, para que no sea una fábrica de ballestas.
        m.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        j.getInventory().placeItemBackInInventory(new ItemStack(Items.ARROW, 4));
        j.displayClientMessage(Component.literal("§7Le vaciás el arma sin que lo note."), true);
    }

    /** A un técnico u operadora se le puede sacar la tarjeta: cinco minutos de acceso total. */
    public static void robar(PlayerInteractEvent.EntityInteract ev) {
        if (ev.getHand() != InteractionHand.MAIN_HAND || !(ev.getEntity() instanceof ServerPlayer j) || !j.isShiftKeyDown()
                || !j.getMainHandItem().isEmpty() || !(ev.getTarget() instanceof Habitante h)
                || h.oficio() != Oficio.TECNICO && h.oficio() != Oficio.OPERADORA || !porLaEspalda(j, h)) return;
        ev.setCanceled(true);
        ev.setCancellationResult(InteractionResult.SUCCESS);
        if (!com.tercerimpacto.dialogo.Esperas.usar(j, "robo_tarjeta", 12000)) {
            j.displayClientMessage(Component.literal("§7Ya están avisados. Esperá un rato."), true);
            return;
        }
        if (j.getRandom().nextInt(10) < 3) {
            com.tercerimpacto.social.Honor.sumar(j, -5, "te pescaron con la mano en una tarjeta ajena");
            j.displayClientMessage(Component.literal("§c«¡Eh! ¿Qué hacés?»"), false);
            return;
        }
        for (var a : com.tercerimpacto.mundo.Zonas.Area.values()) {
            String clave = "acc_" + a.name();
            if (a.responsable != null && com.tercerimpacto.progreso.Progreso.ver(j, clave) >= 0) {
                com.tercerimpacto.progreso.Progreso.poner(j, clave, com.tercerimpacto.progreso.Progreso.segundos(j) + 300);
            }
        }
        j.displayClientMessage(Component.literal("§aTarjeta prestada sin preguntar: cinco minutos de acceso total."), false);
    }

    /** Si el mundo se cerró con alguien noqueado, al volver se despierta. */
    public static void volver(EntityJoinLevelEvent ev) {
        if (ev.getEntity() instanceof Mob m && m.getPersistentData().getBooleanOr(MARCA, false)) despertar(m);
    }

    private static void despertar(Mob m) {
        m.setNoAi(false);
        m.setPose(Pose.STANDING);
        m.getPersistentData().remove(MARCA);
    }

    public static void tick(ServerTickEvent.Post ev) {
        if (DORMIDOS.isEmpty() || ev.getServer().getTickCount() % 20 != 0) return;
        DORMIDOS.entrySet().removeIf(e -> {
            Mob m = e.getKey();
            if (!m.isAlive() || !(m.level() instanceof ServerLevel)) return true;
            if (m.level().getGameTime() < e.getValue()) return false;
            despertar(m);
            return true;
        });
    }

    private Sigilo() { }
}
