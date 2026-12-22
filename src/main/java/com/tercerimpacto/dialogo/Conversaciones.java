package com.tercerimpacto.dialogo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import com.tercerimpacto.Datos;
import com.tercerimpacto.cordura.Cordura;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Relacion;

/** El servidor decide qué se muestra y qué efectos tiene cada respuesta. */
public final class Conversaciones {
    private record Charla(UUID personaje, List<Arbol.Opcion> opciones) { }

    private static final Map<UUID, Charla> ABIERTAS = new HashMap<>();

    public static void registrarPaquetes(RegisterPayloadHandlersEvent evento) {
        var registro = evento.registrar("1");
        registro.playToClient(AbrirDialogoPayload.TYPE, AbrirDialogoPayload.CODEC);
        registro.playToServer(ElegirPayload.TYPE, ElegirPayload.CODEC, (paquete, contexto) -> {
            if (contexto.player() instanceof ServerPlayer jugadora) elegir(jugadora, paquete.opcion());
        });
    }

    public static void abrir(ServerPlayer jugadora, Personaje npc) {
        Arbol arbol = Dialogos.de(npc.rol().id);
        if (arbol == null) return;
        arbol.inicio().stream()
                .filter(e -> e.si().map(c -> cumple(c, jugadora, npc)).orElse(true))
                .findFirst()
                .ifPresent(e -> mostrar(jugadora, npc, arbol, e.nodo()));
    }

    private static void mostrar(ServerPlayer jugadora, Personaje npc, Arbol arbol, String id) {
        Arbol.Nodo nodo = arbol.nodos().get(id);
        if (nodo == null) return;
        List<Arbol.Opcion> visibles = nodo.opciones().stream()
                .filter(o -> o.si().map(c -> cumple(c, jugadora, npc)).orElse(true))
                .toList();
        ABIERTAS.put(jugadora.getUUID(), new Charla(npc.getUUID(), visibles));
        PacketDistributor.sendToPlayer(jugadora, new AbrirDialogoPayload(npc.rol().nombre, nodo.texto(),
                visibles.stream().map(Arbol.Opcion::texto).toList()));
    }

    private static void elegir(ServerPlayer jugadora, int indice) {
        Charla charla = ABIERTAS.remove(jugadora.getUUID());
        if (charla == null || indice < 0 || indice >= charla.opciones().size()) return;
        ServerLevel nivel = (ServerLevel) jugadora.level();
        if (!(nivel.getEntity(charla.personaje()) instanceof Personaje npc) || npc.distanceToSqr(jugadora) > 64) return;
        Arbol.Opcion opcion = charla.opciones().get(indice);
        opcion.efectos().ifPresent(e -> aplicar(e, jugadora, npc));
        Arbol arbol = Dialogos.de(npc.rol().id);
        if (arbol != null) opcion.ir().ifPresent(destino -> mostrar(jugadora, npc, arbol, destino));
    }

    private static boolean es(ItemStack pila, Identifier id) {
        return !pila.isEmpty() && BuiltInRegistries.ITEM.getKey(pila.getItem()).equals(id);
    }

    private static boolean cumple(Arbol.Condicion c, ServerPlayer j, Personaje npc) {
        Relacion r = npc.relacion(j);
        long hora = j.level().getDayTime() % 24000;
        int cordura = j.getData(Datos.CORDURA);
        return c.confianzaMin().map(v -> r.confianza >= v).orElse(true)
                && c.confianzaMax().map(v -> r.confianza <= v).orElse(true)
                && c.bandera().map(r.banderas::contains).orElse(true)
                && c.sinBandera().map(b -> !r.banderas.contains(b)).orElse(true)
                && c.enMano().map(id -> es(j.getMainHandItem(), id)).orElse(true)
                && c.equipado().map(id -> java.util.Arrays.stream(EquipmentSlot.values())
                        .anyMatch(s -> es(j.getItemBySlot(s), id))).orElse(true)
                && c.lleva().map(id -> j.getInventory().contains(s -> es(s, id))).orElse(true)
                && c.hora().map(h -> h.equals("noche") == (hora >= 13000)).orElse(true)
                && c.corduraMin().map(v -> cordura >= v).orElse(true)
                && c.corduraMax().map(v -> cordura <= v).orElse(true);
    }

    private static void aplicar(Arbol.Efecto e, ServerPlayer jugadora, Personaje npc) {
        Relacion r = npc.relacion(jugadora);
        e.confianza().ifPresent(r::confiar);
        e.bandera().ifPresent(r.banderas::add);
        e.cordura().ifPresent(v -> Cordura.sumar(jugadora, v));
        e.dar().flatMap(BuiltInRegistries.ITEM::getOptional).ifPresent(item ->
                jugadora.getInventory().placeItemBackInInventory(new ItemStack(item)));
        if (e.autorizar()) r.banderas.add("autorizada");
        if (e.escoltar()) npc.escoltar(jugadora);
        if (e.hostil()) npc.volverHostil(jugadora);
        if (e.paralizar()) {
            // Agarre de nuca: inmóvil unos segundos.
            jugadora.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 9, false, false, true));
        }
    }

    private Conversaciones() { }
}
