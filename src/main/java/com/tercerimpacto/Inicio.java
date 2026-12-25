package com.tercerimpacto;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.mundo.Puesto;

/** Primera entrada al mundo y botín de las criaturas. */
public final class Inicio {
    public static void entrar(PlayerEvent.PlayerLoggedInEvent evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j) || System.getenv("TI_PRUEBA") != null) return;
        if (com.tercerimpacto.progreso.Progreso.ver(j, "guia") == 0) {
            com.tercerimpacto.progreso.Progreso.poner(j, "guia", 1);
            j.getInventory().placeItemBackInInventory(new ItemStack(Contenido.GUIA.get()));
        }
        if (j.getData(Datos.INICIADA)) return;
        j.setData(Datos.INICIADA, true);
        j.getInventory().placeItemBackInInventory(new ItemStack(Contenido.CELULAR.get()));
        j.getInventory().placeItemBackInInventory(new ItemStack(Contenido.FILTRO.get()));
        com.tercerimpacto.mundo.Sitio.centro((ServerLevel) j.level()).ifPresent(c -> j.displayClientMessage(
                Component.literal("La aldea de WILLE está en x " + c.getX() + ", z " + c.getZ() + "."), false));
    }

    /** El puesto se levanta cuando la jugadora ya está en el suelo del Páramo. */
    public static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j) || j.tickCount != 60) return;
        if (System.getenv("TI_PRUEBA") != null || j.getData(Datos.PUESTO) || j.isSpectator()) return;
        if (com.tercerimpacto.mundo.Sitio.dentro((ServerLevel) j.level(), j.blockPosition())) return;
        ServerLevel nivel = (ServerLevel) j.level();
        String bioma = nivel.getBiome(j.blockPosition()).getRegisteredName();
        if (!bioma.startsWith(TercerImpacto.MOD_ID)) return;
        j.setData(Datos.PUESTO, true);
        Puesto.construir(nivel, j.blockPosition());
        j.displayClientMessage(Component.literal(
                "Puesto de Vigilancia de NERV. Hay un celular en tu inventario: úsalo para llamar."), false);
    }

    /** Lo que se cae al morir espera media hora en vez de cinco minutos. */
    public static void caida(LivingDropsEvent evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j)) return;
        evento.getDrops().forEach(d -> d.lifespan = 36000);
        com.tercerimpacto.progreso.Progreso.poner(j, "caida", 1);
        com.tercerimpacto.progreso.Progreso.poner(j, "caida_x", j.getBlockX());
        com.tercerimpacto.progreso.Progreso.poner(j, "caida_y", j.getBlockY());
        com.tercerimpacto.progreso.Progreso.poner(j, "caida_z", j.getBlockZ());
    }

    public static void regreso(PlayerEvent.PlayerRespawnEvent evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j) || evento.isEndConquered()
                || com.tercerimpacto.progreso.Progreso.ver(j, "caida") == 0) return;
        j.displayClientMessage(Component.literal("Caíste en x " + com.tercerimpacto.progreso.Progreso.ver(j, "caida_x")
                + ", y " + com.tercerimpacto.progreso.Progreso.ver(j, "caida_y")
                + ", z " + com.tercerimpacto.progreso.Progreso.ver(j, "caida_z") + ". Tus cosas aguantan 30 minutos."), false);
    }

    public static void botin(LivingDropsEvent evento) {
        var victima = evento.getEntity();
        if (!(victima instanceof Monster) || !(victima.level() instanceof ServerLevel nivel)) return;
        if (!nivel.getBiome(victima.blockPosition()).getRegisteredName().startsWith(TercerImpacto.MOD_ID)) return;
        var azar = nivel.getRandom();
        ItemStack pila = azar.nextInt(3) == 0 ? new ItemStack(Contenido.COMPONENTE.get())
                : azar.nextInt(6) == 0 ? new ItemStack(Contenido.INSIGNIA.get())
                : azar.nextInt(8) == 0 ? new ItemStack(Contenido.SEMILLAS.get()) : ItemStack.EMPTY;
        if (pila.isEmpty()) return;
        evento.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(nivel,
                victima.getX(), victima.getY() + 0.5, victima.getZ(), pila));
    }

    private Inicio() { }
}
