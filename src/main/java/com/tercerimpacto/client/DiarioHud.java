package com.tercerimpacto.client;

import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

import com.tercerimpacto.TercerImpacto;

/** Lista desplegable de las misiones del día: se tachan al cumplirlas. */
public final class DiarioHud {
    static List<String> lineas = List.of();
    static boolean abierta = true;

    static void registrar(RegisterGuiLayersEvent evento) {
        evento.registerAboveAll(TercerImpacto.id("diario"), DiarioHud::dibujar);
    }

    private static void dibujar(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null || lineas.isEmpty()
                || mc.getDebugOverlay().showDebugScreen()) return;
        long hechas = lineas.stream().filter(l -> l.split("\\|", 3)[1].equals("1")).count();
        String titulo = (abierta ? "▼ " : "▶ ") + "Hoy " + hechas + "/" + lineas.size() + "  [J]";
        g.pose().pushMatrix();
        g.pose().scale(0.75F, 0.75F);
        int x = 5, y = 48, ancho = 190;
        int alto = abierta ? 14 + lineas.size() * 10 + 22 : 14;
        g.fill(x, y, x + ancho, y + alto, 0x90101014);
        g.fill(x, y, x + 2, y + alto, 0xFFE8882C);
        g.drawString(mc.font, titulo, x + 6, y + 3, 0xFFFFB454);
        if (abierta) {
            int fila = y + 15;
            String tipo = "";
            for (String linea : lineas) {
                String[] p = linea.split("\\|", 3);
                if (!p[0].equals(tipo)) {
                    tipo = p[0];
                    g.drawString(mc.font, tipo.equals("P") ? "§6Principales" : "§bSecundarias", x + 6, fila, 0xFFFFFFFF);
                    fila += 11;
                }
                boolean hecha = p[1].equals("1");
                g.drawString(mc.font, hecha ? "☑ §m" + p[2] : "☐ " + p[2], x + 8, fila, hecha ? 0xFF7FBF6A : 0xFFE6E2D8);
                fila += 10;
            }
        }
        g.pose().popMatrix();
    }

    private DiarioHud() { }
}
