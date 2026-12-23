package com.tercerimpacto.mundo;

import java.util.Optional;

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
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.tierra.NaranjoBlock;

/**
 * La nave insignia, única en el mundo, suspendida sobre la aldea. Diseño propio:
 * casi 200 bloques de eslora y cuatro cubiertas habitables unidas por dos escaleras.
 */
public final class Nave {
    public static final int ALTURA = 144;
    /** Separación entre suelos de cubierta. */
    public static final int CUBIERTA = 7;
    private static final int POPA = -96, PROA = 96, MANGA = 26, TECHO = 4 * CUBIERTA;
    /** Tramos de salas a lo largo del pasillo central. */
    private static final int[][] TRAMOS = {{-55, -39}, {-39, -23}, {-23, -7}, {-3, 13}, {13, 29}, {29, 45}, {49, 65}};

    public static Optional<BlockPos> cercana(ServerLevel nivel, BlockPos desde) {
        return Sitio.centro(nivel).map(c -> c.atY(ALTURA));
    }

    /** Embarque (a la bahía de popa) o descenso (a la plaza de la aldea). */
    public static void viajar(ServerPlayer jugadora, boolean subir) {
        ServerLevel nivel = (ServerLevel) jugadora.level();
        Optional<BlockPos> c = Sitio.centro(nivel);
        if (c.isEmpty()) {
            jugadora.displayClientMessage(Component.literal("Sin señal de la nave en este mundo."), false);
            return;
        }
        BlockPos p = c.get();
        jugadora.stopRiding();
        jugadora.fallDistance = 0;
        if (subir) {
            nivel.getChunk((p.getX() - 68) >> 4, p.getZ() >> 4);
            jugadora.teleportTo(p.getX() - 67.5, ALTURA + 1, p.getZ() + 0.5);
        } else {
            nivel.getChunk(p.getX() >> 4, (p.getZ() + 3) >> 4);
            jugadora.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 3.5);
        }
        nivel.playSound(null, jugadora.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
    }

