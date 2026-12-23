package com.tercerimpacto;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.dialogo.Conversaciones;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Rol;

/** Escenario para la prueba automática (solo con la variable de entorno TI_PRUEBA). */
final class Prueba {
    private static final Logger LOG = LogUtils.getLogger();
    private static int ticks;
    private static Personaje ritsuko;

    static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j)) return;
        ServerLevel nivel = (ServerLevel) j.level();
        ticks++;
        j.setData(Datos.EXPOSICION, 0);
        if (ticks == 20) {
            BlockPos base = new BlockPos(j.getBlockX(), 150, j.getBlockZ());
            for (BlockPos p : BlockPos.betweenClosed(base.offset(-9, -1, -9), base.offset(9, 6, 9))) {
                nivel.setBlockAndUpdate(p, p.getY() < base.getY()
                        ? Contenido.ROCA_PETRIFICADA.get().defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            plataforma = base;
            j.teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
            j.setYRot(0);
            j.getAbilities().invulnerable = true;
            nivel.setDayTime(6000);
            int x = -4;
            for (Rol rol : Rol.values()) {
                Personaje p = Contenido.PERSONAJES.get(rol).get()
                        .spawn(nivel, base.offset(x, 0, -3), EntitySpawnReason.COMMAND);
                if (p != null) {
                    p.setNoAi(true);
                    p.setYRot(0);
                    p.setYHeadRot(0);
                    p.setYBodyRot(0);
                }
                if (rol == Rol.RITSUKO) ritsuko = p;
                x += 2;
            }
            nivel.setBlockAndUpdate(base.offset(3, 0, 1), Contenido.BRASERO.get().defaultBlockState());
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                    new ItemStack(Contenido.CIGARRILLO.get(), 16));
        }
        if (ticks > 20 && ticks < 300) j.setData(Datos.CORDURA, 8);
        if (ticks == 620 && ritsuko != null) Conversaciones.abrir(j, ritsuko);
        if (ticks >= 900) recorrido(j, ticks - 900);
    }

    private static final String[] PARADAS = {"desfile", "ruinas", "frontera", "aldea", "nucleo", "embalse", "tunel", "nave"};
    private static final int ESPERA = 500;
    private static BlockPos meta;
    private static BlockPos plataforma;

    /** Visita cada bioma nuevo y marca cuándo sacar la captura. */
    private static void recorrido(ServerPlayer j, int t) {
        int parada = t / ESPERA;
        if (parada >= PARADAS.length) return;
        ServerLevel nivel = (ServerLevel) j.level();
        int fase = t % ESPERA;
        if (fase == 0) {
            j.setGameMode(GameType.SPECTATOR);
            nivel.setDayTime(PARADAS[parada].equals("aldea") ? 12300 : 6000);
            meta = buscar(nivel, PARADAS[parada]);
            LOG.info("PARADA {} en {}", PARADAS[parada], meta);
            if (meta != null) mirar(j, nivel, PARADAS[parada], false);
        }
        if (fase == 120 && meta != null) mirar(j, nivel, PARADAS[parada], true);
        if (fase == ESPERA - 60) LOG.info("ESCENA {}", parada + 5);
    }

    private static BlockPos bioma(ServerLevel nivel, String nombre, BlockPos desde) {
        ResourceKey<Biome> clave = ResourceKey.create(Registries.BIOME, TercerImpacto.id(nombre));
        var hallado = nivel.findClosestBiome3d(b -> b.is(clave), desde, 6400, 32, 64);
        return hallado == null ? null : hallado.getFirst();
    }

    /** El punto más cercano suele ser el borde: busca uno bien metido en el bioma. */
    private static BlockPos adentro(ServerLevel nivel, String nombre, BlockPos p) {
        if (p == null) return null;
        ResourceKey<Biome> clave = ResourceKey.create(Registries.BIOME, TercerImpacto.id(nombre));
        for (int r = 0; r <= 640; r += 32) {
            for (int x = -r; x <= r; x += 32) {
                for (int z = -r; z <= r; z += 32) {
                    BlockPos c = p.offset(x, 0, z);
                    if (nivel.getBiome(c).is(clave) && nivel.getBiome(c.offset(48, 0, 0)).is(clave)
                            && nivel.getBiome(c.offset(-48, 0, 0)).is(clave) && nivel.getBiome(c.offset(0, 0, 48)).is(clave)
                            && nivel.getBiome(c.offset(0, 0, -48)).is(clave)) return c;
                }
            }
        }
        return p;
    }

    private static BlockPos buscar(ServerLevel nivel, String parada) {
        BlockPos origen = new BlockPos(0, 70, 0);
        switch (parada) {
            case "desfile": return plataforma;
            case "ruinas": return bioma(nivel, "ruinas_tokio3", origen);
            case "nucleo": return bioma(nivel, "nucleo_vitrificado", origen);
            case "embalse": {
                BlockPos p = adentro(nivel, "embalse", bioma(nivel, "embalse", origen));
                if (p == null) return null;
                int desvio = Math.floorMod(p.getX() + (int) Math.round(9 * Math.sin(p.getZ() / 31.0)), 56) - 28;
                return p.offset(-desvio, 0, 0);
            }
            case "tunel": {
                BlockPos p = bioma(nivel, "ruinas_tokio3", origen);
                if (p == null) return null;
                return new BlockPos(Math.floorDiv(p.getX(), 80) * 80 + 40, 41, Math.floorDiv(p.getZ(), 80) * 80 + 30);
            }
            case "aldea": {
                BlockPos p = bioma(nivel, "aldea_wille", origen);
                return p == null ? null : p.offset(24, 0, 24);
            }
            case "nave": {
                var generador = nivel.getChunkSource().getGenerator();
                for (int r = 0; r < 12; r++) {
                    for (int x = -r; x <= r; x++) {
                        for (int z = -r; z <= r; z++) {
                            var c = com.tercerimpacto.mundo.Nave.centro(nivel, generador, x, z);
                            if (c.isPresent()) return c.get();
                        }
                    }
                }
                return null;
            }
            default: {
                BlockPos p = bioma(nivel, "bosque_recuperado", origen);
                if (p == null) return null;
                TagKey<Biome> sucio = TagKey.create(Registries.BIOME, TercerImpacto.id("contaminado"));
                for (int d = 0; d < 1200; d += 2) {
                    if (nivel.getBiome(p.offset(d, 0, 0)).is(sucio)) return p.offset(d, 0, 0);
                    if (nivel.getBiome(p.offset(-d, 0, 0)).is(sucio)) return p.offset(-d, 0, 0);
                }
                return p;
            }
        }
    }

    private static void mirar(ServerPlayer j, ServerLevel nivel, String parada, boolean cargado) {
        int x = meta.getX(), z = meta.getZ();
        int suelo = 90;
        if (cargado) {
            nivel.getChunk(x >> 4, z >> 4);
            suelo = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        }
        switch (parada) {
            case "desfile" -> j.connection.teleport(x + 0.5, meta.getY(), z + 1.8, 180, 6);
            case "tunel" -> j.connection.teleport(x + 0.5, 41.0, z + 0.5, 0, 5);
            case "nave" -> j.connection.teleport(x + 48.5, meta.getY() - 24, z + 48.5, 135, -18);
            case "embalse" -> j.connection.teleport(x + 0.5, Math.max(suelo + 12, 74), z - 14.5, 0, 40);
            case "frontera" -> {
                boolean este = !nivel.getBiome(meta.offset(-6, 0, 0)).is(TagKey.create(Registries.BIOME,
                        TercerImpacto.id("contaminado")));
                // Desde el lado rojo mirando hacia el verde.
                j.connection.teleport(x + (este ? 18 : -18), suelo + 8, z - 10, este ? 62 : -62, 16);
            }
            default -> {
                if (cargado) suelo = Math.max(suelo, nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z - 18));
                j.connection.teleport(x + 0.5, suelo + 14, z - 18.5, 0, 28);
            }
        }
    }
}
