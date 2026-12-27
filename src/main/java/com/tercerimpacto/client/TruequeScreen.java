package com.tercerimpacto.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.tercerimpacto.npc.TratoPayload;
import com.tercerimpacto.npc.TruequePayload;

/** Mesa de trueque: lo que pide, lo que da y el precio según tu honor. */
public class TruequeScreen extends Screen {
    private static final int ANCHO = 280, FILA = 30;
    private final TruequePayload datos;

    public TruequeScreen(TruequePayload datos) {
        super(Component.literal(datos.titulo()));
        this.datos = datos;
    }

    private int alto() { return 40 + datos.ofertas().size() * FILA; }
    private int izq() { return (width - ANCHO) / 2; }
    private int arriba() { return Math.max(4, (height - alto()) / 2); }

    @Override
    protected void init() {
        for (int i = 0; i < datos.ofertas().size(); i++) {
            String estado = datos.ofertas().get(i).split("\\|")[4];
            int indice = i;
            Button b = Button.builder(Component.literal(estado.equals("2") ? "Con honor" : "Cambiar"),
                    x -> ClientPacketDistributor.sendToServer(new TratoPayload(datos.entidad(), indice)))
                    .bounds(izq() + ANCHO - 72, arriba() + 38 + i * FILA, 64, 18).build();
            b.active = estado.equals("1");
            addRenderableWidget(b);
        }
    }

    private static ItemStack pila(String id, String n) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)), Integer.parseInt(n));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        int x = izq(), y = arriba(), h = alto();
        g.fill(x - 3, y - 3, x + ANCHO + 3, y + h + 3, 0xFFB5521B);
        g.fill(x, y, x + ANCHO, y + h, 0xF4141018);
        g.fill(x, y, x + ANCHO, y + 30, 0xFF3A2416);
        g.drawString(font, "Trueque · " + datos.titulo(), x + 8, y + 5, 0xFFFFD08A);
        g.drawString(font, "Honor: " + datos.honor(), x + 8, y + 18, 0xFFB8D8A0);
        ItemStack encima = ItemStack.EMPTY;
        for (int i = 0; i < datos.ofertas().size(); i++) {
            String[] o = datos.ofertas().get(i).split("\\|");
            int fy = y + 34 + i * FILA;
            g.fill(x + 4, fy, x + ANCHO - 4, fy + FILA - 3, i == 3 ? 0x40E8B050 : 0x30FFFFFF);
            ItemStack pide = pila(o[0], o[1]), da = pila(o[2], o[3]);
            g.renderItem(pide, x + 12, fy + 5);
            g.renderItemDecorations(font, pide, x + 12, fy + 5);
            g.drawString(font, "➡", x + 36, fy + 9, 0xFFE8A13A);
            g.renderItem(da, x + 50, fy + 5);
            g.renderItemDecorations(font, da, x + 50, fy + 5);
            String nombre = font.plainSubstrByWidth(da.getHoverName().getString(), ANCHO - 150);
            g.drawString(font, nombre, x + 74, fy + 9, 0xFFEDE6D8);
            if (mouseY >= fy && mouseY < fy + FILA) {
                if (mouseX >= x + 12 && mouseX < x + 28) encima = pide;
                if (mouseX >= x + 50 && mouseX < x + 66) encima = da;
            }
        }
        super.render(g, mouseX, mouseY, parcial);
        if (!encima.isEmpty()) g.setTooltipForNextFrame(font, encima, mouseX, mouseY);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float parcial) { }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
