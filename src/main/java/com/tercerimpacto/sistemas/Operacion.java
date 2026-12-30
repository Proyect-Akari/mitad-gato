package com.tercerimpacto.sistemas;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.tercerimpacto.enemigo.Enemigos;
import com.tercerimpacto.enemigo.Jefe;
import com.tercerimpacto.mundo.Obras;
import com.tercerimpacto.mundo.Sitio;
import com.tercerimpacto.mundo.Unidades;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.social.Honor;
import com.tercerimpacto.social.Mensajes;

/** Un Ángel avanza sobre la aldea: alarma, preparación, marcha con cuenta regresiva y consecuencias. */
public final class Operacion {
    private static final int PREPARACION = System.getenv("TI_PRUEBA") != null ? 100 : 20 * 45, CADA_DIAS = 3, DISTANCIA = 140;
    private static final String[] NOMBRES = {"NEFILIM", "BEHEMOT", "OFANIM"};

    private static ServerPlayer piloto;
    private static ServerLevel nivel;
    private static BlockPos centro;
    private static Jefe jefe;
    private static ServerBossEvent barra;
    private static int reloj, cual;
    private static boolean compania;

    public static boolean activa() {
        return piloto != null;
    }

    public static Jefe jefe() {
        return jefe;
    }

    public static boolean empezar(ServerPlayer j, BlockPos objetivo) {
        if (activa() || objetivo == null) return false;
        piloto = j;
        nivel = (ServerLevel) j.level();
        centro = objetivo;
        jefe = null;
        compania = false;
        reloj = 0;
        cual = Progreso.ver(j, "operaciones") % 3;
        barra = new ServerBossEvent(Component.literal("PATRÓN AZUL"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
        barra.addPlayer(j);
        titulo("§c§lPATRÓN AZUL", "§eÁngel " + NOMBRES[cual] + " en aproximación");
        Mensajes.recibir(j, Rol.MISATO, "¡Alarma! Ángel confirmado. Tenés cuarenta y cinco segundos: a la jaula, ya.");
        return true;
    }

    private static void titulo(String grande, String chico) {
        piloto.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(chico)));
        piloto.connection.send(new ClientboundSetTitleTextPacket(Component.literal(grande)));
    }

    private static void sonar(net.minecraft.sounds.SoundEvent s, float tono) {
        nivel.playSound(null, piloto.blockPosition(), s, SoundSource.HOSTILE, 1.5F, tono);
    }

    private static boolean aparecer() {
        double a = nivel.random.nextDouble() * Math.PI * 2;
        int x = centro.getX() + (int) (Math.cos(a) * DISTANCIA), z = centro.getZ() + (int) (Math.sin(a) * DISTANCIA);
        var tipo = cual == 0 ? Enemigos.NEFILIM.get() : cual == 1 ? Enemigos.BEHEMOT.get() : Enemigos.OFANIM.get();
        BlockPos p = Sitio.suelo(nivel, x, z, centro.getY() + 40);
        jefe = tipo.create(nivel, EntitySpawnReason.EVENT);
        if (jefe == null) return false;
        jefe.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        jefe.marchar(Vec3.atBottomCenterOf(centro));
        jefe.addTag("ti_operacion");
        nivel.addFreshEntity(jefe);
        return true;
    }

    public static void tick(ServerTickEvent.Post e) {
        if (activa()) {
            seguir();
        } else if (e.getServer().getTickCount() % 200 == 0) {
            programar(e.getServer().overworld());
        }
    }

    /** Cada tres días, de mañana, si Akari está cerca de una aldea ya levantada. */
    private static void programar(ServerLevel mundo) {
        var c = Sitio.centro(mundo);
        if (c.isEmpty()) return;
        int dia = (int) (mundo.getDayTime() / 24000);
        for (ServerPlayer j : mundo.players()) {
            if (j.isCreative() || j.isSpectator() || Obras.nivel(j) < 1
                    || j.blockPosition().distSqr(c.get()) > 400 * 400) continue;
            int proxima = Progreso.ver(j, "operacion_dia");
            if (proxima == 0) {
                Progreso.poner(j, "operacion_dia", dia + CADA_DIAS);
            } else if (dia >= proxima && mundo.getDayTime() % 24000 < 9000) {
                Progreso.poner(j, "operacion_dia", dia + CADA_DIAS);
                empezar(j, c.get());
                return;
            }
        }
    }

