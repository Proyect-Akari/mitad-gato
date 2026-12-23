package com.tercerimpacto.celular;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

public record OrdenPayload(int contacto, int accion) implements CustomPacketPayload {
    public static final Type<OrdenPayload> TYPE = new Type<>(TercerImpacto.id("orden"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OrdenPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OrdenPayload::contacto,
            ByteBufCodecs.VAR_INT, OrdenPayload::accion,
            OrdenPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
