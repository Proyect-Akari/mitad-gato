package com.tercerimpacto;

import java.util.Map;

import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.neoforge.registries.DeferredItem;

/** Atuendos de Akari. Cada uno es una prenda que se combina con las demás. */
public final class Ropa {
    private static ArmorMaterial material(String nombre, int defensa) {
        return new ArmorMaterial(15,
                Map.of(ArmorType.HELMET, defensa, ArmorType.CHESTPLATE, defensa + 1,
                        ArmorType.LEGGINGS, defensa, ArmorType.BOOTS, defensa),
                10, SoundEvents.ARMOR_EQUIP_LEATHER, 0.0F, 0.0F, ItemTags.REPAIRS_LEATHER_ARMOR,
                ResourceKey.create(EquipmentAssets.ROOT_ID, TercerImpacto.id(nombre)));
    }

    private static DeferredItem<Item> prenda(String nombre, String conjunto, int defensa, ArmorType tipo) {
        return Contenido.ITEMS.registerItem(nombre, Item::new,
                () -> new Item.Properties().humanoidArmor(material(conjunto, defensa), tipo));
    }

    public static final DeferredItem<Item> ABRIGO = prenda("abrigo_ermitana", "ermitana", 2, ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> CARGO = prenda("pantalon_cargo", "ermitana", 1, ArmorType.LEGGINGS);
    public static final DeferredItem<Item> BOTAS = prenda("botas_altas", "ermitana", 1, ArmorType.BOOTS);
    public static final DeferredItem<Item> GORRA = prenda("gorra_y_bufanda", "disfraz", 1, ArmorType.HELMET);
    public static final DeferredItem<Item> VISOR = prenda("visor_de_contencion", "contencion", 2, ArmorType.HELMET);
    public static final DeferredItem<Item> TRAJE = prenda("traje_de_contencion", "contencion", 3, ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> PERNERAS = prenda("perneras_de_contencion", "contencion", 2, ArmorType.LEGGINGS);
    public static final DeferredItem<Item> BOTINES = prenda("botines_de_contencion", "contencion", 2, ArmorType.BOOTS);
    public static final DeferredItem<Item> SUETER = prenda("sueter_civil", "civil", 0, ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> PANTALON_CIVIL = prenda("pantalon_civil", "civil", 0, ArmorType.LEGGINGS);
    public static final DeferredItem<Item> CALCETINES = prenda("calcetines_gruesos", "civil", 0, ArmorType.BOOTS);
    public static final DeferredItem<Item> CHAQUETA_ROJA = prenda("chaqueta_roja", "roja", 1, ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> PANTALON_TACTICO = prenda("pantalon_tactico", "roja", 1, ArmorType.LEGGINGS);

    /** El traje solo aísla del Campo L si están las cuatro piezas. */
    public static boolean trajeCompleto(LivingEntity quien) {
        return quien.getItemBySlot(EquipmentSlot.HEAD).is(VISOR.get())
                && quien.getItemBySlot(EquipmentSlot.CHEST).is(TRAJE.get())
                && quien.getItemBySlot(EquipmentSlot.LEGS).is(PERNERAS.get())
                && quien.getItemBySlot(EquipmentSlot.FEET).is(BOTINES.get());
    }

    static void cargar() { }

    private Ropa() { }
}