    private static void registrar(String que) {
        if (System.getenv("TI_PRUEBA") != null) {
            com.mojang.logging.LogUtils.getLogger().info("CHEQUEO op {} reloj={} jefe={}", que, reloj,
                    jefe == null ? "no" : jefe.getRemovalReason() + " vida=" + jefe.getHealth() + " pos=" + jefe.blockPosition()
                            + " centro=" + centro);
        }
    }

    private static void seguir() {
        reloj++;
        if (reloj % 50 == 0) registrar("marcha");
        if (piloto.hasDisconnected() || piloto.level() != nivel) {
            terminar();
            return;
        }
        if (piloto.isDeadOrDying()) return;
        if (jefe == null) {
            int falta = PREPARACION - reloj;
            barra.setName(Component.literal("PATRÓN AZUL · contacto en " + (falta / 20 + 1) + " s"));
            barra.setProgress(Math.max(0, falta / (float) PREPARACION));
            if (reloj % 30 == 0) sonar(SoundEvents.NOTE_BLOCK_BIT.value(), reloj % 60 == 0 ? 0.6F : 0.9F);
            if (falta <= 0 && !aparecer()) terminar();
            return;
        }
        if (jefe.isDeadOrDying()) {
            victoria();
            return;
        }
        if (jefe.isRemoved()) {
            terminar();
            return;
        }
        if (!compania && piloto.getVehicle() != null || !compania && reloj > PREPARACION + 400) {
            compania = true;
            Rol quien = Unidades.compania(piloto, centro, jefe);
            if (quien != null) {
                Mensajes.recibir(piloto, quien, quien == Rol.ASUKA ? "Salgo con la Égida. No te me cruces y no te hagas la heroína."
                        : "Mari en el Centinela. Vos entretenelo que yo apunto, gatita.");
            }
        }
        double falta = Math.sqrt(jefe.distanceToSqr(centro.getX(), jefe.getY(), centro.getZ())) - 25;
        barra.setName(Component.literal("Objetivo: la aldea · el Ángel está a " + (int) Math.max(0, falta) + " m"));
        barra.setProgress((float) Math.clamp(falta / (DISTANCIA - 25), 0, 1));
        if (reloj % 100 == 0 && falta < 50) sonar(SoundEvents.NOTE_BLOCK_BIT.value(), 0.5F);
        if (falta <= 0 || reloj > 20 * 60 * 8) derrota();
    }

    private static void victoria() {
        Progreso.sumar(piloto, "operaciones", 1);
        Progreso.premiar(piloto, 400, 350);
        Honor.sumar(piloto, 12, "defendiste la aldea");
        titulo("§a§lÁNGEL NEUTRALIZADO", "§fLa aldea está a salvo");
        Mensajes.recibir(piloto, Rol.MISATO, "Patrón silenciado. Volvé a casa... y bien hecho.");
        terminar();
    }

    /** La aldea queda golpeada: escombros para limpiar, unidades dañadas y menos honor. */
    private static void derrota() {
        jefe.discard();
        for (int i = 0; i < 40; i++) {
            int x = centro.getX() + nivel.random.nextInt(81) - 40, z = centro.getZ() + nivel.random.nextInt(81) - 40;
            BlockPos p = Sitio.suelo(nivel, x, z, centro.getY() + 12);
            if (!nivel.getBlockState(p).isAir()) continue;
            nivel.setBlockAndUpdate(p, (i % 3 == 0 ? Blocks.COBBLED_DEEPSLATE : i % 3 == 1 ? Blocks.COBBLESTONE : Blocks.GRAVEL)
                    .defaultBlockState());
        }
        Unidades.dano(piloto, 25);
        Honor.sumar(piloto, -8, "el Ángel llegó a la aldea");
        titulo("§4§lLÍNEA ROTA", "§cEl Ángel golpeó la aldea");
        Mensajes.recibir(piloto, Rol.MISATO, "Lo frenamos como pudimos. Hay escombros por todos lados. La próxima, salí antes.");
        terminar();
    }

    /** Termina y devuelve la compañera a su puesto. */
    public static void terminar() {
        if (piloto != null) registrar("fin " + Thread.currentThread().getStackTrace()[2].getMethodName());
        if (barra != null) barra.removeAllPlayers();
        piloto = null;
        jefe = null;
        barra = null;
    }

    private Operacion() { }
}
