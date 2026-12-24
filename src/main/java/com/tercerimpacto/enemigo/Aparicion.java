package com.tercerimpacto.enemigo;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.mundo.Sitio;

/** Cuándo y dónde aparecen: patrullas, emboscadas, Ángeles y asedios a la aldea. */
public final class Aparicion {
    private static final TagKey<Biome> CONTAMINADO = TagKey.create(Registries.BIOME, TercerImpacto.id("contaminado"));
    private static final ResourceKey<Biome> NUCLEO = ResourceKey.create(Registries.BIOME, TercerImpacto.id("nucleo_vitrificado"));
    private static final int CADA = 300; // 15 segundos
    private static final Map<UUID, Long> PROXIMO_ANGEL = new HashMap<>();
    private static long ultimoAsedio = -1;
    private static int asedios;

    public static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j) || j.tickCount % CADA != 0) return;
        if (j.isCreative() || j.isSpectator() || System.getenv("TI_PRUEBA") != null) return;
        ServerLevel nivel = (ServerLevel) j.level();
        if (nivel.dimension() != net.minecraft.world.level.Level.OVERWORLD || nivel.getDifficulty() == Difficulty.PEACEFUL) return;
        RandomSource azar = nivel.getRandom();
        BlockPos pos = j.blockPosition();

        if (Sitio.dentro(nivel, pos)) {
            asedio(nivel, j, azar);
            return;
        }
        long cerca = nivel.getEntitiesOfClass(Enemigo.class, j.getBoundingBox().inflate(64)).size();
        boolean bajoTierra = pos.getY() < 55 && !nivel.canSeeSky(pos);
        if (bajoTierra) {
            if (cerca < 4 && azar.nextInt(3) == 0) emboscada(nivel, pos, azar);
            return;
        }
        var bioma = nivel.getBiome(pos);
        if (!bioma.is(CONTAMINADO)) return;
        if (cerca < 8) {
            int tirada = azar.nextInt(10);
            if (tirada < 3) grupo(nivel, pos, Enemigos.ERRANTE.get(), 2 + azar.nextInt(2), 0, azar);
            else if (tirada == 3) grupo(nivel, pos, Enemigos.SERAFIN.get(), 3, 14, azar);
            else if (tirada == 4 && azar.nextInt(2) == 0) grupo(nivel, pos, Enemigos.DRON.get(), 1, 6, azar);
        }
        angel(nivel, j, bioma.is(NUCLEO), azar);
    }

    /** Un Ángel cada bastante tiempo, y solo uno cerca. */
    private static void angel(ServerLevel nivel, ServerPlayer j, boolean nucleo, RandomSource azar) {
        long ahora = nivel.getGameTime();
        Long proximo = PROXIMO_ANGEL.get(j.getUUID());
        if (proximo == null) {
            PROXIMO_ANGEL.put(j.getUUID(), ahora + 24000); // el primero, tras un día de juego
            return;
        }
        if (ahora < proximo || azar.nextInt(8) != 0) return;
        boolean ocupado = !nivel.getEntitiesOfClass(Enemigo.class, j.getBoundingBox().inflate(96),
                e -> e instanceof Angel || e instanceof Zancudo).isEmpty();
        if (ocupado) return;
        int cual = azar.nextInt(nucleo ? 4 : 3);
        EntityType<?> tipo = switch (cual) {
            case 0 -> Enemigos.OCTAEDRO.get();
            case 1 -> Enemigos.LATIGO.get();
            case 2 -> Enemigos.ORBE.get();
            default -> Enemigos.ZANCUDO.get();
        };
        if (grupo(nivel, j.blockPosition(), tipo, 1, cual == 3 ? 0 : cual == 2 ? 26 : 10, azar)) {
            PROXIMO_ANGEL.put(j.getUUID(), ahora + 36000);
            alarma(nivel, j, "aviso.tercerimpacto.patron_azul");
        }
    }

    /** De noche, a veces las Fallas atacan el perímetro de la aldea. */
    private static void asedio(ServerLevel nivel, ServerPlayer j, RandomSource azar) {
        var centro = Sitio.centro(nivel);
        long hora = nivel.getDayTime() % 24000, dia = nivel.getDayTime() / 24000;
        if (centro.isEmpty() || j.getY() > centro.get().getY() + 24 || hora < 13000 || hora > 22000) return;
        if (dia < 2 || dia == ultimoAsedio || azar.nextInt(20) != 0) return;
        ultimoAsedio = dia;
        asedios++;
        int lado = azar.nextBoolean() ? 1 : -1;
        BlockPos borde = centro.get().offset(lado * (Sitio.MEDIO_U + 14), 0, azar.nextInt(60) - 30);
        for (int i = 0; i < 6; i++) poner(nivel, borde.offset(azar.nextInt(9) - 4, 0, azar.nextInt(9) - 4), Enemigos.ERRANTE.get(), 0);
        for (int i = 0; i < 3; i++) poner(nivel, borde.offset(azar.nextInt(9) - 4, 0, azar.nextInt(9) - 4), Enemigos.SERAFIN.get(), 14);
        if (asedios % 3 == 0) poner(nivel, borde, Enemigos.ZANCUDO.get(), 0);
        alarma(nivel, j, "aviso.tercerimpacto.asedio");
    }

    private static void alarma(ServerLevel nivel, ServerPlayer j, String clave) {
        j.displayClientMessage(Component.translatable(clave), false);
        nivel.playSound(null, j.getX(), j.getY(), j.getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 8.0F, 0.8F);
    }

    private static boolean grupo(ServerLevel nivel, BlockPos centro, EntityType<?> tipo, int cuantos, int altura,
            RandomSource azar) {
        double a = azar.nextDouble() * Math.PI * 2, d = 22 + azar.nextInt(18);
        BlockPos p = centro.offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d));
        boolean alguno = false;
        for (int i = 0; i < cuantos; i++) alguno |= poner(nivel, p.offset(i * 2, 0, i % 2 * 2), tipo, altura);
        return alguno;
    }

    private static boolean poner(ServerLevel nivel, BlockPos p, EntityType<?> tipo, int altura) {
        if (!nivel.isLoaded(p)) return false;
        int y = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ());
        BlockPos q = new BlockPos(p.getX(), y + altura, p.getZ());
        if (altura == 0 && Sitio.dentro(nivel, q)) return false;
        return tipo.spawn(nivel, q, EntitySpawnReason.EVENT) != null;
    }

    private static void emboscada(ServerLevel nivel, BlockPos centro, RandomSource azar) {
        for (int i = 0; i < 24; i++) {
            BlockPos p = centro.offset(azar.nextInt(33) - 16, azar.nextInt(7) - 3, azar.nextInt(33) - 16);
            if (p.distSqr(centro) < 100 || !nivel.isLoaded(p)) continue;
            if (nivel.getMaxLocalRawBrightness(p) <= 3 && nivel.isEmptyBlock(p) && nivel.getBlockState(p.below()).isSolid()) {
                Enemigos.RASTRERO.get().spawn(nivel, p, EntitySpawnReason.EVENT);
                return;
            }
        }
    }

    private Aparicion() { }
}
