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

        int cordura = yo.getData(Datos.CORDURA);
        if (cordura < 100) {
            g.fill(6, 6, 66, 10, 0x80000000);
            g.fill(6, 6, 6 + cordura * 60 / 100, 10, 0xC0B8C8E8);
        }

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

    private Sentidos() { }
}
