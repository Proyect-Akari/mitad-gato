package com.tercerimpacto.client;

import java.util.List;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.tercerimpacto.dialogo.AbrirDialogoPayload;
import com.tercerimpacto.dialogo.ElegirPayload;

/** Pantalla de conversación. */
public class DialogoScreen extends Screen {
    private final AbrirDialogoPayload nodo;
    private int visibles;

    public DialogoScreen(AbrirDialogoPayload nodo) {
        super(Component.literal(nodo.hablante()));
        this.nodo = nodo;
    }

    private int anchoCaja() {
        return Math.min(width - 24, 320);
    }

    @Override
    protected void init() {
        int ancho = anchoCaja();
        int n = Math.max(1, nodo.opciones().size());
        int y = height - 12 - n * 22;
        for (int i = 0; i < nodo.opciones().size(); i++) {
            final int indice = i;
            addRenderableWidget(Button.builder(Component.literal(nodo.opciones().get(i)), b -> {
                onClose();
                ClientPacketDistributor.sendToServer(new ElegirPayload(indice));
            }).bounds((width - ancho) / 2, y + i * 22, ancho, 20).build());
        }
        if (nodo.opciones().isEmpty()) {
            addRenderableWidget(Button.builder(Component.literal("[Irte]"), b -> onClose())
                    .bounds((width - ancho) / 2, y, ancho, 20).build());
        }
    }

    @Override
    public void tick() {
        visibles += 3; // el texto aparece de a poco
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        super.render(g, mouseX, mouseY, parcial);
        int ancho = anchoCaja();
        int izq = (width - ancho) / 2;
        String texto = nodo.texto().substring(0, Math.min(visibles, nodo.texto().length()));
        List<FormattedCharSequence> lineas = font.split(Component.literal(texto), ancho - 16);
        int altoTotal = font.split(Component.literal(nodo.texto()), ancho - 16).size() * 11 + 24;
        int arriba = height - 20 - Math.max(1, nodo.opciones().size()) * 22 - altoTotal;
        g.fill(izq, arriba, izq + ancho, arriba + altoTotal, 0xE0121216);
        g.fill(izq, arriba, izq + 2, arriba + altoTotal, 0xFFB03A32);
        g.drawString(font, nodo.hablante(), izq + 8, arriba + 6, 0xFFE8837A);
        for (int i = 0; i < lineas.size(); i++) {
            g.drawString(font, lineas.get(i), izq + 8, arriba + 20 + i * 11, 0xFFE6E2DC);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
