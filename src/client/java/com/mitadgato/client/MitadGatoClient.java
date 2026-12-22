package com.mitadgato.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;

import com.mitadgato.AccionPayload;
import com.mitadgato.MitadGato;

public class MitadGatoClient implements ClientModInitializer {
	@Override
	@SuppressWarnings({"unchecked", "rawtypes"})
	public void onInitializeClient() {
		KeyMapping.Category categoria = KeyMapping.Category.register(MitadGato.id("principal"));

		KeyMapping transformar = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.mitadgato.transformar", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, categoria));
		KeyMapping patas = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.mitadgato.cuatro_patas", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, categoria));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (transformar.consumeClick()) {
				if (client.player != null) ClientPlayNetworking.send(new AccionPayload(AccionPayload.TRANSFORMAR));
			}
			while (patas.consumeClick()) {
				if (client.player != null) ClientPlayNetworking.send(new AccionPayload(AccionPayload.CUATRO_PATAS));
			}
		});

		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatar) {
				helper.register(new GatoLayer(avatar));
			}
		});
	}
}
