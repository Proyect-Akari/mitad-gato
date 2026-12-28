package com.tercerimpacto.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import com.tercerimpacto.progreso.OrdenTerminalPayload;

/** Los tres trabajos: empalmar cables, clasificar suministros y dosificar carbón. */
public class TrabajoScreen extends Screen {
    private static final int ANCHO = 280, ALTO = 170;
    private static final String[] COLORES = {"Rojo", "Azul", "Amarillo", "Verde", "Blanco"};
    private static final int[] TINTAS = {0xFFD84030, 0xFF3A78E0, 0xFFE8C040, 0xFF4CB050, 0xFFE8E8E8};
    private static final String[] GRUPOS = {"Comida", "Médico", "Munición", "Repuestos"};
    private static final String[][] COSAS = {
            {"Lata de arroz", "Ración seca", "Bolsa de sal", "Caldo en polvo", "Galletas de campaña"},
            {"Venda estéril", "Dosis calmante", "Parche cuadrado", "Jeringa sellada", "Gasas"},
            {"Caja de 9 mm", "Cartucho aturdidor", "Balas perforantes", "Cargador vacío", "Carga disruptora"},
            {"Relé quemado", "Filtro de aire", "Fusible", "Cable trenzado", "Celda de litio"}};

    private final String juego;
    private final Random azar = new Random();
    private final List<Integer> derecha = new ArrayList<>();
    private final boolean[] unido = new boolean[5];
    private int elegido = -1, errores, ronda, aciertos, grupo, meta, suma, ticks;
    private String cosa = "", aviso = "";
    private boolean fin;

    public TrabajoScreen(String juego) {
        super(Component.literal("Trabajo"));
        this.juego = juego;
        for (int i = 0; i < 5; i++) derecha.add(i);
        Collections.shuffle(derecha, azar);
        nuevaCosa();
        meta = 23 + azar.nextInt(60);
    }

    private int izq() { return (width - ANCHO) / 2; }
    private int arriba() { return (height - ALTO) / 2; }

    private void boton(String texto, int x, int y, int ancho, Runnable accion) {
        addRenderableWidget(Button.builder(Component.literal(texto), b -> accion.run())
                .bounds(izq() + x, arriba() + y, ancho, 18).build());
    }

    @Override
    protected void init() {
        if (fin) {
            boton("Salir", 90, 140, 100, this::onClose);
            return;
        }
        switch (juego) {
            case "empalme" -> {
                for (int i = 0; i < 5; i++) {
                    int n = i;
                    boton("Cable " + COLORES[i], 12, 28 + i * 22, 90, () -> elegido = n);
                    boton("Borne " + COLORES[derecha.get(i)], 178, 28 + i * 22, 90, () -> empalmar(derecha.get(n)));
                }
            }
            case "clasificar" -> {
                for (int i = 0; i < 4; i++) {
                    int n = i;
                    boton(GRUPOS[i], 8 + i * 67, 110, 63, () -> clasificar(n));
                }
            }
            default -> {
                int[] pesos = {1, 5, 10, 25};
                for (int i = 0; i < 4; i++) {
                    int n = pesos[i];
                    boton("+" + n + " g", 8 + i * 67, 92, 63, () -> suma += n);
                }
                boton("Vaciar", 60, 116, 70, () -> {
                    suma = 0;
                    errores++;
                });
                boton("Entregar", 150, 116, 70, () -> terminar(Math.max(0,
                        100 - Math.abs(meta - suma) * 8 - errores * 10 - ticks / 40)));
            }
        }
    }

    private void empalmar(int borne) {
        if (elegido < 0) {
            aviso = "Elegí primero un cable.";
        } else if (elegido != borne) {
            errores++;
            aviso = "Chispazo: ese no era.";
        } else {
            unido[borne] = true;
            aviso = "Empalmado.";
            boolean todos = true;
            for (boolean u : unido) todos &= u;
            if (todos) terminar(Math.max(0, 100 - errores * 15 - ticks / 20));
        }
        elegido = -1;
    }

    private void nuevaCosa() {
        grupo = azar.nextInt(4);
        cosa = COSAS[grupo][azar.nextInt(COSAS[grupo].length)];
    }

    private void clasificar(int cual) {
        if (cual == grupo) aciertos++;
        aviso = cual == grupo ? "Bien." : "Iba en " + GRUPOS[grupo] + ".";
        if (++ronda >= 10) terminar(aciertos * 10);
        else nuevaCosa();
    }

    private void terminar(int nota) {
        fin = true;
        aviso = "Resultado: " + nota + "%.";
        ClientPacketDistributor.sendToServer(new OrdenTerminalPayload("trabajo", "resultado", nota));
        rebuildWidgets();
    }

    @Override
    public void tick() {
        if (!fin) ticks++;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        int x = izq(), y = arriba(), medio = x + ANCHO / 2;
        g.fill(x - 3, y - 3, x + ANCHO + 3, y + ALTO + 3, 0xFFB5521B);
        g.fill(x, y, x + ANCHO, y + ALTO, 0xF40C0E12);
        String titulo = switch (juego) {
            case "empalme" -> "TABLERO: unir cada cable con su borne";
            case "clasificar" -> "BODEGA: guardar cada cosa en su sitio " + Math.min(10, ronda + 1) + "/10";
            default -> "LAVADERO: pesar el carbón activado justo";
        };
        g.drawString(font, titulo, x + 8, y + 8, Paleta.AMBAR);
        if (!fin) {
            if (juego.equals("empalme")) {
                for (int i = 0; i < 5; i++) {
                    g.fill(x + 104, y + 33 + i * 22, x + 112, y + 41 + i * 22, TINTAS[i]);
                    g.fill(x + 168, y + 33 + i * 22, x + 176, y + 41 + i * 22, TINTAS[derecha.get(i)]);
                    if (unido[i]) g.fill(x + 112, y + 36 + i * 22, x + 168, y + 38 + derecha.indexOf(i) * 22, TINTAS[i]);
                }
            } else if (juego.equals("clasificar")) {
                g.drawString(font, cosa, medio - font.width(cosa) / 2, y + 60, 0xFF7FF0FF);
            } else {
                String a = "Receta: " + meta + " gramos", b = "En la balanza: " + suma + " g";
                g.drawString(font, a, medio - font.width(a) / 2, y + 40, 0xFFE6E2D8);
                g.drawString(font, b, medio - font.width(b) / 2, y + 60, 0xFF7FF0FF);
            }
        }
        g.drawString(font, aviso, medio - font.width(aviso) / 2, y + (juego.equals("empalme") && !fin ? 150 : 76), 0xFFE6E2D8);
        super.render(g, mouseX, mouseY, parcial);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float parcial) { }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
