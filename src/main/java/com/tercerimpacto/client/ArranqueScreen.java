package com.tercerimpacto.client;

import java.util.Random;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.tercerimpacto.progreso.OrdenTerminalPayload;

/** Arranque en tres pasos: anclajes (memoria), enlace neural (pulso) y reactor (puntería). */
public class ArranqueScreen extends Screen {
    private static final String[] ANCLAJES = {"Hombros", "Cadera", "Cuello", "Piernas"};
    private static final int[] COLOR = {0xFFC0303A, 0xFF3C9A50, 0xFF3A70C0, 0xFFC09030};
    private final String unidad;
    private final int[] orden = new int[5];
    private int paso, puesto, errores, aciertos;
    private long desde = System.currentTimeMillis();
    private double nivel = 30, firme;
    private int zona = 70;
    private boolean enviado;

    public ArranqueScreen(String unidad) {
        super(Component.literal("Arranque"));
        this.unidad = unidad;
        Random azar = new Random();
        for (int i = 0; i < orden.length; i++) orden[i] = azar.nextInt(4);
    }

    @Override
    protected void init() {
        clearWidgets();
        if (paso != 0) return;
        for (int i = 0; i < 4; i++) {
            int cual = i;
            addRenderableWidget(Button.builder(Component.literal(ANCLAJES[i]), b -> anclar(cual))
                    .bounds(width / 2 - 122 + i * 62, height / 2 + 20, 58, 20).build());
        }
    }

    private long pasado() {
        return System.currentTimeMillis() - desde;
    }

    private int encendido() {
        long t = pasado() - 800;
        return t < 0 || t >= orden.length * 700L || t % 700 > 500 ? -1 : orden[(int) (t / 700)];
    }

    private void anclar(int cual) {
        if (pasado() < 800 + orden.length * 700L) return;
        if (orden[puesto] != cual) {
            errores++;
            puesto = 0;
            desde = System.currentTimeMillis();
            if (errores > 2) terminar(0);
        } else if (++puesto == orden.length) {
            avanzar();
        }
    }

    private void avanzar() {
        paso++;
        desde = System.currentTimeMillis();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_POWER_SELECT, 1.0F, 0.6F));
        init();
    }

    private int aguja() {
        long t = pasado() / 6 % 400;
        return (int) (t < 200 ? t : 400 - t);
    }

    private void pulso() {
        if (paso == 1) {
            nivel = Math.min(100, nivel + 9);
        } else if (paso == 2) {
            int a = aguja();
            if (a >= zona && a <= zona + 34) {
                aciertos++;
                zona = 10 + (int) (Math.random() * 140);
                if (aciertos >= 2) terminar(Math.max(40, 100 - errores * 15));
            } else if (++errores > 4) {
                terminar(0);
            }
        }
    }

    @Override
    public void tick() {
        if (paso != 1) return;
        nivel = Math.max(0, nivel - 1.6);
        if (nivel >= 45 && nivel <= 75) firme++;
        if (firme >= 80) avanzar();
        else if (pasado() > 30000) terminar(0);
    }

    private void terminar(int sincro) {
        if (enviado) return;
        enviado = true;
        ClientPacketDistributor.sendToServer(new OrdenTerminalPayload("arranque", "fin", sincro));
        onClose();
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        if (e.key() == 32 && paso > 0) {
            pulso();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        int x = width / 2 - 130, y = height / 2 - 60;
        g.fill(x, y, x + 260, y + 110, Paleta.ACERO_OSCURO);
        g.fill(x, y, x + 260, y + 2, Paleta.AMBAR);
        g.drawCenteredString(font, unidad.toUpperCase() + " · ARRANQUE " + (paso + 1) + "/3", width / 2, y + 8, Paleta.AMBAR);
        String guia = paso == 0 ? "Mirá la secuencia de anclajes y repetila" : paso == 1
                ? "Enlace neural: espacio para mantenerte en la franja" : "Reactor: espacio dentro de la franja, dos veces";
        g.drawCenteredString(font, guia, width / 2, y + 24, Paleta.HUESO);
        if (paso == 0) {
            int luz = encendido();
            for (int i = 0; i < 4; i++) g.fill(width / 2 - 122 + i * 62, y + 46, width / 2 - 64 + i * 62, y + 72,
                    i == luz ? COLOR[i] : 0xFF2A2E36);
            g.drawCenteredString(font, puesto + "/5", width / 2, y + 36, Paleta.HUESO);
        } else {
            int bx = width / 2 - 100, by = y + 50;
            g.fill(bx, by, bx + 200, by + 16, 0xFF303038);
            if (paso == 1) {
                g.fill(bx + 90, by, bx + 150, by + 16, 0xFF3C9A50);
                int n = bx + (int) (nivel * 2);
                g.fill(n - 1, by - 3, n + 2, by + 19, 0xFFFFFFFF);
                g.fill(bx, by + 24, bx + (int) (firme * 200 / 80), by + 29, Paleta.AMBAR);
            } else {
                g.fill(bx + zona, by, bx + zona + 34, by + 16, 0xFF3C9A50);
                g.fill(bx + aguja(), by - 3, bx + aguja() + 2, by + 19, 0xFFFFFFFF);
                g.drawCenteredString(font, aciertos + "/2", width / 2, by + 24, Paleta.HUESO);
            }
        }
        super.render(g, mouseX, mouseY, parcial);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float parcial) { }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
