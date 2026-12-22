package com.tercerimpacto;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.tercerimpacto.campo.CristalLBlock;
import com.tercerimpacto.campo.PilarAntiLBlock;

public final class Contenido {
    public static final DeferredRegister.Blocks BLOQUES = DeferredRegister.createBlocks(TercerImpacto.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TercerImpacto.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> PESTANAS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TercerImpacto.MOD_ID);

    public static final DeferredBlock<Block> TIERRA_ROJA = BLOQUES.registerSimpleBlock("tierra_roja",
            () -> BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> ARENA_CARMESI = BLOQUES.registerSimpleBlock("arena_carmesi",
            () -> BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.SAND));
    public static final DeferredBlock<Block> ROCA_PETRIFICADA = BLOQUES.registerSimpleBlock("roca_petrificada",
            () -> BlockBehaviour.Properties.of().strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<CristalLBlock> CRISTAL_L = BLOQUES.registerBlock("cristal_l",
            CristalLBlock::new,
            () -> BlockBehaviour.Properties.of().strength(1.0F).sound(SoundType.AMETHYST).lightLevel(s -> 7));
    public static final DeferredBlock<PilarAntiLBlock> PILAR_ANTI_L = BLOQUES.registerBlock("pilar_anti_l",
            PilarAntiLBlock::new,
            () -> BlockBehaviour.Properties.of().strength(3.0F, 9.0F).sound(SoundType.METAL).lightLevel(s -> 12));

    static {
        ITEMS.registerSimpleBlockItem(TIERRA_ROJA);
        ITEMS.registerSimpleBlockItem(ARENA_CARMESI);
        ITEMS.registerSimpleBlockItem(ROCA_PETRIFICADA);
        ITEMS.registerSimpleBlockItem(CRISTAL_L);
        ITEMS.registerSimpleBlockItem(PILAR_ANTI_L);

        PESTANAS.register("principal", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.tercerimpacto"))
                .icon(() -> PILAR_ANTI_L.get().asItem().getDefaultInstance())
                .displayItems((parametros, salida) -> ITEMS.getEntries().forEach(item -> salida.accept(item.get())))
                .build());
    }

    private Contenido() { }
}
