package com.tercerimpacto.sistemas;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import com.tercerimpacto.Contenido;

/** Invernadero, lavado, cámaras, terminal portátil y cartas. */
public final class Sistemas {
    public static final DeferredBlock<BandejaBlock> BANDEJA = Contenido.BLOQUES.registerBlock("bandeja_de_cultivo", BandejaBlock::new,
            () -> BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.METAL));
    public static final DeferredBlock<CultivoBlock> CULTIVO_LECHUGA = cultivo("cultivo_lechuga", () -> Sistemas.SEMILLAS_LECHUGA.get(), 2);
    public static final DeferredBlock<CultivoBlock> CULTIVO_TOMATE = cultivo("cultivo_tomate", () -> Sistemas.SEMILLAS_TOMATE.get(), 3);
    public static final DeferredBlock<TanqueBlock> TANQUE = Contenido.BLOQUES.registerBlock("tanque_de_lavado", TanqueBlock::new,
            () -> BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<CamaraBlock> CAMARA = Contenido.BLOQUES.registerBlock("camara_optica", CamaraBlock::new,
            () -> BlockBehaviour.Properties.of().strength(1.0F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 3));

    public static final DeferredItem<BlockItem> BANDEJA_ITEM = Contenido.ITEMS.registerSimpleBlockItem(BANDEJA);
    public static final DeferredItem<BlockItem> TANQUE_ITEM = Contenido.ITEMS.registerSimpleBlockItem(TANQUE);
    public static final DeferredItem<BlockItem> CAMARA_ITEM = Contenido.ITEMS.registerSimpleBlockItem(CAMARA);
    public static final DeferredItem<BlockItem> SEMILLAS_LECHUGA = Contenido.ITEMS.registerItem("semillas_de_lechuga",
            p -> new BlockItem(CULTIVO_LECHUGA.get(), p));
    public static final DeferredItem<BlockItem> SEMILLAS_TOMATE = Contenido.ITEMS.registerItem("semillas_de_tomate",
            p -> new BlockItem(CULTIVO_TOMATE.get(), p));

    public static final DeferredItem<ComidaItem> LECHUGA_SUCIA = comida("lechuga_sin_lavar", 2, true);
    public static final DeferredItem<ComidaItem> TOMATE_SUCIO = comida("tomate_sin_lavar", 2, true);
    public static final DeferredItem<ComidaItem> LECHUGA = comida("lechuga", 4, false);
    public static final DeferredItem<ComidaItem> TOMATE = comida("tomate", 5, false);

    public static final DeferredItem<ComidaItem> NARANJA_SUCIA = comida("naranja_sin_lavar", 2, true);

    /** Los cultivos que se suman a la lechuga y el tomate. */
    public record Variedad(DeferredBlock<CultivoBlock> planta, DeferredItem<BlockItem> semillas,
            DeferredItem<ComidaItem> sucia, DeferredItem<ComidaItem> limpia) { }

    public static final java.util.List<Variedad> VARIEDADES = java.util.List.of(
            variedad("frutilla", 3, 4), variedad("pepino", 3, 4), variedad("pimiento", 4, 5), variedad("rabanito", 2, 3));

    private static Variedad variedad(String id, int lentitud, int nutricion) {
        @SuppressWarnings("unchecked")
        DeferredItem<BlockItem>[] semillas = new DeferredItem[1];
        var planta = cultivo("cultivo_" + id, () -> semillas[0].get(), lentitud);
        semillas[0] = Contenido.ITEMS.registerItem("semillas_de_" + id, p -> new BlockItem(planta.get(), p));
        return new Variedad(planta, semillas[0], comida(id + "_sin_lavar", 2, true), comida(id, nutricion, false));
    }

    public static final DeferredItem<PortatilItem> PORTATIL = Contenido.ITEMS.registerItem("terminal_portatil",
            PortatilItem::new, () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<CartasItem> CARTAS = Contenido.ITEMS.registerItem("mazo_de_cartas",
            CartasItem::new, () -> new Item.Properties().stacksTo(1));

    public static final DeferredBlock<PuestoBlock> MESA_DE_EMPALMES = puesto("mesa_de_empalmes", PuestoBlock.Oficio.CABLES);
    public static final DeferredItem<BlockItem> MESA_DE_EMPALMES_ITEM = Contenido.ITEMS.registerSimpleBlockItem(MESA_DE_EMPALMES);
    public static final DeferredBlock<PuestoBlock> ESTANTE_DE_CLASIFICACION = puesto("estante_de_clasificacion", PuestoBlock.Oficio.SUMINISTROS);
    public static final DeferredItem<BlockItem> ESTANTE_DE_CLASIFICACION_ITEM = Contenido.ITEMS.registerSimpleBlockItem(ESTANTE_DE_CLASIFICACION);
    public static final DeferredBlock<PuestoBlock> BALANZA_DE_DOSIS = puesto("balanza_de_dosis", PuestoBlock.Oficio.DOSIS);
    public static final DeferredItem<BlockItem> BALANZA_DE_DOSIS_ITEM = Contenido.ITEMS.registerSimpleBlockItem(BALANZA_DE_DOSIS);

    public static final DeferredItem<com.tercerimpacto.cordura.RemedioItem> CALDO = Contenido.ITEMS.registerItem("caldo_de_arroz",
            p -> new com.tercerimpacto.cordura.RemedioItem(p, 15, 0), () -> new Item.Properties().stacksTo(16)
                    .food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.8F).alwaysEdible().build()));

    public static final DeferredBlock<PuertaBlindadaBlock> PUERTA = Contenido.BLOQUES.registerBlock("puerta_blindada",
            PuertaBlindadaBlock::new, () -> BlockBehaviour.Properties.of().strength(8.0F, 1200.0F).sound(SoundType.METAL)
                    .noOcclusion().pushReaction(PushReaction.BLOCK));
    public static final DeferredItem<net.minecraft.world.item.DoubleHighBlockItem> PUERTA_ITEM = Contenido.ITEMS.registerItem(
            "puerta_blindada", p -> new net.minecraft.world.item.DoubleHighBlockItem(PUERTA.get(), p),
            p -> p.useBlockDescriptionPrefix());

    private static DeferredBlock<PuestoBlock> puesto(String id, PuestoBlock.Oficio oficio) {
        return Contenido.BLOQUES.registerBlock(id, p -> new PuestoBlock(p, oficio),
                () -> BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL));
    }

    private static DeferredBlock<CultivoBlock> cultivo(String id, java.util.function.Supplier<net.minecraft.world.level.ItemLike> semilla,
            int lentitud) {
        return Contenido.BLOQUES.registerBlock(id, p -> new CultivoBlock(p, semilla, lentitud),
                () -> BlockBehaviour.Properties.of().noCollision().randomTicks().instabreak().sound(SoundType.CROP)
                        .pushReaction(PushReaction.DESTROY));
    }

    private static DeferredItem<ComidaItem> comida(String id, int nutricion, boolean sucia) {
        return Contenido.ITEMS.registerItem(id, p -> new ComidaItem(p, sucia), () -> new Item.Properties().food(
                new FoodProperties.Builder().nutrition(nutricion).saturationModifier(0.5F).build()));
    }

    public static void cargar() { }

    private Sistemas() { }
}
