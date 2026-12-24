package com.tercerimpacto.progreso;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

public record TerminalPayload(String terminal, String titulo, List<String> lineas, List<String> botones,
        List<Integer> valores) implements CustomPacketPayload {
    public static final Type<TerminalPayload> TYPE = new Type<>(TercerImpacto.id("terminal"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TerminalPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, TerminalPayload::terminal,
            ByteBufCodecs.STRING_UTF8, TerminalPayload::titulo,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), TerminalPayload::lineas,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), TerminalPayload::botones,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), TerminalPayload::valores,
            TerminalPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
