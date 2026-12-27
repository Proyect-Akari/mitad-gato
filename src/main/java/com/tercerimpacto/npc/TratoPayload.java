package com.tercerimpacto.npc;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

public record TratoPayload(int entidad, int oferta) implements CustomPacketPayload {
    public static final Type<TratoPayload> TYPE = new Type<>(TercerImpacto.id("trato"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TratoPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TratoPayload::entidad, ByteBufCodecs.VAR_INT, TratoPayload::oferta, TratoPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
