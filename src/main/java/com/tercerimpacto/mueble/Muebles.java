package com.tercerimpacto.mueble;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.TercerImpacto;

public final class Muebles {
    public static final Map<Mueble, DeferredBlock<MuebleBlock>> BLOQUES = new EnumMap<>(Mueble.class);
    public static Supplier<EntityType<Asiento>> ASIENTO;

    /** Se llama mientras se arma Contenido, antes de registrar. */
    public static void cargar() {
        for (Mueble m : Mueble.values()) {
            DeferredBlock<MuebleBlock> bloque = Contenido.BLOQUES.registerBlock(m.id, p -> new MuebleBlock(p, m),
                    () -> BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.METAL).noOcclusion()
                            .lightLevel(s -> m.luz));
            BLOQUES.put(m, bloque);
            Contenido.ITEMS.registerSimpleBlockItem(bloque);
        }
        ASIENTO = Contenido.ENTIDADES.register("asiento", () -> EntityType.Builder.<Asiento>of(Asiento::new, MobCategory.MISC)
                .sized(0.1F, 0.1F).noSave().noSummon()
                .build(ResourceKey.create(Registries.ENTITY_TYPE, TercerImpacto.id("asiento"))));
    }

    private Muebles() { }
}
