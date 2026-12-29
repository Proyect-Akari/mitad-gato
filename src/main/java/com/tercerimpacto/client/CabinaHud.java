package com.tercerimpacto.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.monster.Enemy;

import com.tercerimpacto.vehiculo.Unidad;

/** La cabina: integridad, sincronía, energía, armas y radar. */
public final class CabinaHud {
    private static CameraType anterior;

    /** Al subir pasa a tercera persona; al bajar vuelve a la cámara que tenías. */
    static void camara() {
        Minecraft mc = Minecraft.getInstance();
        boolean dentro = mc.player != null && mc.player.getVehicle() instanceof Unidad;
        if (dentro && anterior == null) {
            anterior = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!dentro && anterior != null) {
            mc.options.setCameraType(anterior);
            anterior = null;
        }
    }

    static void dibujar(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null
                || !(mc.player.getVehicle() instanceof Unidad u)) return;
        int w = g.guiWidth(), h = g.guiHeight();
        // Marco de cabina en las esquinas.
        for (int[] e : new int[][] {{4, 4, 1, 1}, {w - 4, 4, -1, 1}, {4, h - 4, 1, -1}, {w - 4, h - 4, -1, -1}}) {
            g.fill(Math.min(e[0], e[0] + e[2] * 40), Math.min(e[1], e[1] + e[3] * 2), Math.max(e[0], e[0] + e[2] * 40), Math.max(e[1], e[1] + e[3] * 2), Paleta.AMBAR);
            g.fill(Math.min(e[0], e[0] + e[2] * 2), Math.min(e[1], e[1] + e[3] * 40), Math.max(e[0], e[0] + e[2] * 2), Math.max(e[1], e[1] + e[3] * 40), Paleta.AMBAR);
        }
        int x = w - 140, y = 12;
        g.fill(x - 6, y - 4, x + 132, y + 82, Paleta.ACERO_OSCURO);
        g.drawString(mc.font, u.getType().getDescription().getString().toUpperCase(), x, y, Paleta.AMBAR);
        barra(g, mc, x, y + 14, "Integridad", u.integridad(), 100, u.integridad() < 35 ? Paleta.CARMESI_CLARO : 0xFF60C060);
        barra(g, mc, x, y + 36, "Sincronía", u.sincro(), 100, Paleta.VIOLETA);
        int s = u.energia() / 20;
        barra(g, mc, x, y + 58, "Energía " + s / 60 + ":" + String.format("%02d", s % 60), u.energia(), Unidad.AUTONOMIA,
                s < 60 ? Paleta.CARMESI_CLARO : Paleta.AMBAR);
        String arma = (u.cual() == 1 ? "Rifle" : u.empunada() == 0 ? "Hoja" : "Lanza") + " [" + tecla(TercerImpactoClient.ARMA) + "] "
                + (u.esperaArma() == 0 ? "§alisto" : "§7" + (u.esperaArma() / 20 + 1) + "s");
        String barrera = (u.barreraActiva() > 0 ? "§6" : "") + "Campo A.T. [" + tecla(TercerImpactoClient.ESCUDO) + "] "
                + (u.esperaEscudo() == 0 ? "§alista" : "§7" + (u.esperaEscudo() / 20 + 1) + "s");
        if (u.cual() == 0) g.drawString(mc.font, "Cambiar arma [" + tecla(TercerImpactoClient.CAMBIAR) + "]", 12, h - 56, Paleta.HUESO);
        g.drawString(mc.font, arma, 12, h - 44, Paleta.HUESO);
        g.drawString(mc.font, barrera, 12, h - 32, Paleta.HUESO);
        g.drawString(mc.font, "Agacharse: salir", 12, h - 20, Paleta.ACERO);
        double cerca = 999;
        for (var e : mc.level.entitiesForRendering()) {
            if (e instanceof Enemy && e.isAlive()) cerca = Math.min(cerca, e.distanceTo(u));
        }
        g.drawCenteredString(mc.font, cerca < 999 ? "§cBlanco a " + (int) cerca + " m" : "§7Sin contactos", w / 2, 10, Paleta.HUESO);
        if (u.energia() <= 0) g.drawCenteredString(mc.font, "§cSIN ENERGÍA", w / 2, h / 2 - 30, Paleta.HUESO);
    }

    private static String tecla(KeyMapping k) {
        return k.getTranslatedKeyMessage().getString();
    }

    private static void barra(GuiGraphics g, Minecraft mc, int x, int y, String nombre, int v, int max, int color) {
        g.drawString(mc.font, nombre + (max == 100 ? " " + v + "%" : ""), x, y, Paleta.HUESO);
        g.fill(x, y + 10, x + 124, y + 15, 0xFF303038);
        g.fill(x, y + 10, x + 124 * v / max, y + 15, color);
    }

    private CabinaHud() { }
}
