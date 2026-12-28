package com.tercerimpacto.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Menú propio: el arca sobre un mar de nubes rojas, con su zumbido. */
public class MenuScreen extends Screen {
    /** Para poder volver al menú de siempre (opciones, multijugador, mods). */
    static boolean clasico;
    private int ticks;

    public MenuScreen() {
        super(Component.literal("Tercer Impacto"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 + 30;
        addRenderableWidget(Button.builder(Component.literal("Jugar"), b -> minecraft.setScreen(new SelectWorldScreen(this)))
                .bounds(x, y, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Opciones, multijugador y mods"), b -> {
            clasico = true;
            minecraft.setScreen(new TitleScreen());
        }).bounds(x, y + 24, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Salir"), b -> minecraft.stop()).bounds(x, y + 48, 200, 20).build());
    }

    @Override
    public void tick() {
        if (ticks++ % 80 == 0) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BEACON_AMBIENT, 0.5F, 0.6F));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        g.fillGradient(0, 0, width, height, 0xFF14060A, Paleta.CARMESI);
        long t = System.currentTimeMillis() / 60;
        int horizonte = height / 2;
        // Tres capas de nubes que se corren a distinta velocidad.
        for (int capa = 0; capa < 3; capa++) {
            int color = capa == 0 ? 0x60C0303A : capa == 1 ? 0x808A1020 : 0xC0300810;
            for (int i = 0; i < 14; i++) {
                int ancho = 70 + (i * 37 + capa * 53) % 90;
                int x = (int) ((i * 97 + capa * 41 + t * (capa + 1) / 3) % (width + ancho)) - ancho;
                int y = horizonte + capa * 26 + (i * 13) % 20;
                g.fill(x, y, x + ancho, y + 8, color);
                g.fill(x + 12, y - 5, x + ancho - 20, y, color);
            }
        }
        // El arca, muy lejos: casco largo, torres y quilla.
        int cx = width / 2, y = horizonte - 34;
        g.fill(cx - 110, y, cx + 100, y + 9, 0xFF08090B);
        g.fill(cx + 100, y + 2, cx + 128, y + 7, 0xFF08090B);
        g.fill(cx - 130, y + 2, cx - 110, y + 12, 0xFF08090B);
        for (int d : new int[] {-64, -4, 48}) {
            g.fill(cx + d, y - 8, cx + d + 18, y, 0xFF08090B);
            g.fill(cx + d + 6, y - 15, cx + d + 9, y - 8, 0xFF08090B);
            g.fill(cx + d + 4, y + 9, cx + d + 12, y + 16, 0xFF08090B);
        }
        for (int i = -100; i < 96; i += 12) g.fill(cx + i, y + 4, cx + i + 2, y + 5, Paleta.AMBAR);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        super.render(g, mouseX, mouseY, parcial);
        g.drawCenteredString(font, "T E R C E R   I M P A C T O", width / 2, 24, 0xFFFF5050);
        g.drawCenteredString(font, "14 años después", width / 2, 38, Paleta.AMBAR);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
