package com.tercerimpacto.npc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** La mochila y la lista de pendientes de cada uno. */
public final class Encargos {
    public final SimpleContainer mochila = new SimpleContainer(18);
    final Deque<Encargo> cola = new ArrayDeque<>();
    /** Cambia cada vez que llegan órdenes nuevas, para soltar lo que se estaba haciendo. */
    int version;

    public boolean ocupado() {
        return !cola.isEmpty();
    }

    /** Lo que alguien pidió no se corta para ir a dormir; la iniciativa propia sí. */
    boolean pedido() {
        return !cola.isEmpty() && cola.peek().solicitante() != null;
    }

    public void reemplazar(List<Encargo> nuevos) {
        cola.clear();
        cola.addAll(nuevos);
        version++;
    }

    public String describirPendiente() {
        if (cola.isEmpty()) return "nada";
        Encargo e = cola.peek();
        return (e.tipo() + " " + e.objetivo()).trim();
    }

    public String describirMochila() {
        Map<String, Integer> cosas = new LinkedHashMap<>();
        for (ItemStack s : mochila.getItems()) {
            if (!s.isEmpty()) cosas.merge(s.getHoverName().getString(), s.getCount(), Integer::sum);
        }
        if (cosas.isEmpty()) return "vacía";
        List<String> partes = new ArrayList<>();
        cosas.forEach((nombre, n) -> partes.add(n + " " + nombre));
        return String.join(", ", partes);
    }

    /** Si no entra, cae al suelo: nunca desaparece. */
    void meter(PathfinderMob npc, ItemStack item) {
        ItemStack resto = mochila.addItem(item);
        if (!resto.isEmpty() && npc.level() instanceof ServerLevel nivel) npc.spawnAtLocation(nivel, resto);
    }

    void soltarTodo(PathfinderMob npc, ServerLevel nivel) {
        for (ItemStack s : mochila.removeAllItems()) npc.spawnAtLocation(nivel, s);
    }

    void guardar(ValueOutput salida) {
        ContainerHelper.saveAllItems(salida, mochila.getItems());
        salida.store("encargos", Codec.STRING.listOf(), cola.stream().map(Encargo::guardar).toList());
    }

    void leer(ValueInput entrada) {
        ContainerHelper.loadAllItems(entrada, mochila.getItems());
        cola.clear();
        entrada.read("encargos", Codec.STRING.listOf()).ifPresent(l -> l.forEach(s -> cola.add(Encargo.leer(s))));
    }
}
