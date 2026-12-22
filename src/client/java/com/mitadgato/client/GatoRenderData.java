package com.mitadgato.client;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;

/** Datos extra que viajan junto al estado de renderizado del jugador. */
public final class GatoRenderData {
	public static final RenderStateDataKey<Boolean> ES_GATO = RenderStateDataKey.create(() -> "mitadgato es gato");
	public static final RenderStateDataKey<Boolean> CUATRO_PATAS = RenderStateDataKey.create(() -> "mitadgato cuatro patas");

	private GatoRenderData() { }
}
