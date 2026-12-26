package com.tercerimpacto.sistemas;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Ropa;
import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.enemigo.Enemigos;
import com.tercerimpacto.mundo.Sitio;
import com.tercerimpacto.progreso.Progreso;

/** Cosas que pasan mientras se recorre la tierra muerta: una por vez y lejos una de otra. */
public final class Eventos {
    private static final TagKey<Biome> CONTAMINADO = TagKey.create(Registries.BIOME, TercerImpacto.id("contaminado"));
    private static final int DURA = 12000;

    public enum Tipo { SUMINISTROS, AUXILIO, PATRULLA, TORMENTA, FRAGMENTO }

    private record Evento(Tipo tipo, BlockPos pos, long vence) { }

    private static final Map<UUID, Evento> ACTIVOS = new HashMap<>();
    private static final Map<UUID, Long> PROXIMO = new HashMap<>();

    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.tickCount % 20 != 0) return;
        ServerLevel nivel = (ServerLevel) j.level();
        long ahora = nivel.getGameTime();
        Evento activo = ACTIVOS.get(j.getUUID());
        if (activo != null) {
            seguir(nivel, j, activo, ahora);
            return;
        }
        if (j.isCreative() || j.isSpectator() || Progreso.aBordo(j) || !nivel.getBiome(j.blockPosition()).is(CONTAMINADO)
                || Sitio.dentro(nivel, j.blockPosition())) {
            return;
        }
        Long proximo = PROXIMO.get(j.getUUID());
        if (proximo == null) {
            PROXIMO.put(j.getUUID(), ahora + 4800);
        } else if (ahora >= proximo) {
            Tipo tipo = Tipo.values()[j.getRandom().nextInt(Tipo.values().length)];
            boolean hostil = tipo == Tipo.PATRULLA && nivel.getDifficulty() == Difficulty.PEACEFUL;
            if (!hostil && empezar(j, tipo)) PROXIMO.put(j.getUUID(), ahora + 9600 + j.getRandom().nextInt(9600));
        }
    }

    public static boolean empezar(ServerPlayer j, Tipo tipo) {
        ServerLevel nivel = (ServerLevel) j.level();
        long vence = nivel.getGameTime() + DURA;
        if (tipo == Tipo.TORMENTA) {
            ACTIVOS.put(j.getUUID(), new Evento(tipo, j.blockPosition(), nivel.getGameTime() + 900));
            decir(j, "§cTormenta roja. Poné el traje o buscá techo.");
            return true;
        }
        double angulo = j.getRandom().nextDouble() * Math.PI * 2;
        int lejos = 56 + j.getRandom().nextInt(32);
        int x = j.getBlockX() + (int) (Math.cos(angulo) * lejos), z = j.getBlockZ() + (int) (Math.sin(angulo) * lejos);
        if (!nivel.isLoaded(new BlockPos(x, j.getBlockY(), z))) return false;
        BlockPos pos = new BlockPos(x, nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        if (Sitio.dentro(nivel, pos) || !nivel.getBlockState(pos.below()).getFluidState().isEmpty()) return false;
        String donde = " (x " + pos.getX() + ", z " + pos.getZ() + ", a " + lejos + " m)";
        switch (tipo) {
            case SUMINISTROS -> {
                barril(nivel, pos, "suministros");
                decir(j, "§eWILLE: soltamos un bulto de suministros" + donde + ".");
            }
            case AUXILIO -> {
                barril(nivel, pos, "suministros");
                decir(j, "§eRadio: «...alguien... auxilio...»" + donde + ".");
            }
            case FRAGMENTO -> {
                nivel.setBlockAndUpdate(pos, Contenido.CHATARRA.get().defaultBlockState());
                nivel.setBlockAndUpdate(pos.east(), Contenido.CHATARRA.get().defaultBlockState());
                nivel.setBlockAndUpdate(pos.south(), Contenido.VIGA_OXIDADA.get().defaultBlockState());
                barril(nivel, pos.above(), "restos");
                decir(j, "§eAlgo cayó del cielo" + donde + ".");
            }
            case PATRULLA -> {
                for (int i = 0; i < 3; i++) {
                    var dron = Enemigos.DRON.get().spawn(nivel, pos.offset(i * 2, 3, i), EntitySpawnReason.EVENT);
                    if (dron != null) dron.setTarget(j);
                }
                decir(j, "§cPatrulla de drones de anomalía acercándose" + donde + ".");
            }
            default -> { }
        }
        nivel.playSound(null, j.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
        ACTIVOS.put(j.getUUID(), new Evento(tipo, pos, vence));
        return true;
    }

    private static void barril(ServerLevel nivel, BlockPos pos, String tabla) {
        nivel.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
        if (nivel.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity caja) {
            caja.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, TercerImpacto.id("chests/" + tabla)),
                    nivel.getRandom().nextLong());
        }
    }

    private static void seguir(ServerLevel nivel, ServerPlayer j, Evento e, long ahora) {
        if (e.tipo() == Tipo.TORMENTA) {
            if (ahora >= e.vence()) {
                ACTIVOS.remove(j.getUUID());
                decir(j, "§7La tormenta pasa.");
            } else if (nivel.canSeeSky(j.blockPosition()) && !Ropa.trajeCompleto(j)) {
                j.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
                j.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, false, false));
                nivel.sendParticles(ParticleTypes.CRIMSON_SPORE, j.getX(), j.getY() + 1, j.getZ(), 120, 6, 3, 6, 0);
            }
            return;
        }
        if (ahora >= e.vence()) {
            ACTIVOS.remove(j.getUUID());
            return;
        }
        if (e.tipo() != Tipo.PATRULLA) {
            // Columna de humo para ubicarlo desde lejos.
            nivel.sendParticles(j, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, e.pos().getX() + 0.5, e.pos().getY() + 3,
                    e.pos().getZ() + 0.5, 4, 0.2, 2, 0.2, 0.01);
        }
        if (j.blockPosition().distSqr(e.pos()) > 14 * 14) return;
        ACTIVOS.remove(j.getUUID());
        Progreso.sumar(j, "eventos", 1);
        Progreso.premiar(j, 30, 20);
        if (e.tipo() == Tipo.AUXILIO && nivel.getDifficulty() != Difficulty.PEACEFUL) {
            for (int i = -1; i <= 1; i++) Enemigos.ERRANTE.get().spawn(nivel, e.pos().offset(i * 4, 0, 5), EntitySpawnReason.EVENT);
            decir(j, "§cNo hay nadie. La voz era una grabación... y no estás sola.");
        }
    }

    private static void decir(ServerPlayer j, String texto) {
        j.displayClientMessage(Component.literal(texto), false);
    }

    private Eventos() { }
}
