package com.tercerimpacto.equipo;

import com.mojang.serialization.Codec;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.TercerImpacto;

/** Armas y equipo táctico. Ninguna mata a un jefe de un golpe: todas pagan algo. */
public final class Equipo {
    public static final DeferredRegister.DataComponents COMPONENTES =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, TercerImpacto.MOD_ID);
    /** Energía del cuchillo o balas en el cargador. */
    public static final java.util.function.Supplier<DataComponentType<Integer>> CARGA = COMPONENTES.registerComponentType(
            "carga", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** 0 aturdidor, 1 perforante. */
    public static final java.util.function.Supplier<DataComponentType<Integer>> MODO = COMPONENTES.registerComponentType(
            "modo", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredItem<Item> ESCALPELO = Contenido.ITEMS.registerItem("escalpelo_tecnico", Item::new,
            () -> new Item.Properties().sword(ToolMaterial.IRON, 0.0F, -1.2F));
    public static final DeferredItem<CortadorItem> CORTADOR = Contenido.ITEMS.registerItem("cortador_plegable", CortadorItem::new,
            () -> new Item.Properties().sword(ToolMaterial.IRON, 3.0F, -2.4F));
    public static final DeferredItem<CuchilloItem> CUCHILLO_2 = Contenido.ITEMS.registerItem("cuchillo_progresivo_mk2",
            p -> new CuchilloItem(p, 120),
            () -> new Item.Properties().sword(ToolMaterial.IRON, 3.0F, -2.0F));
    public static final DeferredItem<Item> LANZA = Contenido.ITEMS.registerItem("lanza_de_contencion", Item::new,
            () -> new Item.Properties().durability(220).repairable(Items.NETHERITE_SCRAP).enchantable(10)
                    .component(net.minecraft.core.component.DataComponents.WEAPON,
                            new net.minecraft.world.item.component.Weapon(2))
                    .attributes(ItemAttributeModifiers.builder()
                            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 8.0,
                                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -3.2,
                                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(TercerImpacto.id("lanza"), 1.5,
                                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .build()));

    public static final DeferredItem<ArmaItem> PISTOLA = Contenido.ITEMS.registerItem("pistola_wille",
            p -> new ArmaItem(p, ArmaItem.Tipo.PISTOLA), () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<ArmaItem> CARABINA = Contenido.ITEMS.registerItem("carabina_tactica",
            p -> new ArmaItem(p, ArmaItem.Tipo.CARABINA), () -> new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> BALAS = Contenido.ITEMS.registerSimpleItem("municion_9mm");
    public static final DeferredItem<Item> ATURDIDORES = Contenido.ITEMS.registerSimpleItem("cartucho_aturdidor");
    public static final DeferredItem<Item> PERFORANTES = Contenido.ITEMS.registerSimpleItem("municion_perforante");

    public static final DeferredItem<UtilItem> CARGA_ANTI_L = util("carga_disruptora", UtilItem.Tipo.DISRUPTORA, 16);
    public static final DeferredItem<UtilItem> VENDA = util("venda", UtilItem.Tipo.VENDA, 16);
    public static final DeferredItem<UtilItem> PARCHE = util("parche_medico", UtilItem.Tipo.PARCHE, 16);
    public static final DeferredItem<UtilItem> MAPA = util("mapa_zonas_muertas", UtilItem.Tipo.MAPA, 1);
    public static final DeferredItem<Item> ENCENDEDOR = Contenido.ITEMS.registerItem("encendedor_metalico",
            net.minecraft.world.item.FlintAndSteelItem::new, () -> new Item.Properties().stacksTo(1).durability(1000));
    public static final DeferredItem<Item> FILTRO_IMPROVISADO = Contenido.ITEMS.registerItem("filtro_improvisado", Item::new,
            () -> new Item.Properties().durability(200));
    public static final DeferredItem<Item> CARCASA = Contenido.ITEMS.registerSimpleItem("carcasa_de_reles");
    public static final DeferredItem<Item> MEMORIA = Contenido.ITEMS.registerSimpleItem("unidad_de_memoria");
    public static final DeferredItem<Item> PLACA_GUARDIA = Contenido.ITEMS.registerSimpleItem("placa_de_guardia");

    private static DeferredItem<UtilItem> util(String id, UtilItem.Tipo tipo, int pila) {
        return Contenido.ITEMS.registerItem(id, p -> new UtilItem(p, tipo), () -> new Item.Properties().stacksTo(pila));
    }

    public static void cargar() { }

    private Equipo() { }
}
