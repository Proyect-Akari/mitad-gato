package com.tercerimpacto.social;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

public record ChatPayload(int contacto, String texto, int accion) implements CustomPacketPayload {
    public static final int ENVIAR = 0, FAVOR = 1, VER = 2;
    public static final Type<ChatPayload> TYPE = new Type<>(TercerImpacto.id("chat_celular"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChatPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChatPayload::contacto, ByteBufCodecs.STRING_UTF8, ChatPayload::texto,
            ByteBufCodecs.VAR_INT, ChatPayload::accion, ChatPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
