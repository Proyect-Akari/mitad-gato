package com.tercerimpacto.client;

import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Datos;

/** Temblor y oscuridad con poca cordura, y la mano al fumar en primera persona. */
public final class Efectos {
    private static final int UMBRAL = 25;

    /** 0 = en calma, 1 = cordura agotada. */
    public static float crisis() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return 0.0F;
        if (mc.level.getGameTime() < mc.player.getData(Datos.CALMA_HASTA)) return 0.0F;
        int cordura = mc.player.getData(Datos.CORDURA);
        return cordura >= UMBRAL ? 0.0F : (UMBRAL - cordura) / (float) UMBRAL;
    }

    public static void camara(ViewportEvent.ComputeCameraAngles evento) {
        float k = crisis();
        if (k <= 0.0F) return;
        Minecraft mc = Minecraft.getInstance();
        // Respeta la opción de accesibilidad "Efectos de distorsión".
        float fuerza = k * mc.options.screenEffectScale().get().floatValue();
        double t = mc.player.tickCount + evento.getPartialTick();
        evento.setYaw(evento.getYaw() + (float) (Math.sin(t * 1.9) * Math.sin(t * 0.37)) * 1.4F * fuerza);
        evento.setPitch(evento.getPitch() + (float) (Math.sin(t * 2.3 + 1.7) * 0.9) * fuerza);
        evento.setRoll(evento.getRoll() + (float) Math.sin(t * 0.23) * 3.0F * fuerza);
    }

    public static void niebla(ViewportEvent.RenderFog evento) {
        float k = crisis();
        if (k <= 0.0F) return;
        float lejos = Math.min(evento.getFarPlaneDistance(), 44.0F - 36.0F * k);
        evento.setFarPlaneDistance(lejos);
        evento.setNearPlaneDistance(Math.min(evento.getNearPlaneDistance(), lejos * 0.2F));
    }

    public static void mano(RenderHandEvent evento) {
        LocalPlayer yo = Minecraft.getInstance().player;
        if (yo == null || !yo.isUsingItem() || yo.getUsedItemHand() != evento.getHand()
                || !evento.getItemStack().is(Contenido.CIGARRILLO.get())) return;
        float t = yo.getTicksUsingItem() + evento.getPartialTick();
        float sube = Math.min(t / 8.0F, 1.0F);
        float calada = (float) Math.max(0.0, Math.sin(t * 0.31F));
        int lado = evento.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? 1 : -1;
        var pose = evento.getPoseStack();
        pose.translate(-0.2F * sube * lado, (0.08F + 0.02F * calada) * sube, 0.06F * calada * sube);
        pose.mulPose(Axis.YP.rotationDegrees(10.0F * sube * lado));
    }

    private Efectos() { }
}
