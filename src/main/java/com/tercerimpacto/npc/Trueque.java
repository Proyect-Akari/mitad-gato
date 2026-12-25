package com.tercerimpacto.npc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Sin dinero: cada oficio cambia una cosa por otra. */
public final class Trueque {
    private record Oferta(String pide, int cuantos, String da, int entrega) { }

    private static Oferta oferta(Oficio oficio) {
        return switch (oficio) {
            case AGRICULTORA -> new Oferta("minecraft:bone_meal", 4, "tercerimpacto:naranja", 2);
            case LENADOR -> new Oferta("minecraft:iron_ingot", 1, "minecraft:oak_log", 8);
            case MECANICO -> new Oferta("tercerimpacto:chatarra", 4, "tercerimpacto:componente_electronico", 1);
            case COCINERA -> new Oferta("minecraft:wheat", 6, "tercerimpacto:racion_caliente", 2);
            case MEDICA -> new Oferta("tercerimpacto:fragmento_de_nucleo", 2, "tercerimpacto:te_medicado", 2);
            case ALMACENERO -> new Oferta("tercerimpacto:insignia_nerv", 1, "minecraft:iron_ingot", 6);
            case PESCADOR -> new Oferta("minecraft:string", 3, "minecraft:cooked_cod", 4);
            case OPERADORA -> new Oferta("tercerimpacto:componente_electronico", 2, "tercerimpacto:filtro_activo", 2);
            case TECNICO -> new Oferta("minecraft:redstone", 8, "tercerimpacto:neutralizador", 6);
            case SOLDADO -> new Oferta("minecraft:iron_ingot", 3, "minecraft:iron_sword", 1);
        };
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static String nombre(String id, int n) {
        return n + " × " + new ItemStack(item(id)).getHoverName().getString();
    }

    public static String describir(Oficio oficio) {
        Oferta o = oferta(oficio);
        return "Cambio " + nombre(o.da(), o.entrega()) + " por " + nombre(o.pide(), o.cuantos()) + ".";
    }

    /** true si hubo trato. Solo mira lo que lleva en la mano. */
    public static boolean cambiar(ServerPlayer j, Habitante h, ItemStack mano) {
        Oferta o = oferta(h.oficio());
        if (!mano.is(item(o.pide())) || mano.getCount() < o.cuantos()) return false;
        if (!j.isCreative()) mano.shrink(o.cuantos());
        j.getInventory().placeItemBackInInventory(new ItemStack(item(o.da()), o.entrega()));
        h.playSound(SoundEvents.VILLAGER_YES, 0.8F, 1.0F);
        j.displayClientMessage(Component.literal(h.oficio().nombre + ": Trato hecho."), false);
        return true;
    }

    private Trueque() { }
}
