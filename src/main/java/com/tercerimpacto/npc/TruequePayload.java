package com.tercerimpacto.npc;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.tercerimpacto.TercerImpacto;

/** Ofertas de un habitante. Cada una: pide|cuantos|da|cantidad|estado (0 no alcanza, 1 se puede, 2 bloqueada). */
public record TruequePayload(int entidad, String titulo, String honor, List<String> ofertas) implements CustomPacketPayload {
    public static final Type<TruequePayload> TYPE = new Type<>(TercerImpacto.id("trueque"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TruequePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TruequePayload::entidad, ByteBufCodecs.STRING_UTF8, TruequePayload::titulo,
            ByteBufCodecs.STRING_UTF8, TruequePayload::honor,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), TruequePayload::ofertas, TruequePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
