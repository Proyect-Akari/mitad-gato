package com.tercerimpacto.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.tercerimpacto.progreso.OrdenTerminalPayload;

public class TecladoScreen extends Screen {
    private final String puerta;
    private String marcado = "";

    public TecladoScreen(String puerta) {
        super(Component.literal("Teclado"));
        this.puerta = puerta;
    }

    @Override
    protected void init() {
        int x = width / 2 - 48, y = height / 2 - 40;
        for (int i = 0; i < 10; i++) {
            String n = Integer.toString((i + 1) % 10);
            int col = i == 9 ? 1 : i % 3, fila = i / 3;
            addRenderableWidget(Button.builder(Component.literal(n), b -> marcar(n))
                    .bounds(x + col * 33, y + fila * 22, 30, 20).build());
        }
    }

    private void marcar(String digito) {
        marcado += digito;
        if (marcado.length() == 6) {
            ClientPacketDistributor.sendToServer(new OrdenTerminalPayload("teclado", puerta, Integer.parseInt(marcado)));
            onClose();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        int x = width / 2, y = height / 2 - 70;
        g.fill(x - 62, y - 8, x + 62, y + 126, 0xF40C0E12);
        g.drawCenteredString(font, "CLAVE DE 6 DÍGITOS", x, y, Paleta.AMBAR);
        g.drawCenteredString(font, "*".repeat(marcado.length()) + "-".repeat(6 - marcado.length()), x, y + 14, 0xFF7FF0FF);
        super.render(g, mouseX, mouseY, parcial);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float parcial) { }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
