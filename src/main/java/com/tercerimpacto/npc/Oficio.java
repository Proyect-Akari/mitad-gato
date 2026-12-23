package com.tercerimpacto.npc;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.tercerimpacto.Contenido;

/** Qué hace cada habitante: de dónde saca el material, con qué herramienta y dónde lo trabaja. */
public enum Oficio {
    AGRICULTORA("agricultora", "Agricultora", Items.IRON_HOE, Items.WHEAT,
            () -> List.of(Blocks.WHEAT, Blocks.CARROTS), () -> List.of(Blocks.BARREL, Blocks.CHEST),
            "Si el arroz prende otro año, comemos todos.", "La tierra limpia se cuida como a un bebé."),
    LENADOR("lenador", "Leñador", Items.IRON_AXE, Items.SPRUCE_LOG,
            () -> List.of(Blocks.SPRUCE_LOG, Blocks.STRIPPED_SPRUCE_LOG), () -> List.of(Blocks.STONECUTTER, Blocks.BARREL),
            "Esta madera vale más que cualquier cosa de antes.", "Cuidado con el hacha."),
    MECANICO("mecanico", "Mecánico", Items.IRON_PICKAXE, Items.IRON_INGOT,
            () -> List.of(Contenido.CHATARRA.get(), Contenido.VIGA_OXIDADA.get(), Blocks.BARREL),
            () -> List.of(Blocks.ANVIL, Blocks.BLAST_FURNACE, Blocks.CRAFTING_TABLE),
            "Todo se arregla, si encontrás la pieza.", "No toques eso, está caliente."),
    COCINERA("cocinera", "Cocinera", Items.BOWL, Items.BREAD,
            () -> List.of(Blocks.BARREL, Blocks.CHEST), () -> List.of(Blocks.SMOKER),
            "Ración caliente al caer el sol. No llegues tarde.", "Estás en los huesos. Sentate a comer."),
    MEDICA("medica", "Médica", Items.GLASS_BOTTLE, Items.HONEY_BOTTLE,
            () -> List.of(Blocks.CHEST, Blocks.FLOWER_POT, Blocks.BARREL), () -> List.of(Blocks.BREWING_STAND),
            "Controlá tu exposición antes de volver a la zona roja.", "Dormir también es medicina."),
    ALMACENERO("almacenero", "Almacenero", Items.PAPER, Items.CHEST,
            () -> List.of(Blocks.BARREL), () -> List.of(Blocks.CHEST),
            "Todo se anota. Lo que entra y lo que sale.", "El suministro de este mes vino corto."),
    PESCADOR("pescador", "Pescador", Items.FISHING_ROD, Items.COD,
            () -> List.of(Blocks.WATER), () -> List.of(Blocks.BARREL, Blocks.SPRUCE_PLANKS),
            "Volvieron los peces. Pocos, pero volvieron.", "Shh. Los vas a espantar."),
    OPERADORA("operadora", "Operadora de puente", Items.PAPER, Items.MAP,
            () -> List.of(Contenido.CHATARRA.get(), Contenido.LUZ_NAVE.get()), () -> List.of(Contenido.CASCO_NAVE_FRANJA.get()),
            "Lecturas estables. Por ahora.", "Sin autorización no se toca la consola."),
    TECNICO("tecnico", "Técnico de motores", Items.IRON_PICKAXE, Items.REDSTONE,
            () -> List.of(Contenido.CASCO_NAVE_FRANJA.get(), Contenido.TUBERIA.get(), Blocks.BARREL),
            () -> List.of(Blocks.ANVIL, Blocks.CRAFTING_TABLE, Blocks.BLAST_FURNACE),
            "Si el zumbido cambia de tono, corré.", "Llevo dos turnos sin dormir."),
    SOLDADO("soldado", "Soldado de WILLE", Items.IRON_SWORD, Items.IRON_SWORD,
            () -> List.of(Contenido.BALIZA_NERV.get(), Blocks.IRON_BARS, Blocks.LANTERN), () -> List.of(Contenido.BRASERO.get()),
            "Perímetro despejado.", "No te alejes de las balizas.");

    public final String id;
    public final String nombre;
    public final Item herramienta;
    public final Item producto;
    public final Supplier<List<Block>> recursos;
    public final Supplier<List<Block>> talleres;
    public final String[] frases;

    Oficio(String id, String nombre, Item herramienta, Item producto, Supplier<List<Block>> recursos,
            Supplier<List<Block>> talleres, String... frases) {
        this.id = id;
        this.nombre = nombre;
        this.herramienta = herramienta;
        this.producto = producto;
        this.recursos = recursos;
        this.talleres = talleres;
        this.frases = frases;
    }
}
