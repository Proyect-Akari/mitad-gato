package com.tercerimpacto.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.tercerimpacto.progreso.OrdenTerminalPayload;
import com.tercerimpacto.progreso.TerminalPayload;

/** Pantalla común de los aparatos del arca. */
public class TerminalScreen extends Screen {
    private static final int ANCHO = 320, LINEA = 10, BOTON = 16;
    private final TerminalPayload datos;

    public TerminalScreen(TerminalPayload datos) {
        super(Component.literal(datos.titulo()));
        this.datos = datos;
    }

    private static final java.util.regex.Pattern OBJETO = java.util.regex.Pattern.compile("\\{([a-z0-9_]+:[a-z0-9_]+)\\}");

    /** Cambia cada {mod:objeto} por su nombre en el idioma del juego. */
    private static String traducir(String texto) {
        return OBJETO.matcher(texto).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(
                new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getValue(net.minecraft.resources.Identifier.parse(m.group(1)))).getHoverName().getString()));
    }

    public static void recibir(TerminalPayload datos) {
        Minecraft.getInstance().setScreen(datos.terminal().equals("juego_arranque") ? new ArranqueScreen(datos.titulo())
                : datos.terminal().equals("juego_misato") ? new EntrevistaScreen(datos)
                : datos.terminal().equals("juego_guia") ? new GuiaScreen()
                : datos.terminal().equals("juego_precision") ? new PrecisionScreen()
                : datos.terminal().equals("juego_sincro") ? new SincroScreen()
                : datos.terminal().equals("juego_teclado") ? new TecladoScreen(datos.titulo())
                : datos.terminal().equals("juego_trabajo") ? new TrabajoScreen(datos.titulo())
                : new TerminalScreen(datos));
    }

    private int alto() {
        return 30 + datos.lineas().size() * LINEA + (datos.botones().size() + 1) / 2 * BOTON;
    }

    private int izq() { return (width - ANCHO) / 2; }
    private int arriba() { return Math.max(4, (height - alto()) / 2); }

    @Override
    protected void init() {
        int y = arriba() + 24 + datos.lineas().size() * LINEA;
        for (int i = 0; i < datos.botones().size(); i++) {
            String[] b = datos.botones().get(i).split("\\|");
            int valor = datos.valores().get(i);
            Button boton = Button.builder(Component.literal(traducir(b[1])), x -> ClientPacketDistributor.sendToServer(
                    new OrdenTerminalPayload(datos.terminal(), b[0], valor)))
                    .bounds(izq() + 6 + i % 2 * 156, y + i / 2 * BOTON, 152, 14).build();
            boton.active = b[2].equals("1");
            addRenderableWidget(boton);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        int x = izq(), y = arriba(), h = alto();
        g.fill(x - 3, y - 3, x + ANCHO + 3, y + h + 3, 0xFFB5521B);
        g.fill(x, y, x + ANCHO, y + h, 0xF40C0E12);
        g.fill(x, y, x + ANCHO, y + 16, 0xFF5E1C1A);
        g.drawString(font, datos.titulo(), x + 8, y + 4, Paleta.AMBAR);
        for (int i = 0; i < datos.lineas().size(); i++) {
            g.drawString(font, traducir(datos.lineas().get(i)), x + 8, y + 22 + i * LINEA, 0xFFE6E2D8);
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
