package com.tercerimpacto;

import java.util.function.Supplier;

import com.mojang.serialization.Codec;

import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Datos guardados en cada jugadora. */
public final class Datos {
    public static final DeferredRegister<AttachmentType<?>> TIPOS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, TercerImpacto.MOD_ID);

    /** ¿Está transformada? Sobrevive a la muerte y la ven los demás. */
    public static final Supplier<AttachmentType<Boolean>> ES_GATO = TIPOS.register("es_gato",
            () -> AttachmentType.builder(() -> true)
                    .serialize(Codec.BOOL.fieldOf("valor"))
                    .sync(ByteBufCodecs.BOOL)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<Boolean>> CUATRO_PATAS = TIPOS.register("cuatro_patas",
            () -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    /** Exposición al Campo L, de 0 a 100. */
    public static final Supplier<AttachmentType<Integer>> EXPOSICION = TIPOS.register("exposicion",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("valor")).build());

    /** Cordura, de 0 a 100. */
    public static final Supplier<AttachmentType<Integer>> CORDURA = TIPOS.register("cordura",
            () -> AttachmentType.builder(() -> 100)
                    .serialize(Codec.INT.fieldOf("valor"))
                    .sync(ByteBufCodecs.VAR_INT)
                    .build());

    /** Momento del mundo hasta el que el té silencia las voces. */
    public static final Supplier<AttachmentType<Long>> CALMA_HASTA = TIPOS.register("calma_hasta",
            () -> AttachmentType.builder(() -> 0L)
                    .serialize(Codec.LONG.fieldOf("valor"))
                    .sync(ByteBufCodecs.VAR_LONG)
                    .build());

    /** Ticks de alivio pendientes tras fumar. */
    public static final Supplier<AttachmentType<Integer>> ALIVIO = TIPOS.register("alivio",
            () -> AttachmentType.builder(() -> 0).build());

    /** Hasta qué momento del mundo hay que esperar cada regalo o ventaja. */
    public static final Supplier<AttachmentType<java.util.Map<String, Long>>> ESPERAS = TIPOS.register("esperas",
            () -> AttachmentType.<java.util.Map<String, Long>>builder(() -> java.util.Map.of())
                    .serialize(Codec.unboundedMap(Codec.STRING, Codec.LONG).fieldOf("valor"))
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<Boolean>> INICIADA = TIPOS.register("iniciada",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("valor")).copyOnDeath().build());

    public static final Supplier<AttachmentType<Boolean>> PUESTO = TIPOS.register("puesto",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("valor")).copyOnDeath().build());

    private Datos() { }
}
