package com.tercerimpacto.supervivencia;

import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Datos;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Rol;

/** Sueño felino: cualquier paso la despierta. Con la cordura baja, sueña mal. */
public final class Sueno {
    private static final Set<ServerPlayer> SOBRESALTO = java.util.Collections.newSetFromMap(new WeakHashMap<>());
    private static final String[] PESADILLAS = {"El mar rojo sube hasta la cama y nadie contesta.",
            "Una voz que conocés dice tu nombre desde adentro de la unidad.",
            "Corrés por un pasillo del Wunder que no termina nunca.",
            "Las naranjas del invernadero se vuelven ceniza en tus manos."};

    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || !j.isSleeping() || j.tickCount % 10 != 0) return;
        boolean peligro = !j.level().getEntitiesOfClass(Monster.class, j.getBoundingBox().inflate(10, 4, 10)).isEmpty();
        boolean pasos = !j.level().getEntitiesOfClass(Personaje.class, j.getBoundingBox().inflate(6, 2, 6),
                p -> !p.isSleeping() && !p.getNavigation().isDone()).isEmpty();
        if (!peligro && !(pasos && j.getSleepTimer() < 60)) return;
        SOBRESALTO.add(j);
        j.stopSleepInBed(false, true);
        j.displayClientMessage(Component.literal(peligro ? "§cUn ruido. Abrís los ojos de golpe."
                : "§7Unos pasos cerca. Se te paran las orejas."), false);
    }

    public static void despertar(PlayerWakeUpEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || SOBRESALTO.remove(j) || j.isCreative()) return;
        if (j.getData(Datos.CORDURA) < 35 && j.getData(Datos.CALMA_HASTA) <= j.level().getGameTime()) pesadilla(j);
    }

    public static void pesadilla(ServerPlayer j) {
        ServerLevel nivel = (ServerLevel) j.level();
        j.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0, false, false));
        j.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0, false, false));
        nivel.playSound(null, j.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 1.0F);
        j.displayClientMessage(Component.literal("§8§o" + PESADILLAS[j.getRandom().nextInt(PESADILLAS.length)]), false);
        j.displayClientMessage(Component.literal("§7Te despertás agitada."), false);
        for (Personaje p : nivel.getEntitiesOfClass(Personaje.class, j.getBoundingBox().inflate(10),
                p -> p.rol() == Rol.ASUKA || p.rol() == Rol.MARI)) {
            if (p.isSleeping()) p.stopSleeping();
            p.getNavigation().moveTo(j, 1.0);
            p.getLookControl().setLookAt(j);
            j.displayClientMessage(Component.literal(p.rol().nombre + ": " + (p.rol() == Rol.ASUKA
                    ? "Ey. Ey. Estás acá. Respirá, idiota." : "Shh, gatita. Fue un sueño. Me quedo un rato.")), false);
        }
    }

    private Sueno() { }
}
