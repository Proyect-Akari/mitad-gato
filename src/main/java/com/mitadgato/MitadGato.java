package com.mitadgato;

import com.mojang.serialization.Codec;

import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.Holder;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class MitadGato implements ModInitializer {
	public static final String MOD_ID = "mitadgato";

	// ===== Ajustá los buffos acá =====
	private static final double VELOCIDAD_EXTRA = 0.25; // +25 %
	private static final double SALTO_EXTRA = 0.08;     // salta ~1,6 bloques (normal: 1,25)
	private static final double CAIDA_SEGURA_EXTRA = 1.0;

	// ¿Está transformado? Se guarda, sobrevive a la muerte y lo ven los demás jugadores.
	public static final AttachmentType<Boolean> ES_GATO = AttachmentRegistry.create(id("es_gato"), builder -> builder
			.persistent(Codec.BOOL)
			.copyOnDeath()
			.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

	// ¿Va en cuatro patas?
	public static final AttachmentType<Boolean> CUATRO_PATAS = AttachmentRegistry.create(id("cuatro_patas"), builder -> builder
			.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playC2S().register(AccionPayload.TYPE, AccionPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AccionPayload.TYPE,
				(payload, context) -> procesar(context.player(), payload.accion()));

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				actualizar(player);
			}
		});
	}

	private static void procesar(ServerPlayer player, int accion) {
		boolean gato = player.getAttachedOrElse(ES_GATO, false);

		if (accion == AccionPayload.TRANSFORMAR) {
			player.setAttached(ES_GATO, !gato);
			if (gato) {
				player.setAttached(CUATRO_PATAS, false);
				quitarVisionNocturna(player);
			}
			mensaje(player, gato ? "mensaje.mitadgato.humano" : "mensaje.mitadgato.gato");
		} else if (accion == AccionPayload.CUATRO_PATAS && gato) {
			boolean patas = !player.getAttachedOrElse(CUATRO_PATAS, false);
			player.setAttached(CUATRO_PATAS, patas);
			mensaje(player, patas ? "mensaje.mitadgato.cuatro_patas" : "mensaje.mitadgato.dos_patas");
		}
		actualizar(player);
	}

	private static void mensaje(ServerPlayer player, String clave) {
		player.displayClientMessage(Component.translatable(clave), true);
	}

	private static void actualizar(ServerPlayer player) {
		boolean gato = player.getAttachedOrElse(ES_GATO, false);
		boolean patas = gato && player.getAttachedOrElse(CUATRO_PATAS, false);

		modificar(player, Attributes.MOVEMENT_SPEED, "velocidad", patas,
				VELOCIDAD_EXTRA, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		modificar(player, Attributes.JUMP_STRENGTH, "salto", patas,
				SALTO_EXTRA, AttributeModifier.Operation.ADD_VALUE);
		modificar(player, Attributes.SAFE_FALL_DISTANCE, "caida", patas,
				CAIDA_SEGURA_EXTRA, AttributeModifier.Operation.ADD_VALUE);

		if (gato) {
			MobEffectInstance actual = player.getEffect(MobEffects.NIGHT_VISION);
			// Se renueva antes de los 200 ticks para que la pantalla no parpadee.
			if (actual == null || (actual.isAmbient() && actual.getDuration() < 300)) {
				player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false, false));
			}
		}
	}

	// Solo quita el efecto del mod, no el de una poción.
	private static void quitarVisionNocturna(ServerPlayer player) {
		MobEffectInstance actual = player.getEffect(MobEffects.NIGHT_VISION);
		if (actual != null && actual.isAmbient() && !actual.isVisible() && actual.getDuration() <= 400) {
			player.removeEffect(MobEffects.NIGHT_VISION);
		}
	}

	private static void modificar(ServerPlayer player, Holder<Attribute> atributo, String nombre,
			boolean activo, double cantidad, AttributeModifier.Operation operacion) {
		AttributeInstance instancia = player.getAttribute(atributo);
		if (instancia == null) return;

		Identifier id = id(nombre);
		if (!activo) {
			instancia.removeModifier(id);
		} else if (!instancia.hasModifier(id)) {
			instancia.addTransientModifier(new AttributeModifier(id, cantidad, operacion));
		}
	}
}
