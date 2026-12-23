package com.tercerimpacto.dialogo;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;

/** Forma de los JSON de data/tercerimpacto/dialogues. */
public record Arbol(List<Entrada> inicio, Map<String, Nodo> nodos) {
    public record Condicion(Optional<Integer> confianzaMin, Optional<Integer> confianzaMax,
            Optional<String> bandera, Optional<String> sinBandera, Optional<Identifier> enMano,
            Optional<Identifier> equipado, Optional<Identifier> lleva, Optional<String> hora,
            Optional<Integer> corduraMin, Optional<Integer> corduraMax,
            Optional<Identifier> disponible, Optional<Identifier> agotado) {
        static final Codec<Condicion> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("confianza_min").forGetter(Condicion::confianzaMin),
                Codec.INT.optionalFieldOf("confianza_max").forGetter(Condicion::confianzaMax),
                Codec.STRING.optionalFieldOf("bandera").forGetter(Condicion::bandera),
                Codec.STRING.optionalFieldOf("sin_bandera").forGetter(Condicion::sinBandera),
                Identifier.CODEC.optionalFieldOf("en_mano").forGetter(Condicion::enMano),
                Identifier.CODEC.optionalFieldOf("equipado").forGetter(Condicion::equipado),
                Identifier.CODEC.optionalFieldOf("lleva").forGetter(Condicion::lleva),
                Codec.STRING.optionalFieldOf("hora").forGetter(Condicion::hora),
                Codec.INT.optionalFieldOf("cordura_min").forGetter(Condicion::corduraMin),
                Codec.INT.optionalFieldOf("cordura_max").forGetter(Condicion::corduraMax),
                Identifier.CODEC.optionalFieldOf("disponible").forGetter(Condicion::disponible),
                Identifier.CODEC.optionalFieldOf("agotado").forGetter(Condicion::agotado)
        ).apply(i, Condicion::new));
    }

    public record Efecto(Optional<Integer> confianza, Optional<String> bandera, Optional<Identifier> dar,
            Optional<Integer> cordura, boolean autorizar, boolean escoltar, boolean hostil, boolean paralizar, Optional<Integer> espera) {
        static final Codec<Efecto> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("confianza").forGetter(Efecto::confianza),
                Codec.STRING.optionalFieldOf("bandera").forGetter(Efecto::bandera),
                Identifier.CODEC.optionalFieldOf("dar").forGetter(Efecto::dar),
                Codec.INT.optionalFieldOf("cordura").forGetter(Efecto::cordura),
                Codec.BOOL.optionalFieldOf("autorizar", false).forGetter(Efecto::autorizar),
                Codec.BOOL.optionalFieldOf("escoltar", false).forGetter(Efecto::escoltar),
                Codec.BOOL.optionalFieldOf("hostil", false).forGetter(Efecto::hostil),
                Codec.BOOL.optionalFieldOf("paralizar", false).forGetter(Efecto::paralizar),
                Codec.INT.optionalFieldOf("espera").forGetter(Efecto::espera)
        ).apply(i, Efecto::new));
    }

    public record Opcion(String texto, Optional<Condicion> si, Optional<Efecto> efectos, Optional<String> ir) {
        static final Codec<Opcion> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("texto").forGetter(Opcion::texto),
                Condicion.CODEC.optionalFieldOf("si").forGetter(Opcion::si),
                Efecto.CODEC.optionalFieldOf("efectos").forGetter(Opcion::efectos),
                Codec.STRING.optionalFieldOf("ir").forGetter(Opcion::ir)
        ).apply(i, Opcion::new));
    }

    public record Nodo(String texto, List<String> variantes, List<Opcion> opciones) {
        static final Codec<Nodo> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("texto").forGetter(Nodo::texto),
                Codec.STRING.listOf().optionalFieldOf("variantes", List.of()).forGetter(Nodo::variantes),
                Opcion.CODEC.listOf().fieldOf("opciones").forGetter(Nodo::opciones)
        ).apply(i, Nodo::new));
    }

    public record Entrada(Optional<Condicion> si, String nodo) {
        static final Codec<Entrada> CODEC = RecordCodecBuilder.create(i -> i.group(
                Condicion.CODEC.optionalFieldOf("si").forGetter(Entrada::si),
                Codec.STRING.fieldOf("nodo").forGetter(Entrada::nodo)
        ).apply(i, Entrada::new));
    }

    public static final Codec<Arbol> CODEC = RecordCodecBuilder.create(i -> i.group(
            Entrada.CODEC.listOf().fieldOf("inicio").forGetter(Arbol::inicio),
            Codec.unboundedMap(Codec.STRING, Nodo.CODEC).fieldOf("nodos").forGetter(Arbol::nodos)
    ).apply(i, Arbol::new));
}
