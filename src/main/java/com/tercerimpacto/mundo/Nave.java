package com.tercerimpacto.mundo;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.tierra.NaranjoBlock;

/**
 * La nave insignia, suspendida sobre la primera aldea, con tres cubiertas
 * habitables. Diseño propio. Debajo, en el suelo, la aldea principal.
 */
public final class Nave {
    public static final int ALTURA = 144;
    private static final int CELDA = 384;
    private static final Map<String, Optional<BlockPos>> CENTROS = new ConcurrentHashMap<>();

    /** Centro de la nave de la celda, si en ella hay una aldea. */
    public static Optional<BlockPos> centro(ServerLevel nivel, ChunkGenerator generador, int celdaX, int celdaZ) {
        return CENTROS.computeIfAbsent(nivel.getSeed() + ":" + celdaX + ":" + celdaZ, clave -> {
            var muestreo = nivel.getChunkSource().randomState().sampler();
            var aldea = Lienzo.bioma("aldea_wille");
            for (int i = 1; i <= 5; i++) {
                for (int j = 1; j <= 5; j++) {
                    int x = celdaX * CELDA + i * 64, z = celdaZ * CELDA + j * 64;
                    if (generador.getBiomeSource().getNoiseBiome(x >> 2, 20, z >> 2, muestreo).is(aldea)) {
                        return Optional.of(new BlockPos(x, ALTURA, z));
                    }
                }
            }
            return Optional.empty();
        });
    }

