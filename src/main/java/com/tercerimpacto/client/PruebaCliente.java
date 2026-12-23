package com.tercerimpacto.client;

import com.mojang.logging.LogUtils;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

/** Guion de la prueba automática: marca cuándo sacar cada captura. */
final class PruebaCliente {
    private static int ticks;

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
        if (ticks == 700) marca("ESCENA 4");
        if (ticks == 720) {
            mc.setScreen(null);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        if (ticks >= 720 && ticks < 800) mc.player.setXRot(20);
        if (ticks == 820) {
            mc.setScreen(null);
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if (ticks == 780) marca("ESCENA 5");
    }

    private static void marca(String texto) {
        LogUtils.getLogger().info(texto);
    }
}
