package com.tercerimpacto.npc;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Lo que un personaje recuerda de una jugadora. */
public class Relacion {
    public static final Codec<Relacion> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("trustScore").forGetter(r -> r.confianza),
            Codec.STRING.listOf().fieldOf("knownFlags").forGetter(r -> List.copyOf(r.banderas)),
            Codec.BOOL.fieldOf("borrowedItemFlag").forGetter(r -> r.tomoPrestado),
            Codec.LONG.fieldOf("ultimoRegalo").forGetter(r -> r.ultimoRegalo)
    ).apply(i, Relacion::new));

    public int confianza;
    public final Set<String> banderas;
    public boolean tomoPrestado;
    public long ultimoRegalo;

    public Relacion() {
        this(0, List.of(), false, -24000L);
    }

    private Relacion(int confianza, List<String> banderas, boolean tomoPrestado, long ultimoRegalo) {
        this.confianza = confianza;
        this.banderas = new HashSet<>(banderas);
        this.tomoPrestado = tomoPrestado;
        this.ultimoRegalo = ultimoRegalo;
    }

    public void confiar(int cuanto) {
        confianza = Math.clamp(confianza + cuanto, -100, 100);
    }
}