    public static Optional<BlockPos> cercana(ServerLevel nivel, BlockPos desde) {
        var generador = nivel.getChunkSource().getGenerator();
        int bx = Math.floorDiv(desde.getX(), CELDA), bz = Math.floorDiv(desde.getZ(), CELDA);
        for (int r = 0; r < 14; r++) {
            Optional<BlockPos> mejor = Optional.empty();
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
                    var c = centro(nivel, generador, bx + x, bz + z);
                    if (c.isPresent() && (mejor.isEmpty() || c.get().distSqr(desde) < mejor.get().distSqr(desde))) mejor = c;
                }
            }
            if (mejor.isPresent()) return mejor;
        }
        return Optional.empty();
    }

    /** Embarque (a la bahía 2) o descenso (a la plaza de la aldea). */
    public static void viajar(ServerPlayer jugadora, boolean subir) {
        ServerLevel nivel = (ServerLevel) jugadora.level();
        Optional<BlockPos> c = cercana(nivel, jugadora.blockPosition());
        if (c.isEmpty()) {
            jugadora.displayClientMessage(Component.literal("Sin señal de la nave en este mundo."), false);
            return;
        }
        BlockPos p = c.get();
        jugadora.stopRiding();
        jugadora.fallDistance = 0;
        if (subir) {
            nivel.getChunk((p.getX() - 30) >> 4, p.getZ() >> 4);
            jugadora.teleportTo(p.getX() - 29.5, ALTURA + 1, p.getZ() + 0.5);
        } else {
            nivel.getChunk(p.getX() >> 4, (p.getZ() + 3) >> 4);
            int y = nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ() + 3);
            jugadora.teleportTo(p.getX() + 0.5, y, p.getZ() + 3.5);
        }
        nivel.playSound(null, jugadora.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    /** Zumbido grave de los motores al acercarse. */
    public static void zumbido(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j) || j.tickCount % 70 != 0) return;
        ServerLevel nivel = (ServerLevel) j.level();
        if (j.getY() < ALTURA - 60 || j.getY() > ALTURA + 50) return;
        var c = centro(nivel, nivel.getChunkSource().getGenerator(),
                Math.floorDiv(j.getBlockX(), CELDA), Math.floorDiv(j.getBlockZ(), CELDA));
        if (c.isPresent() && c.get().distSqr(j.blockPosition()) < 110 * 110) {
            j.level().playSound(null, j.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.AMBIENT, 0.9F, 0.5F);
        }
    }

    static boolean dibujar(Lienzo l, BlockPos o, RandomSource r) {
        ServerLevel nivel = l.nivel().getLevel();
        int celdaX = Math.floorDiv(o.getX(), CELDA), celdaZ = Math.floorDiv(o.getZ(), CELDA);
        boolean puso = false;
        for (int cx = celdaX - 1; cx <= celdaX + 1; cx++) {
            for (int cz = celdaZ - 1; cz <= celdaZ + 1; cz++) {
                Optional<BlockPos> centro = centro(nivel, l.generador(), cx, cz);
                if (centro.isEmpty()) continue;
                BlockPos c = centro.get();
                if (Math.abs(o.getX() + 8 - c.getX()) > 64 || Math.abs(o.getZ() + 8 - c.getZ()) > 40) continue;
                exterior(new Obra(l, c, o.getX(), o.getZ()));
                interior(new Obra(l, c, o.getX(), o.getZ()));
                int suelo = l.terreno(c.getX(), c.getZ());
                Aldea.principal(new Obra(l, new BlockPos(c.getX(), suelo, c.getZ()), o.getX(), o.getZ()));
                puso = true;
            }
        }
        return puso;
    }

    private static BlockState b(net.neoforged.neoforge.registries.DeferredBlock<? extends Block> bloque) {
        return bloque.get().defaultBlockState();
    }

    private static void exterior(Obra o) {
        BlockState casco = b(Contenido.CASCO_NAVE), franja = b(Contenido.CASCO_NAVE_FRANJA), luz = b(Contenido.LUZ_NAVE);
        // Caja principal, con franja roja y ventanales por cubierta.
        o.caja(-41, -1, -14, 24, -1, 14, casco);
        o.caja(-41, 18, -14, 24, 18, 14, casco);
        for (int v : new int[] {-14, 14}) {
            o.caja(-41, 0, v, 24, 17, v, casco);
            o.caja(-41, 11, v, 24, 11, v, franja);
            for (int u = -36; u <= 20; u += 6) {
                for (int h = 2; h <= 14; h += 6) o.caja(u, h, v, u + 2, h + 1, v, Blocks.TINTED_GLASS);
            }
        }
        o.caja(-41, 0, -14, -41, 17, 14, casco);
        // Vientre escalonado y quilla.
        for (int k = 1; k <= 5; k++) o.caja(-41 + k * 4, -1 - k, -14 + k * 2, 24 - k * 2, -1 - k, 14 - k * 2, casco);
        o.caja(-18, -13, -1, 8, -7, 1, casco);
        o.caja(-18, -13, -1, 8, -13, 1, franja);
        // Proa afilada.
        for (int u = 25; u <= 54; u++) {
            int m = Math.max(0, (54 - u) * 14 / 30);
            int bajo = -1 - m / 3, alto = 3 + m;
            o.caja(u, bajo, -m, u, alto, m, casco);
            o.caja(u, 5 < alto ? 5 : alto, -m, u, 5 < alto ? 5 : alto, m, franja);
        }
        o.poner(55, 0, 0, luz);
        // Barquillas de motor unidas por alas.
        for (int lado : new int[] {-1, 1}) {
            int v = lado * 23;
            o.caja(-44, 4, v - 3, -10, 10, v + 3, casco);
            o.caja(-44, 7, v - 3, -10, 7, v + 3, franja);
            o.caja(-45, 5, v - 2, -45, 9, v + 2, luz);
            o.caja(-32, 7, Math.min(lado * 15, lado * 19), -22, 7, Math.max(lado * 15, lado * 19), casco);
        }
        // Torre de mando y mástil.
        o.caja(-34, 19, -5, -20, 23, 5, casco);
        o.caja(-32, 24, -3, -24, 27, 3, casco);
        o.caja(-24, 25, -3, -24, 26, 3, luz);
        o.caja(-29, 28, 0, -29, 36, 0, b(Contenido.VIGA_OXIDADA));
        o.poner(-29, 37, 0, b(Contenido.BALIZA_NERV));
    }

    /** Tabique de una sala con su puerta hacia el pasillo. */
    private static void sala(Obra o, int u0, int u1, int lado, int piso) {
        BlockState muro = b(Contenido.HORMIGON);
        o.caja(u0, piso + 1, lado * 3, u1, piso + 5, lado * 3, muro);
        o.caja(u0, piso + 1, Math.min(lado * 3, lado * 13), u0, piso + 5, Math.max(lado * 3, lado * 13), muro);
        o.caja(u1, piso + 1, Math.min(lado * 3, lado * 13), u1, piso + 5, Math.max(lado * 3, lado * 13), muro);
        int medio = (u0 + u1) / 2;
        o.caja(medio, piso + 1, lado * 3, medio + 1, piso + 3, lado * 3, Blocks.AIR);
        o.caja(medio - 3, piso + 6, lado * 8, medio - 3, piso + 6, lado * 8, b(Contenido.LUZ_NAVE));
        o.caja(medio + 4, piso + 6, lado * 8, medio + 4, piso + 6, lado * 8, b(Contenido.LUZ_NAVE));
    }

    private static void camarote(Obra o, int u0, int lado, int piso, Block manta) {
        o.caja(u0 + 2, piso + 1, lado * 12, u0 + 2, piso + 1, lado * 10, manta);
        o.poner(u0 + 2, piso + 1, lado * 13, Blocks.BARREL);
        o.cofre(u0 + 5, piso + 1, lado * 13, "almacen", lado > 0 ? Direction.NORTH : Direction.SOUTH);
        o.poner(u0 + 7, piso + 1, lado * 13, Blocks.CRAFTING_TABLE);
        o.poner(u0 + 8, piso + 1, lado * 13, Blocks.BOOKSHELF);
        o.caja(u0 + 4, piso + 1, lado * 6, u0 + 9, piso + 1, lado * 9, Blocks.GRAY_CARPET);
    }

    private static void interior(Obra o) {
        o.caja(-40, 0, -13, 24, 17, 13, Blocks.AIR);
        for (int piso : new int[] {0, 6, 12}) {
            o.caja(-40, piso, -13, 24, piso, 13, b(Contenido.HORMIGON));
            o.caja(-40, piso, -2, 24, piso, 2, b(Contenido.ASFALTO));
            for (int u = -36; u <= 22; u += 7) o.poner(u, piso, 0, b(Contenido.LUZ_NAVE));
            o.caja(-23, piso + 5, -2, 23, piso + 5, -2, b(Contenido.TUBERIA)
                    .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        // Bahía de lanzamiento 2: toda la popa de la cubierta inferior.
        o.caja(-40, 0, -13, -24, 0, 13, b(Contenido.ASFALTO));
        o.caja(-40, 0, -8, -24, 0, -8, b(Contenido.ASFALTO_RAYADO));
        o.caja(-40, 0, 8, -24, 0, 8, b(Contenido.ASFALTO_RAYADO));
        o.poner(-32, 0, 0, b(Contenido.ASCENSOR));
        for (int v : new int[] {-12, 12}) {
            o.poner(-38, 1, v, b(Contenido.BALIZA_NERV));
            o.poner(-26, 1, v, b(Contenido.BALIZA_NERV));
        }
        o.caja(-38, 1, -4, -35, 2, -3, Blocks.BARREL);
        o.cofre(-36, 1, 5, "nave", Direction.NORTH);

        // Cubierta inferior: almacenes y conductos de ventilación.
        for (int lado : new int[] {-1, 1}) {
            int[][] tramos = {{-23, -8}, {-7, 8}, {9, 23}};
            for (int[] t : tramos) {
                sala(o, t[0], t[1], lado, 0);
                for (int u = t[0] + 2; u <= t[1] - 2; u += 4) {
                    o.caja(u, 1, lado * 6, u, 3, lado * 9, Blocks.BARREL);
                }
                o.cofre(t[0] + 3, 1, lado * 5, "almacen", Direction.EAST);
            }
            // Conducto oscuro pegado al casco, por detrás de todas las salas.
            o.caja(-23, 1, lado * 11, 22, 2, lado * 11, b(Contenido.CASCO_NAVE));
            o.caja(-23, 3, Math.min(lado * 11, lado * 13), 22, 3, Math.max(lado * 11, lado * 13), b(Contenido.CASCO_NAVE));
            o.caja(-23, 1, lado * 12, 23, 2, lado * 13, Blocks.AIR);
            for (int u = -15; u <= 16; u += 15) o.caja(u, 1, lado * 11, u, 1, lado * 11, Blocks.AIR);
        }

        // Cubierta media: comedor, módulos 4, 5 y 6, y celda de aislamiento.
        sala(o, -23, -8, 1, 6);
        for (int u = -20; u <= -12; u += 4) {
            o.caja(u, 7, 6, u, 7, 10, Blocks.SPRUCE_SLAB);
            o.caja(u - 1, 7, 6, u - 1, 7, 10, Blocks.SPRUCE_STAIRS);
        }
        o.cofre(-10, 7, 12, "comedor", Direction.NORTH);
        o.poner(-12, 7, 12, Blocks.SMOKER);
        o.poner(-13, 7, 12, Blocks.WATER_CAULDRON.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        sala(o, -23, -8, -1, 6); // Módulo de contención 4: laboratorio auxiliar.
        o.caja(-21, 7, -12, -10, 7, -12, Blocks.SMOOTH_QUARTZ);
        o.poner(-20, 8, -12, Blocks.BREWING_STAND);
        o.poner(-16, 8, -12, Blocks.FLOWER_POT);
        o.caja(-18, 7, -9, -14, 9, -7, Blocks.TINTED_GLASS);
        o.caja(-17, 7, -8, -15, 9, -8, Blocks.AIR);
        o.cofre(-10, 7, -6, "nave", Direction.WEST);
        for (int[] t : new int[][] {{-7, 8}, {9, 23}}) { // Módulos 5 y 6: invernadero.
            sala(o, t[0], t[1], -1, 6);
            for (int v = -12; v <= -5; v += 3) {
                o.caja(t[0] + 2, 6, v, t[1] - 2, 6, v, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                o.caja(t[0] + 2, 6, v + 1, t[1] - 2, 6, v + 1, Blocks.WATER);
                o.caja(t[0] + 2, 7, v, t[1] - 2, 7, v, b(Contenido.NARANJO).setValue(NaranjoBlock.EDAD, v == -9 ? 3 : 1));
                o.caja(t[0] + 2, 11, v, t[1] - 2, 11, v, b(Contenido.LAMPARA_UV));
            }
        }
        sala(o, -7, 8, 1, 6);
        o.caja(-5, 7, 8, 6, 9, 10, Blocks.BARREL);
        sala(o, 9, 23, 1, 6); // Celda de aislamiento.
        o.caja(10, 6, 4, 22, 6, 13, b(Contenido.HORMIGON_AGRIETADO));
        o.caja(13, 7, 7, 13, 10, 13, Blocks.IRON_BARS);
        o.caja(19, 7, 7, 19, 10, 13, Blocks.IRON_BARS);
        o.caja(14, 7, 7, 18, 10, 7, Blocks.IRON_BARS);
        o.caja(16, 7, 7, 16, 8, 7, Blocks.AIR);
        o.caja(15, 7, 12, 17, 7, 12, Blocks.GRAY_CARPET);
        for (int u = 11; u <= 21; u += 5) {
            o.poner(u, 11, 8, b(Contenido.VIDRIO_ROJO));
            o.poner(u, 12, 8, b(Contenido.BALIZA_NERV));
        }

        // Cubierta superior: ala residencial, camarote de Misato y mando.
        sala(o, -23, -8, 1, 12);
        camarote(o, -23, 1, 12, Blocks.RED_WOOL); // Asuka
        sala(o, -7, 8, 1, 12);
        camarote(o, -7, 1, 12, Blocks.PINK_WOOL); // Mari
        sala(o, -7, 8, -1, 12);
        camarote(o, -7, -1, 12, Blocks.PURPLE_WOOL); // Misato
        sala(o, -23, -8, -1, 12);
        camarote(o, -23, -1, 12, Blocks.LIGHT_GRAY_WOOL);
        o.caja(10, 12, -13, 24, 12, 13, b(Contenido.CASCO_NAVE));
        for (int v = -9; v <= 9; v += 3) {
            o.poner(20, 13, v, b(Contenido.CHATARRA));
            o.poner(20, 14, v, b(Contenido.LUZ_NAVE));
            o.poner(18, 13, v, Blocks.DARK_OAK_STAIRS);
        }
        o.caja(13, 13, -3, 15, 13, 3, b(Contenido.CASCO_NAVE_FRANJA));
        o.caja(24, 14, -12, 24, 16, 12, Blocks.TINTED_GLASS);

        // Escalera que une las tres cubiertas.
        o.caja(-22, 1, -3, -22, 17, -3, b(Contenido.CASCO_NAVE));
        o.caja(-22, 1, -2, -22, 13, -2, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
    }

    private Nave() { }
}
