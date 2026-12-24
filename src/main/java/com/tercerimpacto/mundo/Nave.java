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
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Contenido;

/**
 * El arca aérea, única en el mundo, suspendida sobre la aldea. Sigue los planos
 * de la jugadora: casi mil bloques de eslora y cinco cubiertas habitables.
 * u crece hacia la proa (este); v hacia estribor (sur); h=0 es el hangar ventral.
 */
public final class Nave {
    public static final int ALTURA = 144;
    /** Separación entre suelos de cubierta. */
    public static final int CUBIERTA = 7;
    private static final int POPA = -430, CUERPO = -360, FRENTE = 270, PROA = 510;
    private static final int MANGA = 40, TECHO = 5 * CUBIERTA;

    /** Desplazamientos de las piezas que se repiten a lo largo del casco. */
    private static final int[] ALAS = {-200, 0, 210}, TORRES = {-230, 0, 180}, QUILLAS = {-240, 0, 200};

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
            nivel.getChunk((p.getX() - 15) >> 4, p.getZ() >> 4);
            jugadora.teleportTo(p.getX() - 14.5, ALTURA + 1, p.getZ() + 0.5);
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
        if (j.getY() < ALTURA - 60 || j.getY() > ALTURA + 100) return;
        var c = Sitio.centro(nivel);
        if (c.isPresent() && c.get().atY(j.getBlockY()).distSqr(j.blockPosition()) < 540 * 540) {
            j.level().playSound(null, j.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.AMBIENT, 0.6F, 0.5F);
        }
    }

    static boolean dibujar(Lienzo l, BlockPos o, RandomSource r) {
        Optional<BlockPos> centro = Sitio.centro(l.nivel().getLevel());
        if (centro.isEmpty()) return false;
        BlockPos c = centro.get();
        int du = o.getX() + 8 - c.getX(), dv = o.getZ() + 8 - c.getZ();
        if (du < -490 || du > 540 || Math.abs(dv) > 170) return false;
        if (Math.abs(du) <= 80 && Math.abs(dv) <= 72) Aldea.principal(new Obra(l, c, o.getX(), o.getZ()));
        Obra n = new Obra(l, c.atY(ALTURA), o.getX(), o.getZ());
        casco(n);
        proa(n);
        popa(n.mover(-180));
        for (int d : ALAS) alas(n.mover(d));
        cubiertaDeVuelo(n);
        for (int d : TORRES) ciudadela(n.mover(d));
        for (int d : QUILLAS) quilla(n.mover(d));
        interior(n);
        return true;
    }

    private static BlockState b(net.neoforged.neoforge.registries.DeferredBlock<? extends Block> bloque) {
        return bloque.get().defaultBlockState();
    }

    private static BlockState de(Block bloque) {
        return bloque.defaultBlockState();
    }

    /** Media manga del casco en cada punto de la eslora. */
    private static int ancho(int u) {
        if (u > FRENTE) {
            double t = (u - FRENTE) / (double) (PROA - FRENTE);
            return Math.max(2, (int) Math.round(MANGA * Math.sqrt(Math.max(0, 1 - t * t))));
        }
        if (u < CUERPO) return MANGA - (CUERPO - u) * 16 / (CUERPO - POPA);
        return MANGA;
    }

    /** Barra recta entre dos puntos, de grosor 1 (celosías, cables y grúas). */
    private static void barra(Obra o, int u0, int h0, int v0, int u1, int h1, int v1, BlockState estado) {
        int pasos = Math.max(1, Math.max(Math.abs(u1 - u0), Math.max(Math.abs(h1 - h0), Math.abs(v1 - v0))));
        for (int i = 0; i <= pasos; i++) {
            o.poner(u0 + (u1 - u0) * i / pasos, h0 + (h1 - h0) * i / pasos, v0 + (v1 - v0) * i / pasos, estado);
        }
    }

    /** Motor cilíndrico a lo largo de la eslora, con toma luminosa al frente. */
    private static void motor(Obra o, int u0, int u1, int h, int v, int radio) {
        for (int dh = -radio; dh <= radio; dh++) {
            for (int dv = -radio; dv <= radio; dv++) {
                int d = dh * dh + dv * dv;
                if (d > radio * radio + radio) continue;
                boolean borde = d > (radio - 1) * (radio - 1);
                if (borde) {
                    o.caja(u0, h + dh, v + dv, u1, h + dh, v + dv, b(Contenido.CASCO_NAVE));
                    for (int u = u0 + 5; u < u1; u += 9) o.poner(u, h + dh, v + dv, b(Contenido.VIGA_OXIDADA));
                    o.poner(u1, h + dh, v + dv, b(Contenido.LAMPARA_UV));
                } else {
                    o.poner(u0, h + dh, v + dv, d < 4 ? b(Contenido.LUZ_NAVE) : de(Blocks.BLACK_CONCRETE));
                    o.poner(u1 - 2, h + dh, v + dv, (Math.abs(dh) <= 1 || Math.abs(dv) <= 1) && d > 3
                            ? b(Contenido.VIGA_OXIDADA) : d <= 3 ? b(Contenido.CASCO_NAVE) : de(Blocks.BLACK_CONCRETE));
                }
            }
        }
    }

    /** Cuerpo cerrado: costados con ventanales, vientre escalonado y suelos de las cinco cubiertas. */
    private static void casco(Obra o) {
        BlockState casco = b(Contenido.CASCO_NAVE), franja = b(Contenido.CASCO_NAVE_FRANJA);
        for (int u = POPA; u <= FRENTE; u++) {
            int w = ancho(u);
            o.caja(u, -1, -w, u, -1, w, casco);
            o.caja(u, TECHO, -w, u, TECHO, w, casco);
            for (int lado : new int[] {-1, 1}) {
                int v = lado * w, dentro = lado * Math.min(w, ancho(u - 1));
                o.caja(u, 0, Math.min(v, dentro), u, TECHO, Math.max(v, dentro), casco);
                o.caja(u, 2 * CUBIERTA, v, u, 2 * CUBIERTA, v, franja);
                if (Math.floorMod(u, 10) < 3) {
                    for (int p = 1; p < 5; p++) o.caja(u, p * CUBIERTA + 2, v, u, p * CUBIERTA + 3, v, Blocks.TINTED_GLASS);
                }
                // Contrafuertes del costado.
                if (Math.floorMod(u, 24) == 0) o.caja(u, -3, lado * (w + 1), u + 1, TECHO - 2, lado * (w + 1), casco);
            }
            for (int k = 1; k <= 8; k++) {
                int m = w - k * 4;
                if (m > 0 && u > POPA + k * 6) o.caja(u, -1 - k, -m, u, -1 - k, m, k == 4 ? franja : casco);
            }
        }
        // Mamparo de proa, con las dos salidas al hangar.
        o.caja(FRENTE, 0, -MANGA, FRENTE, TECHO, MANGA, casco);
        for (int lado : new int[] {-1, 1}) {
            o.caja(FRENTE, CUBIERTA + 1, lado * 11, FRENTE, CUBIERTA + 4, lado * 13, Blocks.AIR);
        }
        // Mamparo de popa.
        o.caja(POPA, 0, -ancho(POPA), POPA, TECHO, ancho(POPA), casco);
    }

    /** Proa de costillas: hangar abierto, espina con aletas y tajamar. */
    private static void proa(Obra o) {
        BlockState hueso = de(Blocks.SMOOTH_QUARTZ), viga = b(Contenido.VIGA_OXIDADA);
        int suelo = CUBIERTA;
        for (int u = FRENTE + 1; u <= PROA - 8; u++) {
            int w = ancho(u);
            o.caja(u, suelo - 1, -w, u, suelo - 1, w, b(Contenido.CASCO_NAVE));
            o.caja(u, suelo, -w + 1, u, suelo, w - 1, b(Contenido.ASFALTO));
            o.poner(u, suelo + 1, -w, Blocks.IRON_BARS);
            o.poner(u, suelo + 1, w, Blocks.IRON_BARS);
            o.poner(u, suelo, 0, u % 4 < 2 ? de(Blocks.YELLOW_CONCRETE) : b(Contenido.ASFALTO));
            for (int k = 1; k <= 6; k++) {
                int m = w - k * 4;
                if (m > 0) o.caja(u, suelo - 1 - k, -m, u, suelo - 1 - k, m, b(Contenido.CASCO_NAVE));
            }
        }
        // Costillas en arco, cada 14 bloques.
        for (int u = FRENTE + 10; u <= PROA - 16; u += 14) {
            int w = ancho(u), alto = alturaEspina(u) - suelo;
            int antesV = w, antesH = suelo - 6;
            for (int g = 0; g <= 180; g += 6) {
                double rad = Math.toRadians(g);
                int v = (int) Math.round(w * Math.cos(rad));
                int h = suelo + (int) Math.round(alto * Math.sin(rad));
                for (int du = 0; du <= 2; du++) barra(o, u + du, antesH, antesV, u + du, h, v, hueso);
                antesV = v;
                antesH = h;
            }
            // Aleta dorsal.
            for (int k = 0; k <= 8; k++) o.caja(u - k / 2, suelo + alto + k, -1, u + 4 - k, suelo + alto + k, 1, hueso);
            o.poner(u, suelo + 1, -w + 2, Blocks.LANTERN);
            o.poner(u, suelo + 1, w - 2, Blocks.LANTERN);
        }
        // Largueros que unen las costillas.
        for (int u = FRENTE; u < PROA - 8; u++) {
            barra(o, u, alturaEspina(u), 0, u + 1, alturaEspina(u + 1), 0, hueso);
            for (int lado : new int[] {-1, 1}) {
                barra(o, u, suelo + (alturaEspina(u) - suelo) * 7 / 10, lado * ancho(u) * 7 / 10,
                        u + 1, suelo + (alturaEspina(u + 1) - suelo) * 7 / 10, lado * ancho(u + 1) * 7 / 10, viga);
            }
        }
        // Morro macizo en punta.
        for (int u = PROA - 24; u <= PROA + 6; u++) {
            int m = Math.max(0, (PROA + 6 - u) * 14 / 30);
            o.caja(u, suelo - 1 - m / 2, -m, u, suelo + 2 + m / 3, m, hueso);
        }
        // Tajamar ventral que baja hacia delante.
        for (int u = PROA - 90; u <= PROA; u++) {
            int bajo = -4 - (u - PROA + 90) * 28 / 90;
            o.caja(u, bajo, -1, u, suelo - 2, 1, hueso);
            o.caja(u, bajo, -1, u, bajo + 3, 1, b(Contenido.CASCO_NAVE_FRANJA));
        }
        // Grúas amarillas del hangar.
        for (int u : new int[] {FRENTE + 35, FRENTE + 90, FRENTE + 140}) {
            int v = u == FRENTE + 90 ? -12 : 12;
            o.caja(u, suelo + 1, v, u + 1, suelo + 16, v + 1, Blocks.YELLOW_CONCRETE);
            o.caja(u, suelo + 16, Math.min(v, -v / 2), u, suelo + 16, Math.max(v, -v / 2), Blocks.YELLOW_CONCRETE);
            barra(o, u, suelo + 16, -v / 2, u, suelo + 8, -v / 2, b(Contenido.CABLE));
        }
        // Contenedores y aeronaves estacionadas.
        for (int u = FRENTE + 20; u <= FRENTE + 130; u += 26) {
            int m = ancho(u) - 8;
            o.caja(u, suelo + 1, -m, u + 5, suelo + 3, -m + 3, Blocks.BROWN_TERRACOTTA);
            o.caja(u + 8, suelo + 1, m - 3, u + 13, suelo + 3, m, Blocks.CYAN_TERRACOTTA);
            o.cofre(u + 6, suelo + 1, -m, "nave", Direction.SOUTH);
        }
    }

    private static int alturaEspina(int u) {
        double t = (u - FRENTE) / (double) (PROA - FRENTE);
        return CUBIERTA + (int) Math.round((TECHO - CUBIERTA + 2) * Math.sqrt(Math.max(0, 1 - t * t * t)));
    }

    /** Racimo de motores y aletas de cola. */
    private static void popa(Obra o) {
        for (int lado : new int[] {-1, 1}) {
            motor(o, -282, -225, 6, lado * 14, 9);
            motor(o, -270, -215, 26, lado * 30, 8);
            motor(o, -262, -220, -8, lado * 30, 6);
            o.caja(-245, 24, Math.min(lado * 22, lado * 30), -235, 27, Math.max(lado * 22, lado * 30), b(Contenido.CASCO_NAVE));
            // Derivas verticales con punta roja.
            for (int k = 0; k <= 26; k++) {
                o.caja(-258 - k / 2, TECHO + k, lado * 26, -225 - k, TECHO + k, lado * 26,
                        k > 22 ? b(Contenido.CASCO_NAVE_FRANJA) : b(Contenido.CASCO_NAVE));
            }
            for (int k = 0; k <= 30; k++) o.caja(-255 - k / 2, 14, lado * (24 + k), -235 - k, 14, lado * (24 + k), b(Contenido.CASCO_NAVE));
        }
    }

    /** Alas en voladizo de celosía con dos góndolas cada una. */
    private static void alas(Obra o) {
        BlockState viga = b(Contenido.CASCO_NAVE), alma = de(Blocks.LIGHT_GRAY_CONCRETE);
        int largo = 110;
        for (int lado : new int[] {-1, 1}) {
            for (int k = 0; k <= largo; k++) {
                int v = lado * (MANGA + k);
                int atras = -110 + k * 3 / 10, delante = -30 - k / 5;
                for (int h : new int[] {24, 31}) {
                    o.caja(atras, h, v, atras + 2, h, v, viga);
                    o.caja(delante - 2, h, v, delante, h, v, viga);
                }
                // Pasarela superior.
                o.caja((atras + delante) / 2 - 2, 28, v, (atras + delante) / 2 + 2, 28, v, b(Contenido.ASFALTO));
                o.poner((atras + delante) / 2 - 3, 29, v, Blocks.IRON_BARS);
                o.poner((atras + delante) / 2 + 3, 29, v, Blocks.IRON_BARS);
                if (k % 10 == 0) {
                    o.caja(atras, 24, v, delante, 24, v, alma);
                    o.caja(atras, 31, v, delante, 31, v, alma);
                    for (int u : new int[] {atras, delante}) o.caja(u, 24, v, u, 31, v, alma);
                    int w = lado * (MANGA + Math.min(largo, k + 10));
                    for (int u : new int[] {atras, delante}) barra(o, u, 24, v, u, 31, w, alma);
                    barra(o, atras, 31, v, delante, 31, w, alma);
                    barra(o, delante, 31, v, atras, 31, w, alma);
                }
            }
            o.caja(-78, 24, lado * (MANGA + largo), -52, 32, lado * (MANGA + largo + 2), viga);
            o.poner(-52, 33, lado * (MANGA + largo + 1), b(Contenido.BALIZA_NERV));
            for (int v : new int[] {MANGA + 34, MANGA + 80}) {
                o.caja(-66, 19, lado * v, -54, 24, lado * v + 1, viga);
                motor(o, -84, -36, 10, lado * v, 9);
            }
        }
    }

    private static void cubiertaDeVuelo(Obra o) {
        o.caja(POPA + 35, TECHO, -32, FRENTE, TECHO, 32, b(Contenido.ASFALTO));
        for (int v : new int[] {-24, -8, 24}) o.caja(POPA + 45, TECHO, v, FRENTE - 4, TECHO, v, Blocks.YELLOW_CONCRETE);
        for (int u = POPA + 50; u <= FRENTE - 10; u += 12) {
            o.caja(u, TECHO, 8, u + 5, TECHO, 8, Blocks.WHITE_CONCRETE);
            o.poner(u, TECHO + 1, -32, b(Contenido.BALIZA_NERV));
            o.poner(u, TECHO + 1, 32, b(Contenido.BALIZA_NERV));
        }
        // Torretas y grúas.
        int[][] torretas = {{256, -20}, {256, 20}, {46, -20}, {46, 20}, {-112, -20}, {-150, 20}, {-350, -20}, {-350, 20}};
        for (int[] t : torretas) {
            o.caja(t[0] - 4, TECHO + 1, t[1] - 4, t[0] + 4, TECHO + 3, t[1] + 4, b(Contenido.CASCO_NAVE));
            o.caja(t[0] - 2, TECHO + 4, t[1] - 2, t[0] + 2, TECHO + 5, t[1] + 2, b(Contenido.CASCO_NAVE));
            o.caja(t[0] + 3, TECHO + 4, t[1] - 1, t[0] + 11, TECHO + 4, t[1] - 1, b(Contenido.VIGA_OXIDADA));
            o.caja(t[0] + 3, TECHO + 4, t[1] + 1, t[0] + 11, TECHO + 4, t[1] + 1, b(Contenido.VIGA_OXIDADA));
        }
        for (int[] g : new int[][] {{-120, 26}, {-80, -26}, {20, -26}}) {
            o.caja(g[0], TECHO + 1, g[1], g[0] + 1, TECHO + 8, g[1] + 1, Blocks.YELLOW_CONCRETE);
            barra(o, g[0], TECHO + 8, g[1], g[0] + 14, TECHO + 20, g[1], de(Blocks.YELLOW_CONCRETE));
            barra(o, g[0] + 14, TECHO + 20, g[1], g[0] + 14, TECHO + 12, g[1], b(Contenido.CABLE));
        }
    }

    /** Ciudadela central: pisos escalonados, mástiles, radar y chimenea. */
    private static void ciudadela(Obra o) {
        int[][] pisos = {{-95, 30, 23}, {-84, 20, 20}, {-72, 8, 16}, {-58, 0, 13}, {-48, -6, 10}};
        for (int i = 0; i < pisos.length; i++) {
            int u0 = pisos[i][0], u1 = pisos[i][1], v = pisos[i][2], h = TECHO + 1 + i * 7;
            o.caja(u0, h + 6, -v - 1, u1 + 1, h + 6, v + 1, b(Contenido.CASCO_NAVE));
            for (int lado : new int[] {-v, v}) {
                o.caja(u0, h, lado, u1, h + 5, lado, b(Contenido.CASCO_NAVE));
                for (int u = u0 + 3; u < u1 - 2; u += 5) o.caja(u, h + 2, lado, u + 1, h + 2, lado, Blocks.TINTED_GLASS);
            }
            o.caja(u0, h, -v, u0, h + 5, v, b(Contenido.CASCO_NAVE));
            o.caja(u1, h, -v, u1, h + 5, v, b(Contenido.CASCO_NAVE));
            o.caja(u1, h + 2, -v + 2, u1, h + 3, v - 2, Blocks.TINTED_GLASS);
            if (i == 0) o.caja(u0, h, -1, u0, h + 2, 1, Blocks.AIR);
            o.poner((u0 + u1) / 2, h + 5, 0, b(Contenido.LUZ_NAVE));
        }
        int cima = TECHO + 36;
        // Mástil de celosía principal.
        for (int[] e : new int[][] {{-3, -3}, {-3, 3}, {3, -3}, {3, 3}}) {
            barra(o, -26 + e[0], cima, e[1], -26, cima + 30, 0, b(Contenido.VIGA_OXIDADA));
        }
        for (int k = 8; k <= 24; k += 8) o.caja(-27, cima + k, -6, -25, cima + k, 6, b(Contenido.CASCO_NAVE));
        o.poner(-26, cima + 31, 0, b(Contenido.BALIZA_NERV));
        barra(o, -26, cima + 24, 0, 36, TECHO + 2, 0, b(Contenido.CABLE));
        barra(o, -96, cima - 8, 0, -96, TECHO + 1, 0, b(Contenido.VIGA_OXIDADA));
        o.caja(-97, cima - 8, -4, -95, cima - 8, 4, b(Contenido.CASCO_NAVE));
        // Chimenea y plato de radar.
        o.caja(-70, TECHO + 15, -6, -58, TECHO + 40, 6, b(Contenido.CASCO_NAVE));
        o.caja(-70, TECHO + 41, -6, -58, TECHO + 44, 6, Blocks.BLACK_CONCRETE);
        for (int dh = -5; dh <= 5; dh++) {
            for (int dv = -5; dv <= 5; dv++) {
                if (dh * dh + dv * dv <= 27) o.poner(-14, cima + 7 + dh, dv, b(Contenido.CASCO_NAVE));
            }
        }
        o.caja(-18, cima, 0, -15, cima + 7, 0, b(Contenido.VIGA_OXIDADA));
    }

    /** Quilla de atraque con contenedores colgantes y plataforma de carga. */
    private static void quilla(Obra o) {
        o.caja(-100, -14, -8, 30, -10, 8, b(Contenido.CASCO_NAVE));
        int i = 0;
        for (int u = -92; u <= 10; u += 17) {
            Block color = i++ % 2 == 0 ? Blocks.BROWN_TERRACOTTA : Blocks.CYAN_TERRACOTTA;
            for (int lado : new int[] {-1, 1}) {
                o.caja(u, -22, lado * 9, u + 13, -13, lado * 18, color);
                o.caja(u + 3, -12, lado * 12, u + 4, -9, lado * 12, b(Contenido.VIGA_OXIDADA));
            }
        }
        for (int v : new int[] {-4, 4}) {
            barra(o, 40, -8, v, 40, -32, v, b(Contenido.CABLE));
            barra(o, 52, -8, v, 52, -32, v, b(Contenido.CABLE));
        }
        o.caja(38, -33, -6, 54, -33, 6, b(Contenido.VIGA_OXIDADA));
    }

    // ---------------------------------------------------------------- interior

    private static void interior(Obra o) {
        Interior.cubiertas(o);
        Interior.popa(o.mover(-180));
        Interior.hangarDeProa(o.mover(210));
        for (int d : TORRES) Interior.ciudadela(o.mover(d));
        for (int d : ALAS) Interior.alas(o.mover(d));
        for (int d : QUILLAS) Interior.quilla(o.mover(d));
    }

    /** Para la prueba automática: {u0, cubierta, v de la puerta, sentido, largo} de una sala. */
    public static int[] sala(String tipo) {
        return Interior.ubicar(tipo);
    }

    static int manga(int u) {
        return ancho(u);
    }

    private Nave() { }
}
