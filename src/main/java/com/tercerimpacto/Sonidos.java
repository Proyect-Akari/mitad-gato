package com.tercerimpacto;

import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Los sonidos y la música propios del mod. */
public final class Sonidos {
    public static final DeferredRegister<SoundEvent> REGISTRO = DeferredRegister.create(Registries.SOUND_EVENT, TercerImpacto.MOD_ID);

    public static final Supplier<SoundEvent> ALARMA = uno("alarma"), PASO = uno("paso_eva"), CATAPULTA = uno("catapulta"),
            CARGA = uno("positron_carga"), DISPARO = uno("positron_disparo"), CAMPO = uno("campo_at"), RADIO = uno("radio"),
            BATALLA = uno("musica_batalla"), FINAL = uno("musica_final");

    private static Supplier<SoundEvent> uno(String id) {
        return REGISTRO.register(id, () -> SoundEvent.createVariableRangeEvent(TercerImpacto.id(id)));
    }

    private Sonidos() { }
}
