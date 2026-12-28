package com.tercerimpacto.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.tercerimpacto.progreso.OrdenTerminalPayload;

/** La aguja va y viene: hay que soltar tres veces dentro de la franja verde. */
public class PrecisionScreen extends Screen {
    private static final int ANCHO = 200;
    private final long inicio = System.currentTimeMillis();
    private int aciertos;
    private int zona = 80;
    private boolean terminado;

    public PrecisionScreen() {
        super(Component.literal("Desarmado de precisión"));
    }

    private int aguja() {
        long t = (System.currentTimeMillis() - inicio) * (100 + aciertos * 35) / 700 % (ANCHO * 2);
        return (int) (t < ANCHO ? t : ANCHO * 2 - t);
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Soltar (espacio)"), b -> soltar())
                .bounds(width / 2 - 60, height / 2 + 18, 120, 18).build());
    }

    private void soltar() {
        if (terminado) return;
        int a = aguja();
        if (a < zona || a > zona + 36 - aciertos * 6) {
            terminar(false);
        } else if (++aciertos >= 3) {
            terminar(true);
        } else {
            zona = 10 + (int) (Math.random() * (ANCHO - 60));
        }
    }

    private void terminar(boolean bien) {
        terminado = true;
        ClientPacketDistributor.sendToServer(new OrdenTerminalPayload("precision", "fin", bien ? 1 : 0));
        onClose();
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        if (e.key() == 32) {
            soltar();
            return true;
        }
        return super.keyPressed(e);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        int x = width / 2 - ANCHO / 2, y = height / 2 - 20;
        g.fill(x - 10, y - 26, x + ANCHO + 10, y + 62, Paleta.ACERO_OSCURO);
        g.drawCenteredString(font, "Desarmado de precisión · " + aciertos + "/3", width / 2, y - 18, Paleta.AMBAR);
        g.fill(x, y, x + ANCHO, y + 14, 0xFF303038);
        g.fill(x + zona, y, x + zona + 36 - aciertos * 6, y + 14, 0xFF3C9A50);
        g.fill(x + aguja(), y - 3, x + aguja() + 2, y + 17, 0xFFFFFFFF);
        super.render(g, mouseX, mouseY, parcial);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float parcial) { }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
