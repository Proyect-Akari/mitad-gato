package com.tercerimpacto.dialogo;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

public record ElegirPayload(int opcion) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ElegirPayload> TYPE =
            new CustomPacketPayload.Type<>(TercerImpacto.id("elegir"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ElegirPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, ElegirPayload::opcion, ElegirPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
