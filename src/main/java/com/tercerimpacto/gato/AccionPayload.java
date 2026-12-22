package com.tercerimpacto.gato;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

/** Paquete cliente -> servidor que avisa qué tecla se apretó. */
public record AccionPayload(int accion) implements CustomPacketPayload {
    public static final int TRANSFORMAR = 0;
    public static final int CUATRO_PATAS = 1;

    public static final CustomPacketPayload.Type<AccionPayload> TYPE =
            new CustomPacketPayload.Type<>(TercerImpacto.id("accion"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AccionPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, AccionPayload::accion, AccionPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
