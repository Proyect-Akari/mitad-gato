package com.tercerimpacto.equipo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.tercerimpacto.enemigo.Enemigos;

/** Hoja vibrante: solo corta de verdad mientras le quede energía. */
public class CuchilloItem extends Item {
    private final int capacidad;

    public CuchilloItem(Properties propiedades, int capacidad) {
        super(propiedades);
        this.capacidad = capacidad;
    }

    public static int carga(ItemStack pila) {
        return pila.getOrDefault(Equipo.CARGA.get(), 0);
    }

    /** Clic derecho: cambia la celda por una nueva. */
    @Override
    public InteractionResult use(Level nivel, Player jugadora, InteractionHand mano) {
        if (!(jugadora instanceof ServerPlayer j)) return InteractionResult.SUCCESS;
        ItemStack pila = j.getItemInHand(mano);
        if (carga(pila) >= capacidad) {
            j.displayClientMessage(Component.literal("Ya está cargado."), true);
        } else if (j.isCreative() || ArmaItem.sacar(j, Enemigos.BATERIA_CARGADA.get(), 1) == 1) {
            pila.set(Equipo.CARGA.get(), capacidad);
            nivel.playSound(null, j.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.6F, 1.8F);
            j.displayClientMessage(Component.literal("Celda nueva: " + capacidad + " golpes."), true);
        } else {
            j.displayClientMessage(Component.literal("Hace falta una celda de litio-azufre."), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBarVisible(ItemStack pila) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack pila) {
        return Math.round(13.0F * Math.min(carga(pila), capacidad) / capacidad);
    }

    @Override
    public int getBarColor(ItemStack pila) {
        return 0x35D9FF;
    }
}
