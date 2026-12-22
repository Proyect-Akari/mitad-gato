package com.tercerimpacto.cordura;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Datos;

/** La cordura baja con soledad, hambre, heridas y Campo L. */
public final class Cordura {
    public static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer jugadora)) return;
        int alivio = jugadora.getData(Datos.ALIVIO);
        if (alivio > 0) { // fumar devuelve la calma poco a poco
            jugadora.setData(Datos.ALIVIO, alivio - 1);
            sumar(jugadora, 1);
        }
        if (jugadora.tickCount % 40 != 0 || jugadora.isCreative() || jugadora.isSpectator()) return;
        ServerLevel nivel = (ServerLevel) jugadora.level();

        // Un brasero cerca calma y detiene la caída.
        boolean brasero = net.minecraft.core.BlockPos.betweenClosedStream(
                jugadora.blockPosition().offset(-4, -2, -4), jugadora.blockPosition().offset(4, 2, 4))
                .anyMatch(p -> nivel.getBlockState(p).is(Contenido.BRASERO.get()));
        if (brasero) {
            sumar(jugadora, 1);
            return;
        }

        int perdida = 0;
        if (jugadora.getFoodData().getFoodLevel() <= 6) perdida++;
        if (jugadora.getHealth() <= 8.0F) perdida++;
        if (jugadora.getData(Datos.EXPOSICION) >= 60) perdida++;
        // Soledad: 1 punto cada 30 segundos sin nadie cerca.
        boolean sola = nivel.players().stream().noneMatch(o -> o != jugadora && o.distanceToSqr(jugadora) < 2304)
                && nivel.getEntitiesOfClass(com.tercerimpacto.npc.Personaje.class, jugadora.getBoundingBox().inflate(48)).isEmpty()
                && nivel.getEntitiesOfClass(Villager.class, jugadora.getBoundingBox().inflate(48)).isEmpty();
        if (sola && jugadora.tickCount % 600 == 0) perdida++;
        if (perdida > 0 && alivio == 0) sumar(jugadora, -perdida);
    }

    public static void despertar(PlayerWakeUpEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer jugadora && jugadora.getSleepTimer() >= 100) {
            sumar(jugadora, 40);
        }
    }

    public static void sumar(ServerPlayer jugadora, int cantidad) {
        int antes = jugadora.getData(Datos.CORDURA);
        int ahora = Math.clamp(antes + cantidad, 0, 100);
        if (ahora == antes) return;
        jugadora.setData(Datos.CORDURA, ahora);
        if (antes >= 60 && ahora < 60) {
            jugadora.displayClientMessage(Component.translatable("mensaje.tercerimpacto.voces"), false);
        }
    }

    private Cordura() { }
}
