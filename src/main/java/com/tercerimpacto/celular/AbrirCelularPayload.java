package com.tercerimpacto.celular;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

/** Estado de cada contacto, en el orden de Rol. */
public record AbrirCelularPayload(List<String> estados) implements CustomPacketPayload {
    public static final Type<AbrirCelularPayload> TYPE = new Type<>(TercerImpacto.id("abrir_celular"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AbrirCelularPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), AbrirCelularPayload::estados,
            AbrirCelularPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
