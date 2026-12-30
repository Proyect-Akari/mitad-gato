package com.tercerimpacto;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemUseAnimation;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.tercerimpacto.campo.CristalLBlock;
import com.tercerimpacto.campo.PilarAntiLBlock;
import com.tercerimpacto.cordura.BraseroBlock;
import com.tercerimpacto.cordura.CigarrilloItem;
import com.tercerimpacto.npc.ConvocarItem;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.cordura.Figura;
import com.tercerimpacto.cordura.RemedioItem;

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

    public static final DeferredBlock<Block> SAL_ROJA = BLOQUES.registerSimpleBlock("sal_roja",
            () -> BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.SAND));
    public static final DeferredBlock<BraseroBlock> BRASERO = BLOQUES.registerBlock("brasero",
            BraseroBlock::new,
            () -> BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).lightLevel(s -> 14).noOcclusion());

    public static final DeferredBlock<Block> HORMIGON = BLOQUES.registerSimpleBlock("hormigon",
            () -> BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.STONE));
    public static final DeferredBlock<Block> HORMIGON_AGRIETADO = BLOQUES.registerSimpleBlock("hormigon_agrietado",
            () -> BlockBehaviour.Properties.of().strength(1.6F).sound(SoundType.STONE));
    public static final DeferredBlock<Block> ASFALTO = BLOQUES.registerSimpleBlock("asfalto",
            () -> BlockBehaviour.Properties.of().strength(1.2F).sound(SoundType.STONE));
    public static final DeferredBlock<Block> ASFALTO_RAYADO = BLOQUES.registerSimpleBlock("asfalto_rayado",
            () -> BlockBehaviour.Properties.of().strength(1.2F).sound(SoundType.STONE));
    public static final DeferredBlock<Block> VIGA_OXIDADA = BLOQUES.registerSimpleBlock("viga_oxidada",
            () -> BlockBehaviour.Properties.of().strength(2.5F).sound(SoundType.IRON));
    public static final DeferredBlock<Block> BALIZA_NERV = BLOQUES.registerSimpleBlock("baliza_nerv",
            () -> BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.METAL).lightLevel(s -> 10));
    public static final DeferredBlock<Block> CHATARRA = BLOQUES.registerSimpleBlock("chatarra",
            () -> BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.IRON));
    public static final DeferredBlock<Block> CRISTALIZADO = BLOQUES.registerSimpleBlock("cristalizado",
            () -> BlockBehaviour.Properties.of().strength(1.0F).sound(SoundType.CALCITE));
    public static final DeferredBlock<Block> SUSTRATO_OSCURO = BLOQUES.registerSimpleBlock("sustrato_oscuro",
            () -> BlockBehaviour.Properties.of().strength(0.6F).sound(SoundType.ROOTED_DIRT));
    public static final DeferredBlock<Block> CASCO_NAVE = BLOQUES.registerSimpleBlock("casco_nave",
            () -> BlockBehaviour.Properties.of().strength(5.0F).sound(SoundType.METAL));
    public static final DeferredBlock<Block> CASCO_NAVE_FRANJA = BLOQUES.registerSimpleBlock("casco_nave_franja",
            () -> BlockBehaviour.Properties.of().strength(5.0F).sound(SoundType.METAL));
    public static final DeferredBlock<Block> LUZ_NAVE = BLOQUES.registerSimpleBlock("luz_nave",
            () -> BlockBehaviour.Properties.of().strength(2.0F).sound(SoundType.GLASS).lightLevel(s -> 15));
    public static final DeferredBlock<Block> LONA = BLOQUES.registerSimpleBlock("lona",
            () -> BlockBehaviour.Properties.of().strength(0.4F).sound(SoundType.WOOL));
    public static final DeferredBlock<Block> VIDRIO_ROJO = BLOQUES.registerSimpleBlock("vidrio_rojo",
            () -> BlockBehaviour.Properties.of().strength(0.4F).sound(SoundType.GLASS).lightLevel(s -> 5).noOcclusion());
    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> TUBERIA = BLOQUES.registerBlock("tuberia",
            net.minecraft.world.level.block.RotatedPillarBlock::new, () -> BlockBehaviour.Properties.of().strength(1.5F).sound(SoundType.COPPER).noOcclusion());
    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> CABLE = BLOQUES.registerBlock("cable",
            net.minecraft.world.level.block.RotatedPillarBlock::new, () -> BlockBehaviour.Properties.of().strength(0.3F).sound(SoundType.WOOL).noOcclusion().noCollision());
    public static final DeferredBlock<Block> GUIRNALDA = BLOQUES.registerSimpleBlock("guirnalda",
            () -> BlockBehaviour.Properties.of().strength(0.2F).sound(SoundType.LANTERN).lightLevel(s -> 12).noOcclusion().noCollision());
    public static final DeferredBlock<com.tercerimpacto.campo.CortinaBlock> CORTINA = BLOQUES.registerBlock("cortina_anti_l",
            com.tercerimpacto.campo.CortinaBlock::new, () -> BlockBehaviour.Properties.of().strength(0.3F).sound(SoundType.GLASS).lightLevel(s -> 6).noOcclusion().noCollision());

    public static final DeferredItem<Item> FILTRO = ITEMS.registerItem("filtro_activo", Item::new,
            () -> new Item.Properties().durability(600));
    public static final DeferredItem<Item> COMPONENTE = ITEMS.registerSimpleItem("componente_electronico");

    public static final DeferredBlock<com.tercerimpacto.tierra.CompuertaBlock> COMPUERTA = BLOQUES.registerBlock("compuerta",
            com.tercerimpacto.tierra.CompuertaBlock::new,
            () -> BlockBehaviour.Properties.of().strength(6.0F, 20.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<com.tercerimpacto.tierra.AscensorBlock> ASCENSOR = BLOQUES.registerBlock("ascensor",
            com.tercerimpacto.tierra.AscensorBlock::new,
            () -> BlockBehaviour.Properties.of().strength(5.0F, 1200.0F).sound(SoundType.METAL).lightLevel(s -> 12));
    public static final DeferredBlock<com.tercerimpacto.tierra.ConductoBlock> CONDUCTO = BLOQUES.registerBlock("conducto",
            com.tercerimpacto.tierra.ConductoBlock::new,
            () -> BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).noCollision().noOcclusion().noLootTable()
                    .lightLevel(s -> 10));
    public static final DeferredBlock<Block> LAMPARA_UV = BLOQUES.registerSimpleBlock("lampara_uv",
            () -> BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.GLASS).lightLevel(s -> 15));
    public static final DeferredBlock<com.tercerimpacto.tierra.NaranjoBlock> NARANJO = BLOQUES.registerBlock("naranjo",
            com.tercerimpacto.tierra.NaranjoBlock::new,
            () -> BlockBehaviour.Properties.of().instabreak().sound(SoundType.GRASS).noCollision().noOcclusion().randomTicks());

    public static final DeferredItem<net.minecraft.world.item.BlockItem> ESQUEJE = ITEMS.registerItem("esqueje_naranjo",
            p -> new net.minecraft.world.item.BlockItem(NARANJO.get(), p));
    public static final DeferredItem<com.tercerimpacto.celular.Celular> CELULAR = ITEMS.registerItem("celular",
            com.tercerimpacto.celular.Celular::new, () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<com.tercerimpacto.tierra.NeutralizadorItem> NEUTRALIZADOR =
            ITEMS.registerItem("neutralizador", com.tercerimpacto.tierra.NeutralizadorItem::new);
    public static final DeferredItem<RemedioItem> NARANJA = ITEMS.registerItem("naranja",
            p -> new RemedioItem(p, 8, 0),
            () -> new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible().build()));
    public static final DeferredItem<RemedioItem> CERVEZA = ITEMS.registerItem("lata_de_cerveza",
            p -> new RemedioItem(p, 10, 0),
            () -> new Item.Properties().stacksTo(16).food(
                    new FoodProperties.Builder().nutrition(2).alwaysEdible().build(), Consumables.DEFAULT_DRINK));
    public static final DeferredItem<Item> BARRA_VALVULA = ITEMS.registerSimpleItem("barra_de_valvula");
    public static final DeferredItem<com.tercerimpacto.vehiculo.LlaveItem> LLAVE = ITEMS.registerItem("llave_4x4",
            com.tercerimpacto.vehiculo.LlaveItem::new, () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<com.tercerimpacto.tierra.UsoItem> REPRODUCTOR =
            uso("reproductor_sdat", com.tercerimpacto.tierra.UsoItem.Tipo.REPRODUCTOR);
    public static final DeferredItem<com.tercerimpacto.tierra.UsoItem> SEMILLAS =
            uso("semillas_selladas", com.tercerimpacto.tierra.UsoItem.Tipo.SEMILLAS);
    public static final DeferredItem<Guia> GUIA = ITEMS.registerItem("diario_de_campo", Guia::new,
            () -> new Item.Properties().stacksTo(1).component(DataComponents.WRITTEN_BOOK_CONTENT, Guia.contenido()));
    public static final DeferredItem<Item> INSIGNIA = ITEMS.registerSimpleItem("insignia_nerv");
    public static final DeferredBlock<com.tercerimpacto.progreso.CajaNegraBlock> CAJA_NEGRA = BLOQUES.registerBlock("caja_negra",
            com.tercerimpacto.progreso.CajaNegraBlock::new,
            () -> BlockBehaviour.Properties.of().strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(s -> 8));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> CAJA_NEGRA_ITEM = ITEMS.registerSimpleBlockItem(CAJA_NEGRA);
    public static final DeferredItem<com.tercerimpacto.progreso.DetectorItem> DETECTOR = ITEMS.registerItem("detector_de_senales",
            com.tercerimpacto.progreso.DetectorItem::new, () -> new Item.Properties().stacksTo(1));

    private static DeferredItem<com.tercerimpacto.tierra.UsoItem> uso(String nombre, com.tercerimpacto.tierra.UsoItem.Tipo tipo) {
        return ITEMS.registerItem(nombre, p -> new com.tercerimpacto.tierra.UsoItem(p, tipo),
                () -> new Item.Properties().stacksTo(16));
    }

    public static final DeferredItem<RemedioItem> RACION = ITEMS.registerItem("racion_caliente",
            p -> new RemedioItem(p, 15, 0),
            () -> new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).alwaysEdible().build()));
    public static final DeferredItem<RemedioItem> TE = ITEMS.registerItem("te_medicado",
            p -> new RemedioItem(p, 30, 6000),
            () -> new Item.Properties().stacksTo(16).food(
                    new FoodProperties.Builder().nutrition(1).alwaysEdible().build(), Consumables.DEFAULT_DRINK));
    public static final DeferredItem<CigarrilloItem> CIGARRILLO = ITEMS.registerItem("cigarrillo_de_hierba",
            CigarrilloItem::new,
            () -> new Item.Properties().component(DataComponents.CONSUMABLE, Consumables.defaultFood()
                    .consumeSeconds(3.0F)
                    .animation(ItemUseAnimation.NONE)
                    .hasConsumeParticles(false)
                    .sound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.CAMPFIRE_CRACKLE))
                    .build()));

    public static final DeferredRegister<EntityType<?>> ENTIDADES =
            DeferredRegister.create(Registries.ENTITY_TYPE, TercerImpacto.MOD_ID);
    public static final Supplier<EntityType<Figura>> FIGURA = ENTIDADES.register("figura",
            () -> EntityType.Builder.of(Figura::new, MobCategory.MISC).sized(0.6F, 2.8F).noSave().noSummon()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, TercerImpacto.id("figura"))));

    public static final DeferredItem<Item> PLACA_PROVISIONAL = ITEMS.registerSimpleItem("placa_provisional");
    public static final DeferredItem<Item> PLACA_BIOMETRICA = ITEMS.registerSimpleItem("placa_biometrica");
    public static final DeferredItem<com.tercerimpacto.tierra.UsoItem> CUADERNO = uso("cuaderno_secreto", com.tercerimpacto.tierra.UsoItem.Tipo.CUADERNO);

    public static final Supplier<EntityType<com.tercerimpacto.vehiculo.Todoterreno>> TODOTERRENO = ENTIDADES.register(
            "todoterreno", () -> EntityType.Builder.<com.tercerimpacto.vehiculo.Todoterreno>of(
                    com.tercerimpacto.vehiculo.Todoterreno::new, MobCategory.MISC).sized(2.1F, 1.9F).clientTrackingRange(10)
                    .passengerAttachments(1.1F)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, TercerImpacto.id("todoterreno"))));
    public static final Supplier<EntityType<com.tercerimpacto.vehiculo.Vtol>> VTOL = ENTIDADES.register(
            "vtol", () -> EntityType.Builder.<com.tercerimpacto.vehiculo.Vtol>of(
                    com.tercerimpacto.vehiculo.Vtol::new, MobCategory.MISC).sized(3.0F, 1.8F).clientTrackingRange(12)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, TercerImpacto.id("vtol"))));

    public static final Supplier<EntityType<com.tercerimpacto.vehiculo.Unidad>> EGIDA = ENTIDADES.register(
            "egida", () -> EntityType.Builder.<com.tercerimpacto.vehiculo.Unidad>of(
                    com.tercerimpacto.vehiculo.Unidad::new, MobCategory.MISC).sized(0.6F, 2.35F).clientTrackingRange(16)
                    .passengerAttachments(2.05F).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, TercerImpacto.id("egida"))));
    public static final Supplier<EntityType<com.tercerimpacto.vehiculo.Unidad>> CENTINELA = ENTIDADES.register(
            "centinela", () -> EntityType.Builder.<com.tercerimpacto.vehiculo.Unidad>of(
                    com.tercerimpacto.vehiculo.Unidad::new, MobCategory.MISC).sized(0.6F, 2.35F).clientTrackingRange(16)
                    .passengerAttachments(2.05F).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, TercerImpacto.id("centinela"))));

    public static final Supplier<EntityType<com.tercerimpacto.npc.Habitante>> HABITANTE = ENTIDADES.register(
            "habitante", () -> EntityType.Builder.<com.tercerimpacto.npc.Habitante>of(
                    com.tercerimpacto.npc.Habitante::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, TercerImpacto.id("habitante"))));

    public static final Map<Rol, Supplier<EntityType<Personaje>>> PERSONAJES = new EnumMap<>(Rol.class);

    static {
        for (Rol rol : Rol.values()) {
            PERSONAJES.put(rol, ENTIDADES.register(rol.id, () -> EntityType.Builder
                    .<Personaje>of(Personaje::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, TercerImpacto.id(rol.id)))));
            ITEMS.registerItem("llamar_" + rol.id, p -> new ConvocarItem(p, PERSONAJES.get(rol)));
        }
    }

    static {
        Ropa.cargar();
        com.tercerimpacto.mueble.Muebles.cargar();
        ITEMS.registerSimpleBlockItem(HORMIGON);
        ITEMS.registerSimpleBlockItem(HORMIGON_AGRIETADO);
        ITEMS.registerSimpleBlockItem(ASFALTO);
        ITEMS.registerSimpleBlockItem(ASFALTO_RAYADO);
        ITEMS.registerSimpleBlockItem(VIGA_OXIDADA);
        ITEMS.registerSimpleBlockItem(BALIZA_NERV);
        ITEMS.registerSimpleBlockItem(CHATARRA);
        ITEMS.registerSimpleBlockItem(CRISTALIZADO);
        ITEMS.registerSimpleBlockItem(SUSTRATO_OSCURO);
        ITEMS.registerSimpleBlockItem(CASCO_NAVE);
        ITEMS.registerSimpleBlockItem(CASCO_NAVE_FRANJA);
        ITEMS.registerSimpleBlockItem(LUZ_NAVE);
        ITEMS.registerSimpleBlockItem(LONA);
        ITEMS.registerSimpleBlockItem(VIDRIO_ROJO);
        ITEMS.registerSimpleBlockItem(TUBERIA);
        ITEMS.registerSimpleBlockItem(CABLE);
        ITEMS.registerSimpleBlockItem(GUIRNALDA);
        ITEMS.registerSimpleBlockItem(CORTINA);
        ITEMS.registerSimpleBlockItem(COMPUERTA);
        ITEMS.registerSimpleBlockItem(ASCENSOR);
        ITEMS.registerSimpleBlockItem(LAMPARA_UV);
        ITEMS.registerSimpleBlockItem(SAL_ROJA);
        ITEMS.registerSimpleBlockItem(BRASERO);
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
