package com.tercerimpacto.progreso;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

public record OrdenTerminalPayload(String terminal, String accion, int valor) implements CustomPacketPayload {
    public static final Type<OrdenTerminalPayload> TYPE = new Type<>(TercerImpacto.id("orden_terminal"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OrdenTerminalPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, OrdenTerminalPayload::terminal,
            ByteBufCodecs.STRING_UTF8, OrdenTerminalPayload::accion,
            ByteBufCodecs.VAR_INT, OrdenTerminalPayload::valor,
            OrdenTerminalPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
