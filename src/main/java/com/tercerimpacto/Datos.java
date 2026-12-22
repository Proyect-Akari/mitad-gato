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
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL.fieldOf("valor"))
                    .sync(ByteBufCodecs.BOOL)
                    .copyOnDeath()
                    .build());

    public static final Supplier<AttachmentType<Boolean>> CUATRO_PATAS = TIPOS.register("cuatro_patas",
            () -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    /** Exposición al Campo L, de 0 a 100. */
    public static final Supplier<AttachmentType<Integer>> EXPOSICION = TIPOS.register("exposicion",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("valor")).build());

    private Datos() { }
}
