package com.tercerimpacto.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.vehiculo.Unidad;

/** La cabina: consola ámbar y roja con celdas hexagonales, tres sistemas, puntería y alarmas. */
public final class CabinaHud {
    private static final int AMBAR = 0xFFFFA820, AMARILLO = 0xFFFFD84A, ROJO = 0xFFE0242C, FONDO = 0xB0140604, TENUE = 0x60FFA820;
    private static CameraType anterior;
    private static boolean cubria, saltaba;

    private static void orden(String que) {
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(
                new com.tercerimpacto.progreso.OrdenTerminalPayload("unidad", que, 0));
    }

    /** Clic izquierdo pega; el derecho no hace lo de siempre mientras se pilota. */
    static void clic(net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof Unidad)) return;
        e.setCanceled(true);
        e.setSwingHand(false);
    }

    private static boolean pegaba;
    private static int corria;

    private static boolean tercera;
    private static int vuelta, fotos;

    /** Recorre las poses en la prueba automática y saca una foto de cada una. */
    private static void ensayo(Minecraft mc, Unidad u) {
        int t = u.tickCount;
        if (t > 92 && t < 130 && u.accion() == Unidad.NADA) {
            u.pideCorrer = true;
            mc.options.keyUp.setDown(true);
        } else if (t >= 130 && t < 134) {
            mc.options.keyUp.setDown(false);
        }
        if (t > 92 && t < 200) {
            mc.options.hideGui = true;
            if (mc.options.getCameraType().isFirstPerson()) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (t == 200) {
            mc.options.hideGui = false;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
        int[] cuando = {115, 127, 138};
        boolean foto = (fotos < 3 && t >= cuando[fotos] && t < 200) || (fotos == 3 && u.vuelo >= 30);
        boolean golpe = fotos >= 4 && fotos < 5 && u.accion() == Unidad.REMATE && u.pasoVista() >= 4;
        if (foto || golpe) {
            fotos++;
            com.mojang.logging.LogUtils.getLogger().info("CHEQUEO pose {} accion={} paso={} vuelo={} carrera={}",
                    fotos, u.accion(), u.pasoVista(), u.vuelo, u.carrera());
            net.minecraft.client.Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), m -> {});
        }
    }

    /** Correr, cubrirse, pegar y las pulsaciones del duelo. */
    private static void mandos(Minecraft mc, Unidad u) {
        boolean juego = mc.screen == null;
        u.pideCorrer = juego && mc.options.keySprint.isDown();
        if (PRUEBA) ensayo(mc, u);
        int decimos = Math.round(u.carrera() * 10);
        if (decimos != corria || u.tickCount % 20 == 0) {
            corria = decimos;
            orden("carrera" + decimos);
        }
        boolean cubre = juego && (mc.options.keyUse.isDown() || (PRUEBA && u.tickCount > 116 && u.tickCount < 129));
        if (cubre != cubria) {
            cubria = cubre;
            orden(cubre ? "guardia_si" : "guardia_no");
        }
        boolean pega = juego && mc.options.keyAttack.isDown();
        if (pega && !pegaba) orden("golpe");
        pegaba = pega;
        boolean salta = juego && mc.options.keyJump.isDown();
        if (salta && !saltaba && u.duelo() >= 0) orden("pulso");
        boolean ensayoSalto = PRUEBA && u.tickCount >= 132 && u.tickCount < 160 && u.listoSalto == 0;
        if (PRUEBA && u.tickCount == 132) com.mojang.logging.LogUtils.getLogger().info("CHEQUEO salto suelo={} accion={} energia={}", u.onGround(), u.accion(), u.energia());
        if (((salta && !saltaba) || ensayoSalto) && u.duelo() < 0 && u.vuelo < 0 && u.accion() == Unidad.NADA
                && u.onGround() && u.lanzando() == 0 && u.energia() > 0 && u.tickCount >= u.listoSalto) {
            u.vuelo = 0;
            u.picado = false;
            u.listoSalto = u.tickCount + 90;
            orden("salto");
        }
        // En el aire: el clic o un enemigo adelante adelantan la picada.
        if (u.vuelo > 14) {
            var frente = net.minecraft.world.phys.Vec3.directionFromRotation(0, mc.player.getYRot());
            var zona = u.getBoundingBox().inflate(4).move(frente.scale(16)).inflate(8, 40, 8);
            if (pega || !u.level().getEntities(u, zona, e -> e.isAlive() && (e instanceof net.minecraft.world.entity.monster.Enemy
                    || e instanceof com.tercerimpacto.enemigo.Enemigo)).isEmpty()) u.picado = true;
        }
        if (u.vuelo > 10 && u.accion() != Unidad.SALTO) u.vuelo = -1;
        if (u.aterrizo) {
            u.aterrizo = false;
            orden("remate");
        }
        saltaba = salta;
    }
    private static float temblor;

    /** Al subir entra en la cabina; F5 sigue sirviendo para mirar desde afuera. */
    static void camara() {
        Minecraft mc = Minecraft.getInstance();
        boolean dentro = mc.player != null && mc.player.getVehicle() instanceof Unidad;
        if (dentro && anterior == null) {
            anterior = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        } else if (!dentro && anterior != null) {
            mc.options.setCameraType(anterior);
            anterior = null;
        }
        temblor *= 0.86F;
        // El salto se ve desde atrás; al aterrizar vuelve a la cabina.
        boolean volando = dentro && mc.player.getVehicle() instanceof Unidad w
                && (w.vuelo >= 0 || w.accion() == Unidad.SALTO || w.accion() == Unidad.REMATE);
        if (volando) {
            vuelta = 16;
            if (!tercera && mc.options.getCameraType().isFirstPerson()) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                tercera = true;
            }
            Unidad w2 = (Unidad) mc.player.getVehicle();
            if (w2.accion() == Unidad.REMATE && w2.pasoVista() >= 2 && w2.pasoVista() <= 5) temblor = 3.0F;
        } else if (tercera && (!dentro || --vuelta <= 0)) {
            tercera = false;
            if (dentro) mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if (dentro && mc.player.getVehicle() instanceof Unidad m2) {
            mandos(mc, m2);
            if (m2.duelo() >= 0) temblor = 1.2F + Math.abs(m2.duelo() - 50) / 60.0F;
            // Cada zancada a la carrera sacude.
            if (m2.carrera() > 0.3F && m2.onGround() && (int) (m2.zancada / Math.PI) != (int) (m2.zancadaAntes / Math.PI)) {
                temblor = Math.max(temblor, 0.8F + m2.carrera() * 1.4F);
            }
        } else {
            cubria = false;
        }
        if (dentro && mc.player.getVehicle() instanceof Unidad v && v.lanzando() > 0 && v.lanzando() < 8) temblor = 3.0F;
        if (dentro && mc.player.getVehicle() instanceof Unidad u) {
            int t = u.pasoVista();
            if (u.accion() == Unidad.POSITRON && t > Unidad.CARGA && t < Unidad.CARGA + Unidad.FUEGO) temblor = 2.6F;
            else if (u.accion() == Unidad.TAJO && t >= 12 && t <= 14) temblor = 1.8F;
            else if (u.accion() == Unidad.ESTOCADA && t >= 14 && t <= 16) temblor = 2.0F;
        }
    }

    /** El peso de la unidad se siente en la cámara: cada pisada la sacude. */
    static void sacudir(ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof Unidad u)) return;
        float parcial = (float) e.getPartialTick();
        float f = u.walkAnimation.position(parcial) * 0.2F, m = Math.min(1, u.walkAnimation.speed(parcial) * 2.2F);
        float golpe = temblor * (float) Math.sin((u.tickCount + parcial) * 2.9F);
        e.setPitch(e.getPitch() + (float) Math.abs(Math.cos(f)) * 0.9F * m + golpe);
        e.setRoll(e.getRoll() + (float) Math.sin(f) * 1.1F * m + golpe * 0.6F);
    }

    private static boolean corrida;

    static void volver(RenderGuiLayerEvent.Post e) {
        if (corrida && e.getName().equals(VanillaGuiLayers.BOSS_OVERLAY)) {
            e.getGuiGraphics().pose().popMatrix();
            corrida = false;
        }
    }

    /** Dentro de la cabina no hacen falta la barra ni los corazones. */
    static void ocultar(RenderGuiLayerEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof Unidad)) return;
        var n = e.getName();
        // Las barras de jefe bajan para no tapar el reloj.
        if (n.equals(VanillaGuiLayers.BOSS_OVERLAY)) {
            e.getGuiGraphics().pose().pushMatrix();
            e.getGuiGraphics().pose().translate(0, 58);
            corrida = true;
            return;
        }
        if (n.equals(VanillaGuiLayers.CROSSHAIR) || n.equals(VanillaGuiLayers.HOTBAR) || n.equals(VanillaGuiLayers.PLAYER_HEALTH)
                || n.equals(VanillaGuiLayers.FOOD_LEVEL) || n.equals(VanillaGuiLayers.ARMOR_LEVEL)
                || n.equals(VanillaGuiLayers.VEHICLE_HEALTH) || n.equals(VanillaGuiLayers.SELECTED_ITEM_NAME)) {
            e.setCanceled(true);
        }
    }

    // Cada pieza es una textura: rellenar píxel por píxel hacía miles de elementos por cuadro.
    private static final Identifier HEX_BORDE = TercerImpacto.id("textures/gui/hex_borde.png");
    private static final Identifier HEX_LLENO = TercerImpacto.id("textures/gui/hex_lleno.png");
    private static final Identifier PANAL = TercerImpacto.id("textures/gui/panal.png");
    private static final Identifier FRANJAS = TercerImpacto.id("textures/gui/franjas.png");
    private static final boolean PRUEBA = System.getenv("TI_PRUEBA") != null;

    private static void pieza(GuiGraphics g, Identifier textura, int x, int y, int ancho, int alto, int texAncho, int texAlto,
            int color) {
        g.blit(RenderPipelines.GUI_TEXTURED, textura, x, y, 0, 0, ancho, alto, texAncho, texAlto, texAncho, texAlto, color);
    }

    private static void hexagono(GuiGraphics g, int cx, int cy, int r, int borde, int relleno) {
        int alto = Math.round(r * 46 / 26F);
        if (relleno != 0) pieza(g, HEX_LLENO, cx - r, cy - alto / 2, r * 2, alto, 52, 46, relleno);
        pieza(g, HEX_BORDE, cx - r, cy - alto / 2, r * 2, alto, 52, 46, borde);
    }

    private static void franjas(GuiGraphics g, int x, int y, int ancho, int alto, int corre) {
        int corrido = Math.floorMod(corre, 10);
        g.enableScissor(x, y, x + ancho, y + alto);
        for (int i = x - corrido; i < x + ancho; i += 40) pieza(g, FRANJAS, i, y, 40, alto, 40, 8, 0xFFFFFFFF);
        g.disableScissor();
    }

    private static void panel(GuiGraphics g, Minecraft mc, int x, int y, int w, int h, String titulo, int color) {
        g.fill(x, y, x + w, y + h, FONDO);
        g.fill(x, y, x + w, y + 11, color);
        g.drawString(mc.font, titulo, x + 4, y + 2, 0xFF140604, false);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static int visto = -1;

    static void dibujar(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (PRUEBA && mc.player != null && mc.player.getVehicle() instanceof Unidad v && v.tickCount / 40 != visto) {
            visto = v.tickCount / 40;
            mc.options.hideGui = false; // las capturas anteriores lo dejan oculto
            com.mojang.logging.LogUtils.getLogger().info("CHEQUEO cabina accion={} paso={}", v.accion(), v.pasoVista());
            com.mojang.logging.LogUtils.getLogger().info("CHEQUEO cabina vista={} pantalla={} oculto={} y={} ojo={}", mc.options.getCameraType(),
                    mc.screen == null ? "nada" : mc.screen.getClass().getSimpleName(), mc.options.hideGui, (int) v.getY(),
                    (int) mc.player.getEyeY());
        }
        if (mc.player == null || mc.options.hideGui || mc.screen != null
                || !(mc.player.getVehicle() instanceof Unidad u)) return;
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        int t = u.tickCount;
        boolean critico = u.integridad() < 35 || u.energia() < 20 * 60;
        boolean parpadeo = t / 6 % 2 == 0;

        // Panal en los bordes, con alguna celda encendida.
        if (h > 250) {
            pieza(g, PANAL, 2, 22, 40, 110, 40, 110, TENUE);
            pieza(g, PANAL, w - 42, 112, 40, 110, 40, 110, TENUE);
            int celda = t / 8 % 10;
            hexagono(g, 14 + celda % 2 * 17, 34 + celda / 2 * 20 + celda % 2 * 10, 11, TENUE, 0x70FFA820);
            hexagono(g, w - 30 + celda % 2 * 17, 124 + celda / 2 * 20 + celda % 2 * 10, 11, TENUE, 0x70E0242C);
        }
        franjas(g, 0, 0, w, 5, t);
        franjas(g, 0, h - 5, w, 5, -t + 1000000);
        // Esquinas del visor.
        for (int[] e : new int[][] {{6, 8, 1, 1}, {w - 7, 8, -1, 1}, {6, h - 9, 1, -1}, {w - 7, h - 9, -1, -1}}) {
            g.fill(Math.min(e[0], e[0] + e[2] * 70), e[1], Math.max(e[0], e[0] + e[2] * 70) + 1, e[1] + 1, AMBAR);
            g.fill(e[0], Math.min(e[1], e[1] + e[3] * 26), e[0] + 1, Math.max(e[1], e[1] + e[3] * 26) + 1, AMBAR);
        }

        // Tres sistemas que deciden: cada uno se pone rojo si su parte falla.
        String[] sistemas = {"BLINDAJE", "ENLACE", "REACTOR"};
        int[] valores = {u.integridad(), u.sincro(), u.energia() * 100 / Unidad.AUTONOMIA};
        int[][] donde = {{w - 52, 44}, {w - 92, 70}, {w - 52, 96}};
        for (int i = 0; i < 3; i++) {
            boolean mal = valores[i] < 35;
            int x = donde[i][0], y = donde[i][1];
            hexagono(g, x, y, 24, mal ? ROJO : AMBAR, mal && parpadeo ? 0xC0801018 : FONDO);
            g.drawCenteredString(mc.font, sistemas[i], x, y - 10, AMARILLO);
            g.drawCenteredString(mc.font, valores[i] + "%", x, y + 2, mal ? 0xFFFF5050 : 0xFFFFFFFF);
        }

        // Estado de la unidad y onda del enlace.
        panel(g, mc, 40, 16, 132, 62, u.getType().getDescription().getString().toUpperCase() + "  //  ENLACE", AMBAR);
        double amp = 3 + u.sincro() / 14.0;
        for (int x = 0; x < 120; x += 3) {
            int y1 = 46 + (int) (Math.sin((x + t * 3) * 0.19) * amp * Math.sin(x * 0.026));
            int y2 = 46 + (int) (Math.sin((x - t * 2) * 0.31) * amp * 0.6);
            g.fill(46 + x, y2, 49 + x, y2 + 1, 0xA0E0242C);
            g.fill(46 + x, y1, 49 + x, y1 + 1, AMARILLO);
        }
        g.drawString(mc.font, "SINCRONÍA " + u.sincro() + "%", 46, 66, AMARILLO);

        // Cronómetro de energía, grande.
        int s = u.energia() / 20;
        String reloj = String.format("%d:%02d:%02d", s / 60, s % 60, u.energia() % 20 * 5);
        panel(g, mc, cx - 54, 9, 108, 34, "ENERGÍA INTERNA", s < 60 ? ROJO : AMBAR);
        g.pose().pushMatrix();
        g.pose().translate(cx, 23);
        g.pose().scale(2, 2);
        g.drawCenteredString(mc.font, reloj, 0, 0, s < 60 && parpadeo ? 0xFFFF5050 : AMARILLO);
        g.pose().popMatrix();

        // Rumbo y contacto más cercano.
        Entity cerca = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Enemy && e.isAlive() && (cerca == null || e.distanceToSqr(u) < cerca.distanceToSqr(u))) cerca = e;
        }
        float rumbo = mc.player.getYRot();
        for (int a = -60; a <= 60; a += 15) {
            int x = cx + a - (int) (rumbo % 15);
            g.fill(x, 46, x + 1, 50, TENUE);
        }
        if (cerca != null) {
            double ang = Math.toDegrees(Math.atan2(-(cerca.getX() - u.getX()), cerca.getZ() - u.getZ()));
            int x = cx + (int) Math.clamp(net.minecraft.util.Mth.wrapDegrees(ang - rumbo), -60, 60);
            g.fill(x - 2, 45, x + 3, 52, ROJO);
            g.drawCenteredString(mc.font, "PATRÓN AZUL · " + (int) cerca.distanceTo(u) + " m", cx, 55, parpadeo ? 0xFFFF5050 : AMARILLO);
        } else {
            g.drawCenteredString(mc.font, "SIN CONTACTOS", cx, 55, TENUE | 0xFF000000);
        }

        if (u.carrera() > 0.05F) {
            g.fill(cx - 60, h - 30, cx + 60, h - 24, FONDO);
            g.fill(cx - 59, h - 29, cx - 59 + (int) (118 * u.carrera()), h - 25, u.carrera() > 0.8F ? ROJO : AMARILLO);
            g.drawCenteredString(mc.font, "CARRERA", cx, h - 41, AMARILLO);
        }
        if (u.guardia()) g.drawCenteredString(mc.font, "◆ GUARDIA ◆", cx, cy + 34, AMARILLO);
        if (u.duelo() >= 0) {
            dibujarDuelo(g, mc, u, cx, cy);
            return;
        }

        // Catapulta y cable.
        g.drawCenteredString(mc.font, u.cable() ? "CABLE CONECTADO" : "BATERÍA INTERNA", cx, h - 14, u.cable() ? 0xFF80E060 : ROJO);
        if (u.lanzando() > 0) {
            franjas(g, cx - 100, cy - 52, 200, 6, t * 2);
            g.fill(cx - 100, cy - 46, cx + 100, cy - 20, FONDO);
            g.drawCenteredString(mc.font, u.lanzando() > 8 ? "SEGUROS LIBERADOS · CATAPULTA EN" : "¡LANZAMIENTO!", cx, cy - 42, AMARILLO);
            g.drawCenteredString(mc.font, u.lanzando() > 8 ? "" + (u.lanzando() / 20 + 1) : "▲▲▲", cx, cy - 31, 0xFFFFFFFF);
        }

        // Puntería.
        boolean rifle = u.cual() == 1, cargando = u.accion() == Unidad.POSITRON && u.pasoVista() <= Unidad.CARGA;
        float k = cargando ? Math.min(1, u.pasoVista() / (float) Unidad.CARGA) : 0;
        int color = cargando && k > 0.85F ? ROJO : AMBAR;
        hexagono(g, cx, cy, 14, color, 0);
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, color);
        g.fill(cx - 30, cy, cx - 18, cy + 1, color);
        g.fill(cx + 18, cy, cx + 31, cy + 1, color);
        g.fill(cx, cy + 18, cx + 1, cy + 27, color);
        if (rifle) {
            int r = cargando ? (int) (70 - 44 * k) : 40;
            double giro = cargando ? t * 0.15 : 0;
            for (int i = 0; i < 4; i++) {
                double a = giro + i * Math.PI / 2 + Math.PI / 4;
                int x = cx + (int) (Math.cos(a) * r), y = cy + (int) (Math.sin(a) * r);
                hexagono(g, x, y, 5, color, cargando ? 0x90E0242C : 0);
            }
        }
        if (rifle) {
            var blanco = Unidad.fijado(mc.player.getEyePosition(), mc.player.getLookAngle(), mc.level.entitiesForRendering());
            if (blanco != null) {
                hexagono(g, cx, cy, 24, ROJO, 0);
                g.drawCenteredString(mc.font, "BLANCO FIJADO · " + (int) blanco.distanceTo(u) + " m", cx, cy - 36, 0xFFFF5050);
            }
        }
        if (cargando) {
            g.fill(cx - 62, cy + 44, cx + 62, cy + 53, FONDO);
            for (int i = 0; i < 30; i++) {
                if (i < k * 30) g.fill(cx - 60 + i * 4, cy + 46, cx - 57 + i * 4, cy + 51, i > 22 ? ROJO : AMARILLO);
            }
            g.drawCenteredString(mc.font, "CARGANDO POSITRONES " + (int) (k * 100) + "%", cx, cy + 57, AMARILLO);
        }

        // Armamento.
        String nombre = rifle ? "RIFLE DE POSITRONES" : u.empunada() == 0 ? "HOJA TÁCTICA" : "LANZA CORTA";
        panel(g, mc, 10, h - 80, 168, 70, "ARMAMENTO", AMBAR);
        g.drawString(mc.font, nombre, 16, h - 64, AMARILLO);
        g.drawString(mc.font, "[" + tecla(TercerImpactoClient.ARMA) + "] " + (u.esperaArma() == 0 ? "LISTA"
                : "ENFRIANDO " + (u.esperaArma() / 20 + 1) + "s"), 16, h - 52, u.esperaArma() == 0 ? 0xFF80E060 : 0xFFFF7060);
        g.drawString(mc.font, "[" + tecla(TercerImpactoClient.ESCUDO) + "] CAMPO A.T. " + (u.barreraActiva() > 0 ? "ACTIVO"
                : u.esperaEscudo() == 0 ? "LISTO" : (u.esperaEscudo() / 20 + 1) + "s"), 16, h - 40,
                u.barreraActiva() > 0 ? AMBAR : 0xFFE0D0C0);
        g.drawString(mc.font, rifle ? "Agacharse: salir" : "[" + tecla(TercerImpactoClient.CAMBIAR) + "] cambiar arma", 16, h - 24,
                0xFFA08070);

        // Integridad en celdas.
        panel(g, mc, w - 178, h - 46, 168, 36, "INTEGRIDAD " + u.integridad() + "%", u.integridad() < 35 ? ROJO : AMBAR);
        for (int i = 0; i < 20; i++) {
            g.fill(w - 172 + i * 8, h - 29, w - 166 + i * 8, h - 16,
                    i * 5 < u.integridad() ? (u.integridad() < 35 ? ROJO : AMARILLO) : 0x50FFFFFF);
        }

        if (critico) {
            if (parpadeo) {
                franjas(g, cx - 90, h - 74, 180, 6, t);
                franjas(g, cx - 90, h - 50, 180, 6, t);
            }
            g.drawCenteredString(mc.font, u.energia() <= 0 ? "SIN ENERGÍA" : u.integridad() < 35 ? "ALERTA · BLINDAJE CRÍTICO"
                    : "ALERTA · ENERGÍA BAJA", cx, h - 63, parpadeo ? 0xFFFF4040 : AMARILLO);
        }
    }

    /** La barra que se disputa y el aro que marca el momento justo. */
    private static void dibujarDuelo(GuiGraphics g, Minecraft mc, Unidad u, int cx, int cy) {
        int t = u.tiempoDuelo(), fase = t % 20, barra = u.duelo();
        franjas(g, cx - 130, cy + 30, 260, 6, t * 3);
        g.fill(cx - 130, cy + 36, cx + 130, cy + 74, FONDO);
        g.drawCenteredString(mc.font, "CHOQUE DE CAMPOS A.T.", cx, cy + 40, AMARILLO);
        int corte = cx - 120 + barra * 240 / 100;
        g.fill(cx - 120, cy + 52, corte, cy + 64, 0xFFFFA820);
        g.fill(corte, cy + 52, cx + 120, cy + 64, 0xFFA01E5A);
        g.fill(corte - 2, cy + 49, corte + 2, cy + 67, 0xFFFFFFFF);
        g.drawString(mc.font, "SINCRO " + u.sincro() + "%", cx - 120, cy + 76, AMARILLO);
        String quedan = (Unidad.DUELO_MAX - t) / 20 + " s";
        g.drawString(mc.font, quedan, cx + 120 - mc.font.width(quedan), cy + 76, AMARILLO);
        // El aro se cierra sobre el centro: pulsar cuando coincide vale el triple.
        boolean justo = fase >= 15 || fase <= 3;
        hexagono(g, cx, cy, 16, justo ? 0xFFFFFFFF : AMBAR, 0);
        int r = 16 + (fase <= 3 ? 0 : (20 - fase) * 2);
        hexagono(g, cx, cy, r, justo ? 0xFFFFFFFF : ROJO, 0);
        g.drawCenteredString(mc.font, "¡PULSÁ ESPACIO!", cx, cy - 52, t / 4 % 2 == 0 ? 0xFFFFFFFF : 0xFFFF5050);
        if (justo) g.drawCenteredString(mc.font, "¡AHORA!", cx, cy - 40, AMARILLO);
    }

    private static String tecla(KeyMapping k) {
        return k.getTranslatedKeyMessage().getString();
    }

    private CabinaHud() { }
}
