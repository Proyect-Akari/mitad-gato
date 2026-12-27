package com.tercerimpacto;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/tercerimpacto-common.toml */
public final class Ajustes {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue REALISMO_DURO =
            B.comment("false = modo narrativo: sin frío ni heridas").define("realismoDuro", true);
    public static final ModConfigSpec.BooleanValue CLIMA =
            B.comment("Tormentas, llovizna ácida y niebla").define("climaExtremo", true);
    public static final ModConfigSpec.IntValue MINUTOS_CONTRATO =
            B.comment("Minutos de calma antes de que llegue otro contrato").defineInRange("minutosEntreContratos", 5, 1, 120);
    public static final ModConfigSpec SPEC = B.build();

    private Ajustes() { }
}
