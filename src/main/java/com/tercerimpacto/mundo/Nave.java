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
 * El arca aérea, única en el mundo, suspendida sobre la aldea. Sigue los planos
 * de la jugadora: unos 530 bloques de eslora y cinco cubiertas habitables.
 * u crece hacia la proa (este); v hacia estribor (sur); h=0 es el hangar ventral.
 */
public final class Nave {
    public static final int ALTURA = 144;
    /** Separación entre suelos de cubierta. */
    public static final int CUBIERTA = 7;
    private static final int POPA = -250, CUERPO = -180, FRENTE = 60, PROA = 260;
    private static final int MANGA = 40, TECHO = 5 * CUBIERTA;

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
        if (c.isPresent() && c.get().atY(j.getBlockY()).distSqr(j.blockPosition()) < 290 * 290) {
            j.level().playSound(null, j.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.AMBIENT, 0.6F, 0.5F);
        }
    }

    static boolean dibujar(Lienzo l, BlockPos o, RandomSource r) {
        Optional<BlockPos> centro = Sitio.centro(l.nivel().getLevel());
        if (centro.isEmpty()) return false;
        BlockPos c = centro.get();
        int du = o.getX() + 8 - c.getX(), dv = o.getZ() + 8 - c.getZ();
        if (du < -300 || du > 275 || Math.abs(dv) > 170) return false;
        if (Math.abs(du) <= 80 && Math.abs(dv) <= 72) Aldea.principal(new Obra(l, c, o.getX(), o.getZ()));
        Obra n = new Obra(l, c.atY(ALTURA), o.getX(), o.getZ());
        casco(n);
        proa(n);
        popa(n);
        alas(n);
        cubiertaDeVuelo(n);
        ciudadela(n);
        quilla(n);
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
        for (int u = 170; u <= PROA; u++) {
            int bajo = -4 - (u - 170) * 28 / (PROA - 170);
            o.caja(u, bajo, -1, u, suelo - 2, 1, hueso);
            o.caja(u, bajo, -1, u, bajo + 3, 1, b(Contenido.CASCO_NAVE_FRANJA));
        }
        // Grúas amarillas del hangar.
        for (int u : new int[] {95, 150, 200}) {
            int v = u == 150 ? -12 : 12;
            o.caja(u, suelo + 1, v, u + 1, suelo + 16, v + 1, Blocks.YELLOW_CONCRETE);
            o.caja(u, suelo + 16, Math.min(v, -v / 2), u, suelo + 16, Math.max(v, -v / 2), Blocks.YELLOW_CONCRETE);
            barra(o, u, suelo + 16, -v / 2, u, suelo + 8, -v / 2, b(Contenido.CABLE));
        }
        // Contenedores y aeronaves estacionadas.
        for (int u = 80; u <= 190; u += 26) {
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
                o.caja((atras + delante) / 2 - 2, 31, v, (atras + delante) / 2 + 2, 31, v, b(Contenido.ASFALTO));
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
        o.caja(-215, TECHO, -32, FRENTE, TECHO, 32, b(Contenido.ASFALTO));
        for (int v : new int[] {-24, -8, 24}) o.caja(-205, TECHO, v, FRENTE - 4, TECHO, v, Blocks.YELLOW_CONCRETE);
        for (int u = -200; u <= 50; u += 12) {
            o.caja(u, TECHO, 8, u + 5, TECHO, 8, Blocks.WHITE_CONCRETE);
            o.poner(u, TECHO + 1, -32, b(Contenido.BALIZA_NERV));
            o.poner(u, TECHO + 1, 32, b(Contenido.BALIZA_NERV));
        }
        // Torretas y grúas.
        int[][] torretas = {{46, -20}, {46, 20}, {-112, -20}, {-150, 20}};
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

    /** Qué hay en cada tramo de 30 bloques, de popa a proa: babor y estribor. */
    private static final String[][] BABOR = {
            {"almacen", "carga", "tanques", "tanques", "carga", "hangar", "hangar", "reserva"},
            {"carga", "tanques", "tanques", "carga", "carga", "almacen", "carga", "reserva"},
            {"control", "farmacia", "enfermeria", "enfermeria", "control", "tanques", "laboratorio", "laboratorio"},
            {"duchas", "dormitorio", "dormitorio", "cocina", "descanso", "oficiales", "oficiales", "pilotos"},
            {"control", "control", "registro", "registro", "mando", "mando", "mando", "puente"}};
    private static final String[][] ESTRIBOR = {
            {"maquinas", "carga", "carga", "almacen", "carga", "hangar", "hangar", "reserva"},
            {"almacen", "carga", "carga", "tanques", "almacen", "carga", "almacen", "reserva"},
            {"duchas", "celda", "celda", "control", "invernadero", "invernadero", "invernadero", "informes"},
            {"duchas", "dormitorio", "dormitorio", "lavanderia", "comedor", "comedor", "oficiales", "pilotos"},
            {"control", "duchas", "comunicaciones", "comunicaciones", "informes", "mapas", "mapas", "puente"}};
    private static final String[][] CENTRAL = {
            {"maquinas", "carga", "carga", "carga", "carga", "bahia", "carga", "almacen"},
            {"maquinas", "carga", "almacen", "carga", "carga", "almacen", "carga", "almacen"},
            {"maquinas", "control", "enfermeria", "laboratorio", "invernadero", "invernadero", "laboratorio", "informes"},
            {"maquinas", "lavanderia", "descanso", "oficiales", "comedor", "descanso", "oficiales", "descanso"},
            {"maquinas", "control", "comandancia", "reunion", "reunion", "mapas", "mando", "puente"}};

    private static void interior(Obra o) {
        for (int p = 0; p < 5; p++) {
            int s = p * CUBIERTA;
            for (int u = POPA + 1; u <= FRENTE; u++) {
                int w = ancho(u) - 1;
                o.caja(u, s, -w, u, s, w, b(Contenido.HORMIGON));
            }
            // Dos pasillos principales y el distribuidor trasero.
            for (int lado : new int[] {-1, 1}) {
                o.caja(CUERPO - 40, s, Math.min(lado * 10, lado * 14), FRENTE - 1, s, Math.max(lado * 10, lado * 14), b(Contenido.ASFALTO));
                for (int u = CUERPO - 36; u < FRENTE; u += 7) {
                    o.poner(u, s, lado * 12, b(Contenido.LUZ_NAVE));
                    o.poner(u + 3, s + 6, lado * 12, b(Contenido.LUZ_NAVE));
                }
            }
            for (int i = 0; i < 8; i++) {
                int u0 = CUERPO + i * 30, u1 = u0 + 30;
                sala(o, u0, u1, -39, -15, s, BABOR[p][i], -15);
                sala(o, u0, u1, 15, 39, s, ESTRIBOR[p][i], 15);
                sala(o, u0, u1, -9, 9, s, CENTRAL[p][i], -9);
                sala(o, u0, u1, -9, 9, s, "", 9); // puerta del otro lado
            }
            // Sala de turbinas de popa.
            for (int lado : new int[] {-1, 1}) {
                for (int u = -240; u <= -200; u += 20) turbina(o, u, lado * 12, s);
            }
            o.poner(-190, s + 1, 0, b(Contenido.CHATARRA));
        }
        for (int u : new int[] {-121, -1, 45}) escalera(o, u);
    }

    /**
     * Sala entre u0..u1 y v0..v1 sobre el suelo s, con puerta en la pared v=puerta.
     * Con tipo vacío solo abre la puerta.
     */
    private static void sala(Obra o, int u0, int u1, int v0, int v1, int s, String tipo, int puerta) {
        int medio = (u0 + u1) / 2;
        if (tipo.isEmpty()) {
            o.caja(medio - 1, s + 1, puerta, medio + 1, s + 4, puerta, Blocks.AIR);
            return;
        }
        BlockState muro = b(Contenido.HORMIGON);
        o.caja(u0, s + 1, v0, u1, s + 6, v0, muro);
        o.caja(u0, s + 1, v1, u1, s + 6, v1, muro);
        o.caja(u0, s + 1, v0, u0, s + 6, v1, muro);
        o.caja(u1, s + 1, v0, u1, s + 6, v1, muro);
        o.caja(medio - 1, s + 1, puerta, medio + 1, s + 4, puerta, Blocks.AIR);
        // En las salas pegadas al casco, el tabique deja libres los ventanales.
        for (int v : new int[] {v0, v1}) {
            if (Math.abs(v) != MANGA - 1) continue;
            for (int u = u0 + 1; u < u1; u++) {
                if (Math.floorMod(u, 10) < 3 && s > 0) o.caja(u, s + 2, v, u, s + 3, v, Blocks.AIR);
            }
        }
        int cv = (v0 + v1) / 2;
        for (int u = u0 + 5; u < u1; u += 10) o.poner(u, s + 6, cv, b(Contenido.LUZ_NAVE));
        amueblar(o, tipo, u0 + 2, u1 - 2, v0 + 2, v1 - 2, s + 1, puerta);
    }

    /** Muebles de una sala; y es la altura sobre el suelo. */
    private static void amueblar(Obra o, String tipo, int a, int z, int v0, int v1, int y, int puerta) {
        // La pared del fondo es la opuesta a la puerta.
        int fondo = puerta < (v0 + v1) / 2 ? v1 : v0;
        Direction mira = fondo == v1 ? Direction.NORTH : Direction.SOUTH;
        switch (tipo) {
            case "carga", "reserva", "almacen" -> {
                for (int u = a + 1; u <= z - 3; u += 6) {
                    for (int v = v0 + 1; v <= v1 - 3; v += 7) {
                        o.caja(u, y, v, u + 2, y + 1 + Math.floorMod(u + v, 3), v + 2, Blocks.BARREL);
                    }
                }
                o.cofre(a, y, fondo, tipo.equals("carga") ? "almacen" : "nave", mira);
            }
            case "tanques" -> {
                for (int u = a + 2; u <= z - 3; u += 7) {
                    for (int v = v0 + 2; v <= v1 - 2; v += 7) {
                        o.caja(u, y, v, u + 2, y + 3, v + 2, Blocks.LIGHT_BLUE_STAINED_GLASS);
                        o.caja(u + 1, y, v + 1, u + 1, y + 2, v + 1, Blocks.WATER);
                        o.caja(u + 1, y + 4, v + 1, u + 1, y + 5, v + 1, b(Contenido.TUBERIA));
                    }
                }
            }
            case "maquinas" -> {
                turbina(o, a + 4, (v0 + v1) / 2, y - 1);
                o.poner(z, y, fondo, Blocks.ANVIL);
                o.poner(z - 1, y, fondo, Blocks.BLAST_FURNACE);
                o.poner(z - 2, y, fondo, Blocks.CRAFTING_TABLE);
            }
            case "hangar" -> {
                // Aeronave estacionada: fuselaje, alas y turbinas.
                int u = (a + z) / 2, v = (v0 + v1) / 2;
                o.caja(u - 7, y + 1, v - 1, u + 7, y + 2, v + 1, b(Contenido.CASCO_NAVE));
                o.caja(u - 1, y + 2, v - 8, u + 2, y + 2, v + 8, b(Contenido.CASCO_NAVE));
                o.caja(u - 2, y + 1, v - 8, u + 3, y + 2, v - 7, b(Contenido.CASCO_NAVE_FRANJA));
                o.caja(u - 2, y + 1, v + 7, u + 3, y + 2, v + 8, b(Contenido.CASCO_NAVE_FRANJA));
                o.caja(u + 6, y + 3, v, u + 7, y + 3, v, Blocks.TINTED_GLASS);
                o.poner(u - 5, y, v, Blocks.IRON_BARS);
                o.poner(u + 5, y, v, Blocks.IRON_BARS);
                o.poner(a, y, fondo, Blocks.CRAFTING_TABLE);
                o.cofre(a + 1, y, fondo, "nave", mira);
            }
            case "bahia" -> {
                o.caja(a, y - 1, v0, z, y - 1, v1, b(Contenido.ASFALTO_RAYADO));
                o.caja(a + 3, y - 1, v0 + 2, z - 3, y - 1, v1 - 2, b(Contenido.ASFALTO));
                // Plataforma de embarque en u = -15, v = 0.
                o.poner(-15, y - 1, 0, b(Contenido.ASCENSOR));
                for (int u : new int[] {a + 1, z - 1}) {
                    o.poner(u, y, v0, b(Contenido.BALIZA_NERV));
                    o.poner(u, y, v1, b(Contenido.BALIZA_NERV));
                }
            }
            case "control", "mando", "registro", "comunicaciones" -> {
                for (int u = a; u <= z; u += 2) {
                    o.poner(u, y, fondo, b(Contenido.CHATARRA));
                    o.poner(u, y + 1, fondo, Math.floorMod(u, 4) == 0 ? b(Contenido.LUZ_NAVE) : de(Blocks.TINTED_GLASS));
                    o.poner(u, y, fondo + (fondo == v1 ? -2 : 2), Blocks.DARK_OAK_STAIRS);
                }
                if (tipo.equals("registro")) o.caja(a, y, (v0 + v1) / 2 - 3, z, y + 3, (v0 + v1) / 2 - 3, Blocks.BOOKSHELF);
                o.cofre(z, y, puerta < fondo ? v0 : v1, "nave", mira);
            }
            case "puente" -> {
                for (int u = a + 2; u <= z; u += 3) {
                    o.poner(u, y, fondo, b(Contenido.CHATARRA));
                    o.poner(u, y + 1, fondo, b(Contenido.LUZ_NAVE));
                }
                for (int v = v0; v <= v1; v += 3) {
                    o.poner(z - 2, y, v, b(Contenido.CHATARRA));
                    o.poner(z - 4, y, v, Blocks.DARK_OAK_STAIRS);
                }
                // Ventanal hacia el hangar de proa.
                o.caja(FRENTE, y + 1, v0, FRENTE, y + 4, v1, Blocks.TINTED_GLASS);
                o.caja((a + z) / 2 - 3, y, (v0 + v1) / 2 - 2, (a + z) / 2 + 3, y, (v0 + v1) / 2 + 2, b(Contenido.CASCO_NAVE_FRANJA));
            }
            case "reunion", "mapas", "informes" -> {
                int v = (v0 + v1) / 2;
                o.caja(a + 5, y, v - 2, z - 5, y, v + 2, tipo.equals("mapas") ? de(Blocks.CARTOGRAPHY_TABLE) : de(Blocks.SPRUCE_SLAB));
                for (int u = a + 6; u <= z - 6; u += 3) {
                    o.poner(u, y, v - 3, Blocks.DARK_OAK_STAIRS);
                    o.poner(u, y, v + 3, Blocks.DARK_OAK_STAIRS);
                }
                o.cofre(a, y, fondo, "nave", mira);
            }
            case "comedor" -> {
                for (int v = v0 + 2; v <= v1 - 3; v += 6) {
                    o.caja(a + 3, y, v, z - 3, y, v, Blocks.SPRUCE_SLAB);
                    o.caja(a + 3, y, v + 1, z - 3, y, v + 1, Blocks.SPRUCE_STAIRS);
                }
                o.cofre(a, y, fondo, "comedor", mira);
            }
            case "cocina" -> {
                for (int u = a; u <= z; u += 3) o.poner(u, y, fondo, Blocks.SMOKER);
                o.caja(a + 4, y, (v0 + v1) / 2, z - 4, y, (v0 + v1) / 2 + 1, Blocks.SMOOTH_STONE);
                o.poner(a + 1, y, fondo, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
                o.cofre(a + 2, y, fondo, "comedor", mira);
            }
            case "descanso" -> {
                for (int u = a + 2; u <= z - 5; u += 9) {
                    o.caja(u, y, v0 + 4, u + 4, y, v0 + 4, Blocks.RED_WOOL);
                    o.caja(u, y, v0 + 8, u + 4, y, v0 + 8, Blocks.RED_WOOL);
                    o.caja(u + 1, y, v0 + 6, u + 3, y, v0 + 6, Blocks.SPRUCE_SLAB);
                }
                o.caja(a, y, fondo, a + 6, y + 2, fondo, Blocks.BOOKSHELF);
                o.poner(z, y, fondo, Blocks.JUKEBOX);
            }
            case "dormitorio", "oficiales", "pilotos", "comandancia" -> {
                Block manta = tipo.equals("pilotos") ? Blocks.RED_WOOL : tipo.equals("comandancia") ? Blocks.PURPLE_WOOL
                        : tipo.equals("oficiales") ? Blocks.BLUE_WOOL : Blocks.LIGHT_GRAY_WOOL;
                int paso = tipo.equals("dormitorio") ? 5 : 10;
                for (int u = a + 1; u <= z - 2; u += paso) {
                    o.caja(u, y, fondo, u + 1, y, fondo + (fondo == v1 ? -2 : 2), manta);
                    o.poner(u + 2, y, fondo, Blocks.BARREL);
                }
                if (!tipo.equals("dormitorio")) {
                    o.poner(a, y, (v0 + v1) / 2, Blocks.CRAFTING_TABLE);
                    o.poner(z, y, (v0 + v1) / 2, Blocks.BOOKSHELF);
                }
                o.cofre(z, y, fondo, "almacen", mira);
            }
            case "duchas", "lavanderia" -> {
                for (int u = a; u <= z; u += 4) {
                    o.caja(u, y, fondo, u, y + 3, fondo + (fondo == v1 ? -3 : 3), Blocks.QUARTZ_BLOCK);
                    o.poner(u + 2, y, fondo, Blocks.CAULDRON);
                }
            }
            case "enfermeria" -> {
                for (int u = a; u <= z - 2; u += 5) {
                    o.caja(u, y, fondo, u + 1, y, fondo + (fondo == v1 ? -2 : 2), Blocks.WHITE_WOOL);
                    o.caja(u + 3, y, fondo, u + 3, y + 2, fondo + (fondo == v1 ? -2 : 2), b(Contenido.LONA));
                }
                o.cofre(z, y, puerta < fondo ? v0 : v1, "medico", mira);
            }
            case "farmacia", "laboratorio" -> {
                o.caja(a, y, fondo, z, y, fondo, Blocks.SMOOTH_QUARTZ);
                for (int u = a + 1; u <= z; u += 5) o.poner(u, y + 1, fondo, Blocks.BREWING_STAND);
                o.caja(a + 8, y, (v0 + v1) / 2, z - 8, y, (v0 + v1) / 2, Blocks.SMOOTH_QUARTZ);
                o.cofre(a, y, puerta < fondo ? v0 : v1, "medico", mira);
            }
            case "celda" -> {
                int reja = fondo + (fondo == v1 ? -8 : 8);
                o.caja(a, y, reja, z, y + 5, reja, Blocks.IRON_BARS);
                for (int u = a + 8; u <= z - 8; u += 8) o.caja(u, y, Math.min(reja, fondo), u, y + 5, Math.max(reja, fondo), Blocks.IRON_BARS);
                o.caja(a + 3, y, reja, a + 4, y + 1, reja, Blocks.AIR);
                for (int u = a + 3; u <= z; u += 8) {
                    o.caja(u, y, fondo, u + 1, y, fondo, Blocks.GRAY_WOOL);
                    o.poner(u, y + 4, fondo, b(Contenido.BALIZA_NERV));
                }
            }
            case "invernadero" -> {
                for (int v = v0 + 1; v <= v1 - 2; v += 3) {
                    o.caja(a + 1, y - 1, v, z - 1, y - 1, v, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                    o.caja(a + 1, y - 1, v + 1, z - 1, y - 1, v + 1, Blocks.WATER);
                    o.caja(a + 1, y, v, z - 1, y, v,
                            b(Contenido.NARANJO).setValue(NaranjoBlock.EDAD, Math.floorMod(v, 2) == 0 ? 3 : 1));
                    o.caja(a + 1, y + 5, v, z - 1, y + 5, v, b(Contenido.LAMPARA_UV));
                }
            }
            default -> { }
        }
    }

    private static void turbina(Obra o, int u, int v, int s) {
        o.caja(u, s + 1, v - 2, u + 14, s + 5, v + 2, b(Contenido.CASCO_NAVE));
        for (int k = 2; k <= 12; k += 5) o.caja(u + k, s + 1, v - 3, u + k + 1, s + 5, v + 3, b(Contenido.CASCO_NAVE_FRANJA));
        o.caja(u + 15, s + 3, v, u + 18, s + 3, v, b(Contenido.TUBERIA).setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
    }

    /** Escalera de mano por el pasillo de babor, del hangar a la cubierta de vuelo. */
    private static void escalera(Obra o, int u) {
        o.caja(u, 1, -13, u, TECHO, -13, b(Contenido.CASCO_NAVE));
        o.caja(u, 1, -12, u, TECHO + 1, -12,
                Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
    }

    private Nave() { }
}
