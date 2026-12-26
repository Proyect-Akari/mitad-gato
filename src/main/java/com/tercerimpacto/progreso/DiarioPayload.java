package com.tercerimpacto.progreso;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

/** Las tareas del día para la lista en pantalla. Cada línea: tipo|hecha|texto. */
public record DiarioPayload(List<String> lineas) implements CustomPacketPayload {
    public static final Type<DiarioPayload> TYPE = new Type<>(TercerImpacto.id("diario"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DiarioPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), DiarioPayload::lineas, DiarioPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
