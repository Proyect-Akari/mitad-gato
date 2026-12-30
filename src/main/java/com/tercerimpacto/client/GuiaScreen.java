package com.tercerimpacto.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GuiaScreen extends Screen {
    private static final String[][] PAGINAS = {
            {"Lo básico", "Tecla J: lista de misiones.", "Celular: llamar y escribir a la gente.", "Ducha o agua: sacan el polvo.", "Venda: cortes. Parche: quemaduras y golpes.", "De noche, abrigate o buscá un fuego."},
            {"Accesos", "La tarjeta abre tus áreas.", "Escribí «permiso» a quien manda.", "Misato te hace una entrevista.", "Ganzúa: agachada + cortador en la puerta.", "Cortador: 3 hierro, 1 cuero, 1 redstone."},
            {"Sigilo", "Cuatro patas para entrar en rejillas.", "Conducto de techo: entrá en la corriente,", "mirá arriba para subir, agachate para bajar.", "Por la espalda, sin nada en la mano:", "golpe noquea, clic derecho desarma."},
            {"Expediente", "Agachada y quieta 5 s en la sala indicada.", "/expediente muestra lo encontrado.", "El ojo lleno: te atrapan."},
            {"Aldea y trabajo", "/aldea y /aldea entregar.", "Mensaje «contrato», o /contrato.", "«registros», /album, /expedientes.", "Radio: agachada, mano vacía."},
            {"Electricidad", "Grupo electrógeno + cable + foco.", "Cargalo con carbón.", "El relé corta la línea."},
            {"Nuevo", "Cámaras: agachada + cortador las apaga.", "Gorra+bufanda y suéter civil: disfraz.", "Sacá la tarjeta a técnicos por la espalda.", "El caldo abriga. Dormí limpia."},
            {"Máquinas", "Batería, lámpara UV y extractor van al cable.", "Un pilar cableado se apaga sin corriente.", "Égida y Centinela: /unidades y clic derecho. B ataca, N campo A.T., V arma.", "Pescá en agua purificada."},
            {"Jefes", "Se llaman con sus sellos (8 fragmentos y un bloque).", "Hueso: Nefilim. Hierro: Behemot. Oro: Ofanim.", "Rojo es rayo o pisotón, ámbar es lluvia.", "Saltá la onda del pisotón."},
            {"Qué hago ahora", "/historia: tu paso actual y cómo hacerlo.", "La lista [J] muestra «Historia».", "La historia tiene un final."},
            {"Alarmas", "Cada 3 días un Ángel va hacia la aldea.", "Tenés 45 s: /unidades pedir y subí.", "Si llega, quedan escombros y daños.", "Asuka o Mari salen con la otra unidad."},
            {"En el EVA", "B ataca, N campo A.T., V cambia arma.", "El cable recarga; se corta por la espalda", "o a más de 64 bloques.", "Se reconecta volviendo al puesto.", "El rifle rompe el terreno para siempre."},
            {"Salto", "Espacio: salto con propulsores.", "Vas hacia donde mirás y caés golpeando.", "Clic en el aire: bajar antes."},
            {"Combate", "Ctrl + avanzar: correr, cada vez más rápido.", "Clic izquierdo: puño, puño, patada.", "Clic derecho: cubrirte con los brazos.", "La sincronía sube acertando y aguantando."},
            {"Duelo", "Si su ataque choca con tu guardia,", "tu campo o tu golpe, hay duelo.", "Pulsá espacio; cuando el aro cierra,", "vale el triple. La sincronía suma fuerza."},
            {"Para probar", "/ark chapter 2   /ark weather 1", "/ark set_trust misato 60", "/ark set_honor 90   /ark contract 4", "/ark debug_ai   /ark operacion"}};
    private int pagina;

    public GuiaScreen() {
        super(Component.literal("Guía"));
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("< Anterior"), b -> pagina = (pagina + PAGINAS.length - 1) % PAGINAS.length)
                .bounds(width / 2 - 130, height / 2 + 50, 80, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Siguiente >"), b -> pagina = (pagina + 1) % PAGINAS.length)
                .bounds(width / 2 + 50, height / 2 + 50, 80, 18).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float parcial) {
        g.fill(width / 2 - 140, height / 2 - 75, width / 2 + 140, height / 2 + 75, Paleta.ACERO_OSCURO);
        String[] p = PAGINAS[pagina];
        g.drawCenteredString(font, "Guía · " + p[0] + " (" + (pagina + 1) + "/" + PAGINAS.length + ")", width / 2, height / 2 - 64, Paleta.AMBAR);
        for (int i = 1; i < p.length; i++) g.drawString(font, p[i], width / 2 - 128, height / 2 - 48 + i * 14, 0xFFE0E0E0);
        super.render(g, mouseX, mouseY, parcial);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float parcial) { }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
