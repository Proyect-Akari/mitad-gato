package com.tercerimpacto.sistemas;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.campo.CampoLData;
import com.tercerimpacto.enemigo.Enemigos;
import com.tercerimpacto.progreso.Progreso;

/** Cada pocos días las Fallas del Infinito prueban el perímetro de un Pilar Anti-L. */
public final class Asedios {
    private static final int ESPERA = 72000, LIMITE = 7200, OLEADAS = 3;

    private static final class Asedio {
        final CampoLData.Pilar pilar;
        final ServerBossEvent barra = new ServerBossEvent(Component.literal("Asedio al perímetro"),
                BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);
        final List<Entity> vivos = new ArrayList<>();
        int oleada, ticks, total;

        Asedio(CampoLData.Pilar pilar) {
            this.pilar = pilar;
        }
    }

    private static final Map<UUID, Asedio> ACTIVOS = new HashMap<>();

    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.tickCount % 20 != 0) return;
        ServerLevel nivel = (ServerLevel) j.level();
        Asedio a = ACTIVOS.get(j.getUUID());
        if (a != null) {
            seguir(nivel, j, a);
            return;
        }
        if (j.isCreative() || j.isSpectator() || !j.isAlive() || nivel.getDifficulty() == Difficulty.PEACEFUL) return;
        int ahora = (int) nivel.getGameTime();
        int proximo = Progreso.ver(j, "asedio");
        var cerca = CampoLData.de(nivel).lista().stream()
                .filter(p -> p.pos().distSqr(j.blockPosition()) < 64 * 64).findFirst();
        if (cerca.isEmpty()) return;
        if (proximo == 0) {
            Progreso.poner(j, "asedio", ahora + ESPERA / 2);
        } else if (ahora >= proximo) {
            empezar(j, cerca.get());
        }
    }

    public static void empezar(ServerPlayer j, CampoLData.Pilar pilar) {
        Asedio a = new Asedio(pilar);
        ACTIVOS.put(j.getUUID(), a);
        a.barra.addPlayer(j);
        j.displayClientMessage(Component.literal("§cMisato: ¡Anomalías sobre el perímetro! Defendé el pilar."), false);
        j.level().playSound(null, j.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2.0F, 0.7F);
        oleada((ServerLevel) j.level(), j, a);
    }

    private static void oleada(ServerLevel nivel, ServerPlayer j, Asedio a) {
        a.oleada++;
        List<Supplier<? extends EntityType<? extends Monster>>> tropa = new ArrayList<>();
        for (int i = 0; i < 2 + a.oleada; i++) tropa.add(i % 2 == 0 ? Enemigos.ERRANTE : Enemigos.RASTRERO);
        if (a.oleada == 2) tropa.add(Enemigos.DRON);
        if (a.oleada == OLEADAS) tropa.add(Progreso.ver(j, "capitulo") >= 3 ? Enemigos.OCTAEDRO : Enemigos.SERAFIN);
        double radio = Math.min(28, a.pilar.radio(nivel.getGameTime()) + 4);
        a.vivos.clear();
        for (var tipo : tropa) {
            double angulo = j.getRandom().nextDouble() * Math.PI * 2;
            int x = a.pilar.pos().getX() + (int) (Math.cos(angulo) * radio);
            int z = a.pilar.pos().getZ() + (int) (Math.sin(angulo) * radio);
            BlockPos pos = new BlockPos(x, nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            Monster m = tipo.get().spawn(nivel, pos, EntitySpawnReason.EVENT);
            if (m == null) continue;
            m.setTarget(j);
            m.setPersistenceRequired();
            a.vivos.add(m);
        }
        a.total = Math.max(1, a.vivos.size());
    }

    private static void seguir(ServerLevel nivel, ServerPlayer j, Asedio a) {
        a.ticks += 20;
        a.vivos.removeIf(m -> !m.isAlive());
        a.barra.setName(Component.literal("Asedio · oleada " + a.oleada + " de " + OLEADAS));
        a.barra.setProgress(Math.min(1.0F, a.vivos.size() / (float) a.total));
        if (a.ticks >= LIMITE || !j.isAlive() || j.level() != a.vivos.stream().map(Entity::level).findFirst().orElse(j.level())) {
            // El pilar aguanta, pero su radio vuelve al mínimo.
            if (CampoLData.de(nivel).lista().contains(a.pilar)) CampoLData.de(nivel).agregar(a.pilar.pos(), nivel.getGameTime());
            a.vivos.forEach(Entity::discard);
            terminar(j, a, "§cEl perímetro cedió. El pilar tendrá que crecer de nuevo.");
        } else if (a.vivos.isEmpty()) {
            if (a.oleada < OLEADAS) {
                oleada(nivel, j, a);
            } else {
                Progreso.sumar(j, "asedios", 1);
                Progreso.premiar(j, 150, 120);
                com.tercerimpacto.mundo.Unidades.dano(j, 30);
                terminar(j, a, "§aPerímetro asegurado.");
            }
        }
    }

    private static void terminar(ServerPlayer j, Asedio a, String texto) {
        a.barra.removeAllPlayers();
        ACTIVOS.remove(j.getUUID());
        Progreso.poner(j, "asedio", (int) j.level().getGameTime() + ESPERA);
        j.displayClientMessage(Component.literal(texto), false);
    }

    /** Para las pruebas automáticas: cuántos atacantes hay y se retiran. */
    public static int cancelar(ServerPlayer j) {
        Asedio a = ACTIVOS.remove(j.getUUID());
        if (a == null) return 0;
        int n = a.vivos.size();
        a.vivos.forEach(Entity::discard);
        a.barra.removeAllPlayers();
        return n;
    }

    private Asedios() { }
}