    /** Zumbido grave de los motores al acercarse o al estar dentro. */
    public static void zumbido(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j) || j.tickCount % 70 != 0) return;
        ServerLevel nivel = (ServerLevel) j.level();
        if (j.getY() < ALTURA - 60 || j.getY() > ALTURA + 70) return;
        var c = Sitio.centro(nivel);
        if (c.isPresent() && c.get().atY(j.getBlockY()).distSqr(j.blockPosition()) < 130 * 130) {
            j.level().playSound(null, j.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.AMBIENT, 0.6F, 0.5F);
        }
    }

    static boolean dibujar(Lienzo l, BlockPos o, RandomSource r) {
        Optional<BlockPos> centro = Sitio.centro(l.nivel().getLevel());
        if (centro.isEmpty()) return false;
        BlockPos c = centro.get();
        int du = o.getX() + 8 - c.getX(), dv = o.getZ() + 8 - c.getZ();
        if (Math.abs(du) > 120 || Math.abs(dv) > 90) return false;
        Aldea.principal(new Obra(l, c, o.getX(), o.getZ()));
        Obra nave = new Obra(l, c.atY(ALTURA), o.getX(), o.getZ());
        casco(nave);
        interior(nave);
        return true;
    }

    private static BlockState b(net.neoforged.neoforge.registries.DeferredBlock<? extends Block> bloque) {
        return bloque.get().defaultBlockState();
    }

    /** Media manga del casco en cada punto de la eslora. */
    private static int ancho(int u) {
        if (u > 66) return Math.max(3, MANGA - (u - 66) * (MANGA - 3) / (PROA - 66));
        if (u < -84) return MANGA - (-84 - u) / 2;
        return MANGA;
    }

    private static void casco(Obra o) {
        BlockState casco = b(Contenido.CASCO_NAVE), franja = b(Contenido.CASCO_NAVE_FRANJA), luz = b(Contenido.LUZ_NAVE);
        for (int u = POPA; u <= PROA; u++) {
            int w = ancho(u);
            o.caja(u, -1, -w, u, TECHO, w, Blocks.AIR);
            o.caja(u, -1, -w, u, -1, w, casco);
            o.caja(u, TECHO, -w, u, TECHO, w, casco);
            for (int lado : new int[] {-1, 1}) {
                int v = lado * w;
                // En la proa el costado avanza en diagonal: se rellena el escalón.
                int dentro = lado * Math.min(w, ancho(u + 1));
                o.caja(u, 0, Math.min(v, dentro), u, TECHO, Math.max(v, dentro), casco);
                o.caja(u, 2 * CUBIERTA, v, u, 2 * CUBIERTA, v, franja);
                if (Math.floorMod(u, 8) < 3 && u < 66 && u > -84) {
                    for (int p = 0; p < 4; p++) o.caja(u, p * CUBIERTA + 2, v, u, p * CUBIERTA + 3, v, Blocks.TINTED_GLASS);
                }
            }
            // Vientre escalonado.
            for (int k = 1; k <= 6; k++) {
                int m = w - k * 3;
                if (m > 0 && u > POPA + k * 5 && u < PROA - k * 7) o.caja(u, -1 - k, -m, u, -1 - k, m, k == 3 ? franja : casco);
            }
        }
        o.caja(POPA, 0, -ancho(POPA), POPA, TECHO, ancho(POPA), casco);
        o.caja(PROA, 0, -3, PROA, TECHO, 3, casco);
        o.poner(PROA + 1, 14, 0, luz);
        // Góndolas de motor bajo la popa.
        for (int v : new int[] {-18, -7, 7, 18}) {
            o.caja(POPA - 6, -6, v - 3, -70, -2, v + 3, casco);
            o.caja(POPA - 6, -4, v - 3, -70, -4, v + 3, franja);
            o.caja(POPA - 7, -5, v - 2, POPA - 7, -3, v + 2, luz);
        }
        // Isla de mando sobre la cubierta, mástiles y balizas.
        o.caja(20, TECHO + 1, -10, 48, TECHO + 6, 10, casco);
        o.caja(48, TECHO + 3, -8, 48, TECHO + 4, 8, Blocks.TINTED_GLASS);
        o.caja(26, TECHO + 7, -6, 40, TECHO + 11, 6, casco);
        o.caja(33, TECHO + 12, 0, 33, TECHO + 22, 0, b(Contenido.VIGA_OXIDADA));
        o.poner(33, TECHO + 23, 0, b(Contenido.BALIZA_NERV));
        for (int u = -80; u <= 64; u += 16) {
            o.poner(u, TECHO + 1, -ancho(u), b(Contenido.BALIZA_NERV));
            o.poner(u, TECHO + 1, ancho(u), b(Contenido.BALIZA_NERV));
        }
    }

    private static void interior(Obra o) {
        BlockState muro = b(Contenido.HORMIGON);
        BlockState tubo = b(Contenido.TUBERIA).setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int p = 0; p < 4; p++) {
            int s = p * CUBIERTA;
            // Suelo y pasillo central con dos franjas de tránsito.
            o.caja(-83, s, -25, 66, s, 25, muro);
            o.caja(-55, s, -3, 65, s, 3, b(Contenido.ASFALTO));
            for (int u = -52; u <= 63; u += 6) {
                o.poner(u, s, 0, b(Contenido.LUZ_NAVE));
                o.poner(u, s + 6, -2, b(Contenido.LUZ_NAVE));
                o.poner(u, s + 6, 2, b(Contenido.LUZ_NAVE));
            }
            o.caja(-55, s + 5, -3, 65, s + 5, -3, tubo);
            // Galerías exteriores pegadas a los ventanales.
            for (int lado : new int[] {-1, 1}) {
                for (int u = -52; u <= 63; u += 8) o.poner(u, s, lado * 23, b(Contenido.LUZ_NAVE));
                for (int[] t : TRAMOS) sala(o, t[0], t[1], lado, s);
            }
        }
        for (int p = 0; p < 4; p++) {
            for (int i = 0; i < TRAMOS.length; i++) {
                amueblar(o, p, i, -1);
                amueblar(o, p, i, 1);
            }
        }
        bahia(o);
        puente(o);
        escalera(o, -5);
        escalera(o, 47);
    }

    /** Sala entre el pasillo (v=±4) y la galería exterior (v=±20), con puertas a ambos. */
    private static void sala(Obra o, int u0, int u1, int lado, int s) {
        BlockState muro = b(Contenido.HORMIGON);
        for (int v : new int[] {4, 20}) {
            o.caja(u0, s + 1, lado * v, u1, s + 6, lado * v, muro);
            int m = (u0 + u1) / 2;
            o.caja(m - 1, s + 1, lado * v, m + 1, s + 3, lado * v, Blocks.AIR);
        }
        for (int u : new int[] {u0, u1}) {
            o.caja(u, s + 1, Math.min(lado * 4, lado * 20), u, s + 6, Math.max(lado * 4, lado * 20), muro);
        }
        for (int u = u0 + 4; u < u1; u += 8) {
            o.poner(u, s + 6, lado * 9, b(Contenido.LUZ_NAVE));
            o.poner(u, s + 6, lado * 15, b(Contenido.LUZ_NAVE));
        }
    }

    /** Cada cubierta tiene su función: 0 carga, 1 servicios, 2 vivienda, 3 mando. */
    private static void amueblar(Obra o, int p, int i, int lado) {
        int s = p * CUBIERTA, u0 = TRAMOS[i][0], u1 = TRAMOS[i][1];
        Direction mira = lado > 0 ? Direction.NORTH : Direction.SOUTH;
        switch (p) {
            case 0 -> {
                if (i % 3 == 0) maquinas(o, u0, u1, lado, s);
                else {
                    for (int u = u0 + 2; u <= u1 - 4; u += 5) o.caja(u, s + 1, lado * 9, u + 1, s + 3, lado * 16, Blocks.BARREL);
                    o.cofre(u0 + 2, s + 1, lado * 18, "almacen", mira);
                    o.cofre(u1 - 2, s + 1, lado * 18, "nave", mira);
                }
            }
            case 1 -> {
                if (i == 2 || i == 3) comedor(o, u0, u1, lado, s, mira);
                else if (i == 4 || i == 5) invernadero(o, u0, u1, lado, s);
                else if (i == 1) laboratorio(o, u0, u1, lado, s, mira);
                else camarote(o, u0, u1, lado, s, Blocks.LIGHT_GRAY_WOOL, mira);
            }
            case 2 -> {
                if (i == 6 && lado > 0) celda(o, u0, u1, lado, s);
                else if (i == 0) estanteria(o, u0, u1, lado, s);
                else {
                    // i 1..3 a estribor: Asuka, Mari y Akari.
                    Block manta = lado > 0 && i == 1 ? Blocks.RED_WOOL : lado > 0 && i == 2 ? Blocks.PINK_WOOL
                            : lado > 0 && i == 3 ? Blocks.GREEN_WOOL : lado < 0 && i == 3 ? Blocks.PURPLE_WOOL : Blocks.WHITE_WOOL;
                    camarote(o, u0, u1, lado, s, manta, mira);
                }
            }
            default -> {
                if (i == 6) return; // el puente
                if (i == 0) estanteria(o, u0, u1, lado, s);
                else {
                    mesa(o, u0 + 3, u1 - 3, lado, s);
                    for (int u = u0 + 3; u <= u1 - 3; u += 3) {
                        o.poner(u, s + 1, lado * 19, b(Contenido.CHATARRA));
                        o.poner(u, s + 2, lado * 19, b(Contenido.LUZ_NAVE));
                    }
                    o.cofre(u0 + 2, s + 1, lado * 6, "nave", mira);
                }
            }
        }
    }

    private static void maquinas(Obra o, int u0, int u1, int lado, int s) {
        for (int u = u0 + 3; u <= u1 - 5; u += 6) {
            o.caja(u, s + 1, lado * 9, u + 2, s + 4, lado * 15, b(Contenido.CASCO_NAVE));
            o.caja(u + 1, s + 2, lado * 9, u + 1, s + 3, lado * 15, b(Contenido.CASCO_NAVE_FRANJA));
            o.caja(u + 1, s + 5, lado * 9, u + 1, s + 6, lado * 9, b(Contenido.TUBERIA));
        }
        o.poner(u0 + 2, s + 1, lado * 18, Blocks.ANVIL);
        o.poner(u0 + 3, s + 1, lado * 18, Blocks.CRAFTING_TABLE);
        o.poner(u0 + 4, s + 1, lado * 18, Blocks.BLAST_FURNACE);
    }

    private static void mesa(Obra o, int u0, int u1, int lado, int s) {
        o.caja(u0, s + 1, lado * 11, u1, s + 1, lado * 12, Blocks.SPRUCE_SLAB);
        o.caja(u0, s + 1, lado * 9, u1, s + 1, lado * 9, Blocks.DARK_OAK_STAIRS);
    }

    private static void comedor(Obra o, int u0, int u1, int lado, int s, Direction mira) {
        for (int v = 8; v <= 14; v += 6) {
            o.caja(u0 + 3, s + 1, lado * v, u1 - 3, s + 1, lado * v, Blocks.SPRUCE_SLAB);
            o.caja(u0 + 3, s + 1, lado * (v + 1), u1 - 3, s + 1, lado * (v + 1), Blocks.SPRUCE_STAIRS);
        }
        for (int u = u0 + 2; u <= u0 + 6; u += 2) o.poner(u, s + 1, lado * 18, Blocks.SMOKER);
        o.poner(u0 + 8, s + 1, lado * 18, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        o.cofre(u0 + 10, s + 1, lado * 18, "comedor", mira);
    }

    private static void invernadero(Obra o, int u0, int u1, int lado, int s) {
        for (int v = 7; v <= 17; v += 3) {
            o.caja(u0 + 2, s, lado * v, u1 - 2, s, lado * v, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            o.caja(u0 + 2, s, lado * (v + 1), u1 - 2, s, lado * (v + 1), Blocks.WATER);
            o.caja(u0 + 2, s + 1, lado * v, u1 - 2, s + 1, lado * v,
                    b(Contenido.NARANJO).setValue(NaranjoBlock.EDAD, v % 2 == 0 ? 3 : 1));
            o.caja(u0 + 2, s + 6, lado * v, u1 - 2, s + 6, lado * v, b(Contenido.LAMPARA_UV));
        }
    }

    /** Módulo de contención 4: laboratorio auxiliar y enfermería. */
    private static void laboratorio(Obra o, int u0, int u1, int lado, int s, Direction mira) {
        o.caja(u0 + 2, s + 1, lado * 19, u1 - 2, s + 1, lado * 19, Blocks.SMOOTH_QUARTZ);
        o.poner(u0 + 3, s + 2, lado * 19, Blocks.BREWING_STAND);
        o.poner(u0 + 7, s + 2, lado * 19, Blocks.FLOWER_POT);
        for (int u = u0 + 3; u <= u1 - 4; u += 4) o.caja(u, s + 1, lado * 7, u + 1, s + 1, lado * 9, Blocks.WHITE_WOOL);
        o.caja(u0 + 5, s + 1, lado * 12, u0 + 9, s + 4, lado * 16, Blocks.TINTED_GLASS);
        o.caja(u0 + 6, s + 1, lado * 13, u0 + 8, s + 4, lado * 15, Blocks.AIR);
        o.cofre(u1 - 2, s + 1, lado * 16, "medico", mira);
    }

    private static void camarote(Obra o, int u0, int u1, int lado, int s, Block manta, Direction mira) {
        o.caja(u0 + 8, s + 1, lado * 5, u0 + 8, s + 6, lado * 19, b(Contenido.LONA));
        o.caja(u0 + 8, s + 1, lado * 11, u0 + 8, s + 3, lado * 13, Blocks.AIR);
        for (int u : new int[] {u0 + 2, u0 + 10}) {
            o.caja(u, s + 1, lado * 16, u + 1, s + 1, lado * 18, manta);
            o.cofre(u + 3, s + 1, lado * 19, "almacen", mira);
            o.poner(u + 2, s + 1, lado * 19, Blocks.BARREL);
            o.caja(u, s + 1, lado * 7, u + 3, s + 1, lado * 9, Blocks.GRAY_CARPET);
        }
        o.poner(u0 + 1, s + 1, lado * 12, Blocks.CRAFTING_TABLE);
        o.poner(u1 - 1, s + 1, lado * 12, Blocks.BOOKSHELF);
    }

    private static void estanteria(Obra o, int u0, int u1, int lado, int s) {
        for (int v = 8; v <= 16; v += 4) o.caja(u0 + 3, s + 1, lado * v, u1 - 3, s + 3, lado * v, Blocks.BOOKSHELF);
    }

    /** Celda de aislamiento con luz roja. */
    private static void celda(Obra o, int u0, int u1, int lado, int s) {
        o.caja(u0 + 1, s, lado * 5, u1 - 1, s, lado * 19, b(Contenido.HORMIGON_AGRIETADO));
        o.caja(u0 + 1, s + 1, lado * 11, u1 - 1, s + 6, lado * 11, Blocks.IRON_BARS);
        o.caja(u0 + 7, s + 1, lado * 11, u0 + 8, s + 2, lado * 11, Blocks.AIR);
        o.caja(u0 + 6, s + 1, lado * 18, u0 + 9, s + 1, lado * 18, Blocks.GRAY_CARPET);
        for (int u = u0 + 3; u < u1; u += 5) {
            o.poner(u, s + 5, lado * 15, b(Contenido.VIDRIO_ROJO));
            o.poner(u, s + 6, lado * 15, b(Contenido.BALIZA_NERV));
        }
    }

    /** Bahía de lanzamiento: toda la popa de la cubierta inferior. */
    private static void bahia(Obra o) {
        o.caja(-83, 1, -25, -56, 2 * CUBIERTA - 1, 25, Blocks.AIR);
        o.caja(-83, CUBIERTA, -25, -56, CUBIERTA, 25, Blocks.AIR);
        o.caja(-83, 0, -25, -56, 0, 25, b(Contenido.ASFALTO));
        for (int v : new int[] {-10, 10}) o.caja(-83, 0, v, -56, 0, v, b(Contenido.ASFALTO_RAYADO));
        o.poner(-72, 0, 0, b(Contenido.ASCENSOR));
        for (int u = -80; u <= -58; u += 7) {
            for (int v : new int[] {-20, 0, 20}) o.poner(u, 2 * CUBIERTA, v, b(Contenido.LUZ_NAVE));
            o.poner(u, 1, -12, b(Contenido.BALIZA_NERV));
            o.poner(u, 1, 12, b(Contenido.BALIZA_NERV));
        }
        o.caja(-80, 1, -22, -74, 2, -18, Blocks.BARREL);
        o.cofre(-66, 1, 20, "nave", Direction.NORTH);
        o.cofre(-62, 1, 20, "almacen", Direction.NORTH);
    }

    /** Puente de mando: proa de la cubierta superior, con gran ventanal. */
    private static void puente(Obra o) {
        int s = 3 * CUBIERTA;
        o.caja(46, s + 1, -22, 72, s + 6, 22, Blocks.AIR);
        o.caja(46, s, -22, 72, s, 22, b(Contenido.CASCO_NAVE));
        for (int u = 67; u <= 80; u++) {
            int w = ancho(u);
            o.caja(u, s + 2, -w, u, s + 5, -w, Blocks.TINTED_GLASS);
            o.caja(u, s + 2, w, u, s + 5, w, Blocks.TINTED_GLASS);
            o.caja(u, s, -w + 1, u, s, w - 1, b(Contenido.CASCO_NAVE));
        }
        for (int v = -15; v <= 15; v += 5) {
            o.poner(66, s + 1, v, b(Contenido.CHATARRA));
            o.poner(66, s + 2, v, b(Contenido.LUZ_NAVE));
            o.poner(64, s + 1, v, Blocks.DARK_OAK_STAIRS);
        }
        o.caja(53, s + 1, -4, 56, s + 1, 4, b(Contenido.CASCO_NAVE_FRANJA));
        for (int u = 50; u <= 70; u += 7) {
            o.poner(u, s + 6, -10, b(Contenido.LUZ_NAVE));
            o.poner(u, s + 6, 10, b(Contenido.LUZ_NAVE));
        }
    }

    private static void escalera(Obra o, int u) {
        o.caja(u, 1, -3, u, TECHO - 1, -3, b(Contenido.CASCO_NAVE));
        o.caja(u, 1, -2, u, 3 * CUBIERTA + 1, -2,
                Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
    }

    private Nave() { }
}
