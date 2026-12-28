package com.tercerimpacto.client;

import com.mojang.logging.LogUtils;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/** Guion de la prueba automática: marca cuándo sacar cada captura. */
final class PruebaCliente {
    private static int ticks;
    private static int dialogo;
    private static int celular;
    private static int terminal;
    private static int libro;
    private static int social;

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ticks++;
        if (ticks == 5) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            marca("PRUEBA: dentro del mundo");
        }
        if (ticks >= 20 && ticks <= 260) {
            mc.player.setYRot(0);
            mc.player.setXRot(8);
        }
        if (ticks == 200) marca("ESCENA 1");
        if (ticks == 320) mc.options.keyUse.setDown(true);
        if (ticks == 350) marca("ESCENA 2");
        if (ticks == 420) mc.options.setCameraType(CameraType.FIRST_PERSON);
        if (ticks == 440) marca("ESCENA 3");
        if (ticks == 520) mc.options.keyUse.setDown(false);
        if ((mc.screen instanceof TruequeScreen || mc.screen instanceof MensajesScreen) && ++social > 140) {
            mc.setScreen(null);
            social = 0;
        }
        if (mc.screen instanceof CelularScreen && ++celular > 400) mc.setScreen(null);
        if (mc.screen instanceof TerminalScreen && ++terminal > 420) mc.setScreen(null);
        if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.BookViewScreen) {
            if (++libro == 1) marca("CHEQUEO libro abierto=true");
            if (libro > 200) mc.setScreen(null);
        }
        // La captura del diálogo espera a que la pantalla esté realmente abierta.
        if (dialogo == 0 && (mc.screen instanceof DialogoScreen || ticks >= 850)) dialogo = ticks;
        if (dialogo > 0 && ticks == dialogo + 80) marca("ESCENA 4");
        if (dialogo > 0 && ticks == dialogo + 120) {
            mc.setScreen(null);
            mc.options.hideGui = true;
            mc.options.renderDistance().set(14);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
        // El menú propio se abre un momento después del diálogo, para verlo dibujado.
        if (dialogo > 0 && ticks == dialogo + 140) mc.setScreen(new MenuScreen());
        if (mc.screen instanceof MenuScreen && ticks == dialogo + 190) marca("MENU ABIERTO");
        if (mc.screen instanceof MenuScreen && ticks == dialogo + 240) {
            marca("CHEQUEO menu dibujado=true");
            mc.setScreen(null);
        }
    }

    private static void marca(String texto) {
        LogUtils.getLogger().info(texto);
    }
}
