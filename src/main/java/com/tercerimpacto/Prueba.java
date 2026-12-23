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

    private static final String[] PARADAS = {"desfile", "celular", "puesto", "aldea", "invernadero", "boveda", "vehiculos", "nave"};
    private static final int ESPERA = 500;
    private static BlockPos meta;
    private static BlockPos plataforma;

    /** Visita cada bioma nuevo y marca cuándo sacar la captura. */
    private static void recorrido(ServerPlayer j, int t) {
        int parada = t / ESPERA;
        if (parada >= PARADAS.length) return;
        ServerLevel nivel = (ServerLevel) j.level();
        int fase = t % ESPERA;
        String nombre = PARADAS[parada];
        if (fase == 0) {
            j.setGameMode(GameType.SPECTATOR);
            nivel.setDayTime(nombre.equals("aldea") ? 12300 : 6000);
            meta = buscar(nivel, nombre);
            LOG.info("PARADA {} en {}", nombre, meta);
            if (meta != null) mirar(j, nivel, nombre, false);
        }
        if (fase == 120 && meta != null) mirar(j, nivel, nombre, true);
        if (fase == 100 && nombre.equals("celular")) {
            j.getInventory().placeItemBackInInventory(new ItemStack(Contenido.CELULAR.get()));
            com.tercerimpacto.celular.Celular.abrir(j);
        }
        if (fase == 200 && nombre.equals("vehiculos") && meta != null) {
            BlockPos p = plataforma.offset(-4, 0, 3);
            Contenido.TODOTERRENO.get().spawn(nivel, p, EntitySpawnReason.COMMAND);
            var v = com.tercerimpacto.vehiculo.Vtol.enviar(j);
            if (v != null) v.snapTo(plataforma.getX() + 3, plataforma.getY() + 3, plataforma.getZ() - 3, 45, 0);
            var asuka = com.tercerimpacto.npc.Registro.traer(nivel, Rol.ASUKA, plataforma.offset(0, 0, 3));
            if (asuka != null) asuka.ordenar(j, com.tercerimpacto.npc.Registro.Modo.SEGUIR);
        }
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
            case "desfile", "celular", "vehiculos": return plataforma;
            case "puesto": {
                BlockPos p = adentro(nivel, "paramo_rojo", bioma(nivel, "paramo_rojo", origen));
                if (p == null) return null;
                nivel.getChunk(p.getX() >> 4, p.getZ() >> 4);
                return new BlockPos(p.getX(), nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()), p.getZ());
            }
            case "boveda": {
                BlockPos p = adentro(nivel, "paramo_rojo", bioma(nivel, "paramo_rojo", origen));
                if (p == null) return null;
                int bx = Math.floorDiv(p.getX(), 80), bz = Math.floorDiv(p.getZ(), 80);
                for (int a = -2; a <= 2; a++) {
                    for (int b = -2; b <= 2; b++) {
                        BlockPos cofre = new BlockPos((bx + a) * 80 + 33, 41, (bz + b) * 80 + 35);
                        nivel.getChunk(cofre.getX() >> 4, cofre.getZ() >> 4);
                        if (nivel.getBlockState(cofre).is(Blocks.CHEST)) return cofre;
                    }
                }
                return null;
            }
            default: return com.tercerimpacto.mundo.Nave.cercana(nivel, origen).orElse(null);
        }
    }

    private static void mirar(ServerPlayer j, ServerLevel nivel, String parada, boolean cargado) {
        int x = meta.getX(), z = meta.getZ();
        switch (parada) {
            case "puesto" -> {
                if (cargado) com.tercerimpacto.mundo.Puesto.construir(nivel, meta);
                j.connection.teleport(x + 3.5, meta.getY() + 0.3, z + 2.5, 130, 18);
            }
            case "boveda" -> j.connection.teleport(x + 4.8, 41.2, z + 0.5, 90, 18);
            case "invernadero" -> j.connection.teleport(x + 0.5, meta.getY() + 8, z - 3.5, 160, 28);
            case "nave" -> j.connection.teleport(x + 60.5, meta.getY() - 24, z + 60.5, 135, -18);
            case "aldea" -> {
                int y = 80;
                if (cargado) {
                    nivel.getChunk(x >> 4, z >> 4);
                    // Altura del terreno sin contar la nave que flota encima.
                    y = nivel.getChunkSource().getGenerator().getBaseHeight(x - 24, z + 28,
                            Heightmap.Types.WORLD_SURFACE_WG, nivel, nivel.getChunkSource().randomState());
                }
                j.connection.teleport(x - 24.5, y + 15, z + 28.5, -135, 26);
            }
            case "vehiculos" -> j.connection.teleport(meta.getX() + 0.5, meta.getY() + 2, meta.getZ() + 12.5, 180, 14);
            default -> j.connection.teleport(x + 0.5, meta.getY(), z + 1.8, 180, 6);
        }
    }
}
