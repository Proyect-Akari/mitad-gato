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

    private static java.util.List<Oferta> ofertas(Oficio oficio) {
        return switch (oficio) {
            case AGRICULTORA -> java.util.List.of(new Oferta("minecraft:bone_meal", 4, "tercerimpacto:naranja", 2), new Oferta("minecraft:wheat", 8, "tercerimpacto:semillas_de_frutilla", 3), new Oferta("minecraft:bread", 2, "tercerimpacto:semillas_de_pimiento", 3), new Oferta("tercerimpacto:pimiento", 4, "tercerimpacto:racion_caliente", 4));
            case LENADOR -> java.util.List.of(new Oferta("minecraft:iron_ingot", 1, "minecraft:oak_log", 8), new Oferta("minecraft:bread", 3, "minecraft:spruce_log", 8), new Oferta("minecraft:coal", 4, "minecraft:charcoal", 6), new Oferta("tercerimpacto:racion_caliente", 3, "tercerimpacto:viga_oxidada", 8));
            case MECANICO -> java.util.List.of(new Oferta("tercerimpacto:chatarra", 4, "tercerimpacto:componente_electronico", 1), new Oferta("minecraft:iron_ingot", 2, "tercerimpacto:chatarra", 6), new Oferta("minecraft:copper_ingot", 6, "minecraft:redstone", 8), new Oferta("tercerimpacto:componente_electronico", 6, "minecraft:iron_block", 1));
            case COCINERA -> java.util.List.of(new Oferta("minecraft:wheat", 6, "tercerimpacto:racion_caliente", 2), new Oferta("tercerimpacto:tomate", 3, "tercerimpacto:caldo_de_arroz", 2), new Oferta("tercerimpacto:lechuga", 3, "minecraft:bread", 4), new Oferta("tercerimpacto:frutilla", 6, "minecraft:cake", 1));
            case MEDICA -> java.util.List.of(new Oferta("tercerimpacto:fragmento_de_nucleo", 2, "tercerimpacto:te_medicado", 2), new Oferta("tercerimpacto:pepino", 3, "tercerimpacto:venda", 3), new Oferta("tercerimpacto:naranja", 4, "tercerimpacto:parche_medico", 1), new Oferta("tercerimpacto:rabanito", 8, "minecraft:golden_apple", 1));
            case ALMACENERO -> java.util.List.of(new Oferta("tercerimpacto:insignia_nerv", 1, "minecraft:iron_ingot", 6), new Oferta("minecraft:iron_ingot", 4, "minecraft:bucket", 1), new Oferta("minecraft:oak_log", 8, "minecraft:charcoal", 6), new Oferta("minecraft:gold_ingot", 4, "tercerimpacto:filtro_activo", 6));
            case PESCADOR -> java.util.List.of(new Oferta("minecraft:string", 3, "minecraft:cooked_cod", 4), new Oferta("minecraft:bread", 2, "minecraft:cooked_salmon", 2), new Oferta("minecraft:iron_ingot", 2, "minecraft:fishing_rod", 1), new Oferta("tercerimpacto:pepino", 5, "minecraft:nautilus_shell", 1));
            case OPERADORA -> java.util.List.of(new Oferta("tercerimpacto:componente_electronico", 2, "tercerimpacto:filtro_activo", 2), new Oferta("minecraft:paper", 8, "minecraft:map", 2), new Oferta("minecraft:redstone", 6, "minecraft:compass", 1), new Oferta("tercerimpacto:tomate", 5, "tercerimpacto:componente_electronico", 3));
            case TECNICO -> java.util.List.of(new Oferta("minecraft:redstone", 8, "tercerimpacto:neutralizador", 6), new Oferta("minecraft:copper_ingot", 5, "tercerimpacto:componente_electronico", 1), new Oferta("tercerimpacto:chatarra", 8, "minecraft:iron_ingot", 3), new Oferta("tercerimpacto:pimiento", 6, "minecraft:diamond", 1));
            case SOLDADO -> java.util.List.of(new Oferta("minecraft:iron_ingot", 3, "minecraft:iron_sword", 1), new Oferta("minecraft:bread", 4, "tercerimpacto:municion_9mm", 8), new Oferta("minecraft:leather", 4, "minecraft:leather_boots", 1), new Oferta("tercerimpacto:frutilla", 5, "tercerimpacto:municion_perforante", 6));
        };
    }

    /** El precio según lo que la gente piense de Akari. */
    private static int precio(ServerPlayer j, int base) {
        double factor = new double[] {1.5, 1.25, 1.0, 0.85, 0.75}[com.tercerimpacto.social.Honor.nivel(j)];
        return Math.max(1, (int) Math.ceil(base * factor - 0.001));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static String nombre(String id, int n) {
        return n + " × " + new ItemStack(item(id)).getHoverName().getString();
    }

    /** Atajo: con el objeto en la mano se cierra el primer trato. */
    public static boolean cambiar(ServerPlayer j, Habitante h, ItemStack mano) {
        Oferta o = ofertas(h.oficio()).get(0);
        int cuesta = precio(j, o.cuantos());
        if (com.tercerimpacto.social.Honor.nivel(j) == 0 || !mano.is(item(o.pide())) || mano.getCount() < cuesta) return false;
        if (!j.isCreative()) mano.shrink(cuesta);
        entregar(j, h, o);
        return true;
    }

    private static void entregar(ServerPlayer j, Habitante h, Oferta o) {
        j.getInventory().placeItemBackInInventory(new ItemStack(item(o.da()), o.entrega()));
        h.playSound(SoundEvents.VILLAGER_YES, 0.8F, 1.0F);
        j.displayClientMessage(Component.literal(h.oficio().nombre + ": Trato hecho."), false);
    }

    public static void abrir(ServerPlayer j, Habitante h) {
        java.util.List<String> lineas = new java.util.ArrayList<>();
        var todas = ofertas(h.oficio());
        for (int i = 0; i < todas.size(); i++) {
            Oferta o = todas.get(i);
            int cuesta = precio(j, o.cuantos());
            int estado = i == 3 && com.tercerimpacto.social.Honor.nivel(j) < 3 ? 2
                    : j.getInventory().countItem(item(o.pide())) >= cuesta ? 1 : 0;
            lineas.add(o.pide() + "|" + cuesta + "|" + o.da() + "|" + o.entrega() + "|" + estado);
        }
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(j, new TruequePayload(h.getId(), h.oficio().nombre,
                com.tercerimpacto.social.Honor.nombre(j) + " (" + com.tercerimpacto.social.Honor.ver(j) + ")", lineas));
    }

    public static void trato(ServerPlayer j, TratoPayload p) {
        if (!(j.level().getEntity(p.entidad()) instanceof Habitante h) || j.distanceTo(h) > 8) return;
        var todas = ofertas(h.oficio());
        int honor = com.tercerimpacto.social.Honor.nivel(j);
        if (p.oferta() < 0 || p.oferta() >= todas.size() || honor == 0 || p.oferta() == 3 && honor < 3) return;
        Oferta o = todas.get(p.oferta());
        int cuesta = precio(j, o.cuantos());
        if (j.getInventory().countItem(item(o.pide())) >= cuesta) {
            com.tercerimpacto.equipo.ArmaItem.sacar(j, item(o.pide()), cuesta);
            entregar(j, h, o);
        }
        abrir(j, h);
    }

    private Trueque() { }
}
