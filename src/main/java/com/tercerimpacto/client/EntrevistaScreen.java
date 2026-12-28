package com.tercerimpacto.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.tercerimpacto.progreso.OrdenTerminalPayload;
import com.tercerimpacto.progreso.TerminalPayload;

public class EntrevistaScreen extends Screen {
    private final TerminalPayload datos;

    public EntrevistaScreen(TerminalPayload datos) {
        super(Component.literal("Entrevista"));
        this.datos = datos;
    }

    @Override
    protected void init() {
        for (int i = 0; i < datos.botones().size(); i++) {
            int n = i;
            addRenderableWidget(Button.builder(Component.literal(datos.botones().get(i)), b -> {
                minecraft.setScreen(null);
                ClientPacketDistributor.sendToServer(new OrdenTerminalPayload("misato", "r", n));
            }).bounds(width / 2 - 140, height / 2 - 10 + i * 24, 280, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        g.fill(width / 2 - 160, height / 2 - 60, width / 2 + 160, height / 2 + 70, Paleta.ACERO_OSCURO);
        g.drawCenteredString(font, datos.titulo(), width / 2, height / 2 - 40, Paleta.AMBAR);
        super.render(g, mouseX, mouseY, parcial);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float parcial) { }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
