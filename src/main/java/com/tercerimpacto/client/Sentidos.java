package com.tercerimpacto.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

import com.tercerimpacto.Datos;
import com.tercerimpacto.TercerImpacto;

/** Oído felino (marcas en el borde) y medidor de cordura. */
public final class Sentidos {
    public static void registrarHud(RegisterGuiLayersEvent evento) {
        evento.registerAboveAll(TercerImpacto.id("sentidos"), Sentidos::dibujar);
    }

    private static void dibujar(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer yo = mc.player;
        if (yo == null || mc.level == null || mc.options.hideGui) return;
        int ancho = g.guiWidth();
        int alto = g.guiHeight();

        oscurecer(g, ancho, alto, Efectos.crisis());
        // En la cabina el medidor solo aparece si la cordura preocupa, y arriba del panel de armamento.
        int cordura = yo.getData(Datos.CORDURA);
        boolean cabina = yo.getVehicle() instanceof com.tercerimpacto.vehiculo.Unidad;
        if (!cabina || cordura < 60) medidor(g, mc, cordura, cabina ? alto - 78 : alto);

        if (!yo.getData(Datos.ES_GATO)) return;
        for (Mob mob : mc.level.getEntitiesOfClass(Mob.class, yo.getBoundingBox().inflate(24),
                m -> m instanceof Enemy && (Math.abs(m.getX() - m.xo) + Math.abs(m.getZ() - m.zo)) > 0.01)) {
            double dx = mob.getX() - yo.getX();
            double dz = mob.getZ() - yo.getZ();
            float angulo = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - yo.getYRot());
            if (Math.abs(angulo) < 40) continue; // ya está a la vista
            double rad = Math.toRadians(angulo);
            int x = ancho / 2 + (int) (Math.sin(rad) * (ancho / 2 - 14));
            int y = alto / 2 - (int) (Math.cos(rad) * (alto / 2 - 14));
            int alfa = (int) Mth.clamp(220 - mob.distanceTo(yo) * 7, 50, 220);
            g.fill(x - 6, y - 1, x + 6, y + 1, (alfa << 24) | 0xE8D8D0);
            g.fill(x - 3, y - 4, x + 3, y - 3, ((alfa / 2) << 24) | 0xE8D8D0);
        }
    }

    /** Los bordes se cierran cuando la cordura se agota. */
    private static void oscurecer(GuiGraphics g, int ancho, int alto, float k) {
        if (k <= 0.0F) return;
        int bandas = 24;
        int hondo = (int) (Math.min(ancho, alto) * (0.3F + 0.2F * k));
        int paso = Math.max(1, hondo / bandas);
        for (int i = 0; i < bandas; i++) {
            float cerca = 1.0F - i / (float) bandas;
            int color = (int) (250 * Math.sqrt(k) * Math.pow(cerca, 1.3)) << 24;
            int a = i * paso;
            g.fill(a, a, ancho - a, a + paso, color);
            g.fill(a, alto - a - paso, ancho - a, alto - a, color);
            g.fill(a, a + paso, a + paso, alto - a - paso, color);
            g.fill(ancho - a - paso, a + paso, ancho - a, alto - a - paso, color);
        }
    }

    /** Medidor de cordura, abajo a la izquierda. */
    private static void medidor(GuiGraphics g, Minecraft mc, int cordura, int alto) {
        int x = 8;
        int y = alto - 22;
        int color = cordura >= 60 ? 0xFF9FD8E8 : cordura >= 25 ? 0xFFE8C468 : 0xFFE0524A;
        // Late cuando está por quebrarse.
        if (cordura < 25 && (System.currentTimeMillis() / 300) % 2 == 0) color = 0xFF8A2A26;
        g.drawString(mc.font, "Cordura " + cordura + "%", x, y - 2, color);
        g.fill(x - 1, y + 8, x + 83, y + 15, 0xC0101014);
        g.fill(x, y + 9, x + cordura * 82 / 100, y + 14, color);
        for (int i = 1; i < 4; i++) g.fill(x + i * 82 / 4, y + 9, x + i * 82 / 4 + 1, y + 14, 0x80101014);
    }

    private Sentidos() { }
}
