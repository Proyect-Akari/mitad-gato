package com.tercerimpacto.social;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

/** La conversación con un contacto. Si "abrir" es falso solo actualiza la pantalla ya abierta. */
public record MensajesPayload(int contacto, List<String> lineas, String boton, List<Integer> sinLeer, boolean abrir)
        implements CustomPacketPayload {
    public static final Type<MensajesPayload> TYPE = new Type<>(TercerImpacto.id("mensajes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MensajesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MensajesPayload::contacto,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), MensajesPayload::lineas,
            ByteBufCodecs.STRING_UTF8, MensajesPayload::boton,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), MensajesPayload::sinLeer,
            ByteBufCodecs.BOOL, MensajesPayload::abrir,
            MensajesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
