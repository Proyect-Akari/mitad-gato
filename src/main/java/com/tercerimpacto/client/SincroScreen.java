package com.tercerimpacto.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.tercerimpacto.progreso.OrdenTerminalPayload;

/** Prueba de sincronización: detener la onda dentro de la franja, cinco veces. */
public class SincroScreen extends Screen {
    private static final int ANCHO = 240, ALTO = 110, RONDAS = 5;
    private int ticks, ronda, total;
    private String ultimo = "Pulsa FIJAR cuando la onda cruce la franja.";
    private boolean enviado;

    public SincroScreen() {
        super(Component.literal("Sincronización"));
    }

    private int izq() { return (width - ANCHO) / 2; }
    private int arriba() { return (height - ALTO) / 2; }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("FIJAR"), b -> fijar())
                .bounds(izq() + 70, arriba() + ALTO - 24, 100, 18).build());
    }

    @Override
    public void tick() {
        ticks++;
    }

    /** Posición de la onda, de -1 a 1; cada ronda va más rápido. */
    private float onda(float parcial) {
        return (float) Math.sin((ticks + parcial) * (0.09 + ronda * 0.035));
    }

    private void fijar() {
        if (ronda >= RONDAS) {
            onClose();
            return;
        }
        float error = Math.abs(onda(0));
        int puntos = error < 0.12F ? 100 : error < 0.3F ? 65 : error < 0.55F ? 30 : 0;
        ultimo = puntos == 100 ? "Sincronía perfecta" : puntos > 0 ? "Conexión parcial" : "Rechazo del sistema";
        total += puntos;
        if (++ronda == RONDAS) {
            ultimo = "Resultado: " + total / RONDAS + "%. Pulsa FIJAR para salir.";
            enviar();
        }
    }

    private void enviar() {
        if (enviado) return;
        enviado = true;
        ClientPacketDistributor.sendToServer(new OrdenTerminalPayload("sincro", "resultado", total / RONDAS));
    }

    @Override
    public void onClose() {
        enviar(); // abandonar cuenta lo conseguido hasta ahora
        super.onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        int x = izq(), y = arriba();
        g.fill(x - 3, y - 3, x + ANCHO + 3, y + ALTO + 3, 0xFFB5521B);
        g.fill(x, y, x + ANCHO, y + ALTO, 0xF40C0E12);
        g.drawString(font, "PRUEBA DE SINCRONIZACIÓN " + Math.min(RONDAS, ronda + 1) + "/" + RONDAS, x + 8, y + 6, Paleta.AMBAR);
        int medio = x + ANCHO / 2;
        g.fill(x + 10, y + 36, x + ANCHO - 10, y + 56, 0xFF1A2028);
        g.fill(medio - 33, y + 36, medio + 33, y + 56, 0xFF6A3A10);
        g.fill(medio - 13, y + 36, medio + 13, y + 56, 0xFFC8721C);
        if (ronda < RONDAS) {
            int px = medio + (int) (onda(parcial) * 108);
            g.fill(px - 2, y + 30, px + 2, y + 62, 0xFF7FF0FF);
        }
        g.drawString(font, ultimo, medio - font.width(ultimo) / 2, y + 70, 0xFFE6E2D8);
        super.render(g, mouseX, mouseY, parcial);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float parcial) { }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
