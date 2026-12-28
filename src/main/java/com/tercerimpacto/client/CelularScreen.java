package com.tercerimpacto.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.tercerimpacto.celular.AbrirCelularPayload;
import com.tercerimpacto.celular.Celular;
import com.tercerimpacto.celular.OrdenPayload;
import com.tercerimpacto.npc.Rol;

/** Pantalla del celular. */
public class CelularScreen extends Screen {
    private static final int ANCHO = 256, ALTO = 232;
    private final AbrirCelularPayload datos;

    public CelularScreen(AbrirCelularPayload datos) {
        super(Component.literal("WILLE"));
        this.datos = datos;
    }

    private int izq() { return (width - ANCHO) / 2; }
    private int arriba() { return Math.max(4, (height - ALTO) / 2); }

    @Override
    protected void init() {
        String[] ordenes = {"Llamar", "Seguir", "Esperar", "Libre"};
        for (int i = 0; i < Rol.values().length; i++) {
            for (int a = 0; a < ordenes.length; a++) {
                boton(ordenes[a], izq() + 10 + a * 60, arriba() + 34 + i * 28, 56, i, a);
            }
        }
        int y = arriba() + 34 + Rol.values().length * 28 + 4;
        boton("Suministros", izq() + 10, y, 76, 0, Celular.SUMINISTROS);
        boton("Subir a la nave", izq() + 90, y, 82, 0, Celular.SUBIR);
        boton("Bajar", izq() + 176, y, 70, 0, Celular.BAJAR);
        addRenderableWidget(Button.builder(Component.literal("✉ Mensajes"), b -> ClientPacketDistributor.sendToServer(
                new com.tercerimpacto.social.ChatPayload(0, "", com.tercerimpacto.social.ChatPayload.VER)))
                .bounds(izq() + 10, y + 20, 236, 16).build());
    }

    private void boton(String texto, int x, int y, int ancho, int contacto, int accion) {
        addRenderableWidget(Button.builder(Component.literal(texto), b -> {
            onClose();
            ClientPacketDistributor.sendToServer(new OrdenPayload(contacto, accion));
        }).bounds(x, y, ancho, 16).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        int x = izq(), y = arriba();
        g.fill(x - 4, y - 4, x + ANCHO + 4, y + ALTO + 4, 0xFF1B1D22);
        g.fill(x, y, x + ANCHO, y + ALTO, Paleta.ACERO_OSCURO);
        g.fill(x, y, x + ANCHO, y + 18, 0xFF5E1C1A);
        g.drawString(font, "WILLE · línea segura", x + 8, y + 5, 0xFFF2E6D8);
        for (int i = 0; i < Rol.values().length && i < datos.estados().size(); i++) {
            int fila = y + 23 + i * 28;
            g.drawString(font, Rol.values()[i].nombre, x + 10, fila, 0xFFE8A13A);
            String estado = datos.estados().get(i);
            g.drawString(font, estado, x + ANCHO - 10 - font.width(estado), fila, 0xFF8FB8C8);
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
