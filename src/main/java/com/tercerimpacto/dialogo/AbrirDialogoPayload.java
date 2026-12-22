package com.tercerimpacto.dialogo;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

public record AbrirDialogoPayload(String hablante, String texto, List<String> opciones) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<AbrirDialogoPayload> TYPE =
            new CustomPacketPayload.Type<>(TercerImpacto.id("abrir_dialogo"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AbrirDialogoPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, AbrirDialogoPayload::hablante,
            ByteBufCodecs.STRING_UTF8, AbrirDialogoPayload::texto,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), AbrirDialogoPayload::opciones,
            AbrirDialogoPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
