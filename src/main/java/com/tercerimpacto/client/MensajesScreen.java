package com.tercerimpacto.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.social.ChatPayload;
import com.tercerimpacto.social.Mensajes;
import com.tercerimpacto.social.MensajesPayload;

/** El chat del celular. */
public class MensajesScreen extends Screen {
    private static final int ANCHO = 300, ALTO = 214;
    private MensajesPayload datos;
    private EditBox caja;

    public MensajesScreen(MensajesPayload datos) {
        super(Component.literal("Mensajes"));
        this.datos = datos;
    }

    static void recibir(MensajesPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof MensajesScreen s) {
            s.datos = p;
            s.rebuildWidgets();
        } else if (p.abrir()) {
            mc.setScreen(new MensajesScreen(p));
        }
    }

    private int izq() { return (width - ANCHO) / 2; }
    private int arriba() { return Math.max(4, (height - ALTO) / 2); }

    @Override
    protected void init() {
        int x = izq(), y = arriba();
        for (int i = 0; i < Mensajes.CONTACTOS; i++) {
            int contacto = i;
            int sin = i < datos.sinLeer().size() ? datos.sinLeer().get(i) : 0;
            Button b = Button.builder(Component.literal(Rol.values()[i].nombre.split(" ")[0] + (sin > 0 ? " (" + sin + ")" : "")),
                    z -> ClientPacketDistributor.sendToServer(new ChatPayload(contacto, "", ChatPayload.VER)))
                    .bounds(x + 6 + i * 73, y + 20, 69, 16).build();
            b.active = i != datos.contacto();
            addRenderableWidget(b);
        }
        String escrito = caja == null ? "" : caja.getValue();
        caja = new EditBox(font, x + 6, y + ALTO - 22, ANCHO - 70, 16, Component.literal("Mensaje"));
        caja.setMaxLength(200);
        caja.setValue(escrito);
        addRenderableWidget(caja);
        setInitialFocus(caja);
        addRenderableWidget(Button.builder(Component.literal("Enviar"), z -> mandar())
                .bounds(x + ANCHO - 60, y + ALTO - 22, 54, 16).build());
        if (!datos.boton().isEmpty()) {
            addRenderableWidget(Button.builder(Component.literal(datos.boton()),
                    z -> ClientPacketDistributor.sendToServer(new ChatPayload(datos.contacto(), "", ChatPayload.FAVOR)))
                    .bounds(x + 6, y + ALTO - 42, ANCHO - 12, 16).build());
        }
    }

    private void mandar() {
        if (caja.getValue().isBlank()) return;
        ClientPacketDistributor.sendToServer(new ChatPayload(datos.contacto(), caja.getValue(), ChatPayload.ENVIAR));
        caja.setValue("");
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == 257 || e.key() == 335) {
            mandar();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        int x = izq(), y = arriba();
        g.fill(x - 4, y - 4, x + ANCHO + 4, y + ALTO + 4, 0xFF1B1D22);
        g.fill(x, y, x + ANCHO, y + ALTO, 0xF60E1318);
        g.fill(x, y, x + ANCHO, y + 17, 0xFF5E1C1A);
        g.drawString(font, "WILLE · mensajes con " + Rol.values()[datos.contacto()].nombre, x + 8, y + 5, 0xFFF2E6D8);
        record Renglon(FormattedCharSequence texto, boolean mio) { }
        List<Renglon> renglones = new ArrayList<>();
        for (String linea : datos.lineas()) {
            String[] p = linea.split("\\|", 2);
            for (var parte : font.split(Component.literal(p.length > 1 ? p[1] : p[0]), 210)) {
                renglones.add(new Renglon(parte, p[0].equals("yo")));
            }
            renglones.add(new Renglon(null, false));
        }
        int abajo = y + ALTO - (datos.boton().isEmpty() ? 26 : 46);
        int fy = abajo - 6;
        for (int i = renglones.size() - 1; i >= 0 && fy > y + 40; i--) {
            Renglon r = renglones.get(i);
            if (r.texto() == null) {
                fy -= 3;
                continue;
            }
            int ancho = font.width(r.texto());
            int rx = r.mio() ? x + ANCHO - ancho - 14 : x + 12;
            g.fill(rx - 4, fy - 2, rx + ancho + 4, fy + 9, r.mio() ? 0xFF2F5C46 : 0xFF2A323C);
            g.drawString(font, r.texto(), rx, fy, 0xFFEDE9DF);
            fy -= 11;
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
