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
        if (net.minecraft.client.Minecraft.getInstance().player != null && net.minecraft.client.Minecraft.getInstance().player.getVehicle() instanceof com.tercerimpacto.vehiculo.Unidad) return;
        if (mc.player == null || mc.options.hideGui || mc.screen != null || lineas.isEmpty()
                || mc.getDebugOverlay().showDebugScreen()) return;
        List<String[]> partes = lineas.stream().map(l -> l.split("\\|", 3)).toList();
        long total = partes.stream().filter(p -> p[0].equals("P") || p[0].equals("S")).count();
        long hechas = partes.stream().filter(p -> (p[0].equals("P") || p[0].equals("S")) && p[1].equals("1")).count();
        var tareas = partes.stream().filter(p -> !p[0].equals("H") && !p[0].equals("M")).toList();
        g.pose().pushMatrix();
        g.pose().scale(0.75F, 0.75F);
        int x = 5, y = 48, ancho = 190;
        long grupos = tareas.stream().map(p -> p[0]).distinct().count();
        int alto = 28 + (abierta ? (int) (tareas.size() * 10 + grupos * 11) + 2 : 0);
        g.fill(x, y, x + ancho, y + alto, 0x90101014);
        g.fill(x, y, x + 2, y + alto, 0xFFE8882C);
        for (String[] p : partes) {
            if (p[0].equals("H")) {
                int honor = Integer.parseInt(p[1]);
                int color = honor < 20 ? 0xFFD04038 : honor < 40 ? 0xFFE08030 : honor < 65 ? 0xFFE0C040 : 0xFF60C060;
                g.fill(x + 6, y + 14, x + 86, y + 21, 0xFF303038);
                g.fill(x + 6, y + 14, x + 6 + honor * 80 / 100, y + 21, color);
                g.drawString(mc.font, "Honor " + honor + " · " + p[2], x + 91, y + 14, 0xFFE6E2D8);
            }
        }
        String correo = partes.stream().filter(p -> p[0].equals("M") && !p[1].equals("0")).map(p -> "  §b✉ " + p[1]).findFirst().orElse("");
        g.drawString(mc.font, (abierta ? "▼ " : "▶ ") + "Hoy " + hechas + "/" + total + "  [J]" + correo, x + 6, y + 3, Paleta.AMBAR);
        if (abierta) {
            int fila = y + 27;
            String tipo = "";
            for (String[] p : tareas) {
                if (!p[0].equals(tipo)) {
                    tipo = p[0];
                    g.drawString(mc.font, switch (tipo) {
                        case "A" -> "§c¡Evento!";
                        case "B" -> "§cCuerpo";
                        case "K" -> "§bContrato";
                        case "E" -> "§6Expediente Akagi";
                        case "Y" -> "§fHistoria";
                        case "P" -> "§6Principales";
                        case "S" -> "§bSecundarias";
                        case "C" -> "§dCon horario";
                        default -> "§eEncargos";
                    }, x + 6, fila, 0xFFFFFFFF);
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
