package com.tercerimpacto.client;

import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.common.NeoForge;

import com.tercerimpacto.Datos;
import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.gato.AccionPayload;

@Mod(value = TercerImpacto.MOD_ID, dist = Dist.CLIENT)
public class TercerImpactoClient {
    private static final KeyMapping.Category CATEGORIA = new KeyMapping.Category(TercerImpacto.id("principal"));
    private static final KeyMapping TRANSFORMAR = new KeyMapping(
            "key.tercerimpacto.transformar", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORIA);
    private static final KeyMapping PATAS = new KeyMapping(
            "key.tercerimpacto.cuatro_patas", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORIA);

    public TercerImpactoClient(IEventBus modBus) {
        modBus.addListener(TercerImpactoClient::teclas);
        modBus.addListener(TercerImpactoClient::capas);
        modBus.addListener(TercerImpactoClient::estados);
        NeoForge.EVENT_BUS.addListener(TercerImpactoClient::tick);
    }

    private static void teclas(RegisterKeyMappingsEvent evento) {
        evento.registerCategory(CATEGORIA);
        evento.register(TRANSFORMAR);
        evento.register(PATAS);
    }

    private static void tick(ClientTickEvent.Post evento) {
        boolean enJuego = Minecraft.getInstance().player != null;
        while (TRANSFORMAR.consumeClick()) {
            if (enJuego) ClientPacketDistributor.sendToServer(new AccionPayload(AccionPayload.TRANSFORMAR));
        }
        while (PATAS.consumeClick()) {
            if (enJuego) ClientPacketDistributor.sendToServer(new AccionPayload(AccionPayload.CUATRO_PATAS));
        }
    }

    private static void capas(EntityRenderersEvent.AddLayers evento) {
        for (PlayerModelType tipo : evento.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> renderer = evento.getPlayerRenderer(tipo);
            if (renderer != null) renderer.addLayer(new GatoLayer(renderer));
        }
    }

    private static void estados(RegisterRenderStateModifiersEvent evento) {
        evento.registerEntityModifier(
                new TypeToken<LivingEntityRenderer<? extends LivingEntity, LivingEntityRenderState, ?>>() {},
                (entidad, estado) -> {
                    boolean gato = entidad instanceof Player && entidad.getData(Datos.ES_GATO);
                    estado.setRenderData(GatoRenderData.ES_GATO, gato);
                    estado.setRenderData(GatoRenderData.CUATRO_PATAS, gato && entidad.getData(Datos.CUATRO_PATAS));
                });
    }
}
