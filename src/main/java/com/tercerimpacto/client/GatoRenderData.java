package com.tercerimpacto.client;

import net.minecraft.util.context.ContextKey;

import com.tercerimpacto.TercerImpacto;

/** Datos extra que viajan junto al estado de renderizado. */
public final class GatoRenderData {
    public static final ContextKey<Boolean> ES_GATO = new ContextKey<>(TercerImpacto.id("es_gato"));
    public static final ContextKey<Boolean> CUATRO_PATAS = new ContextKey<>(TercerImpacto.id("cuatro_patas"));

    public static final ContextKey<Boolean> OREJAS_OCULTAS = new ContextKey<>(TercerImpacto.id("orejas_ocultas"));

    public static final ContextKey<Float> FUMANDO = new ContextKey<>(TercerImpacto.id("fumando"));

    private GatoRenderData() { }
}
