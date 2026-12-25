package com.tercerimpacto;

import java.util.Arrays;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;

/** El libro que explica cómo sobrevivir. */
public class Guia extends Item {
    private static final String[] PAGINAS = {
            "DIARIO DE CAMPO\n\nPara Akari.\n\nSi lo estás leyendo, seguís viva. Seguí así.\n\n(Volvé a hacerlo: libro + tierra roja.)",
            "PRIMEROS PASOS\n\n1. Juntá madera.\n2. Llegá a la aldea.\n3. Mirá el objetivo sobre la barra.\n\nSe cobra en las consolas de la nave.",
            "TU CABEZA\n\nSin cordura temblás y ves mal, pero pegás más.\n\nTé, cigarrillos, el cuaderno y la cinta ayudan.",
            "LA TIERRA ROJA\n\nContamina. Volvé a zonas limpias y llevá filtros.\n\nEl neutralizador limpia el suelo para plantar.",
            "LA GENTE\n\nHablales por el chat (con clave de Gemini):\n«juntá madera», «seguime», «traeme comida».\n\nEl celular llama a los cercanos a vos.",
            "TRUEQUE\n\nClic derecho en un aldeano con lo que pide en la mano.\n\nSin nada, te dice qué cambia.",
            "EXPLORAR\n\nEl detector marca sitios con cajas negras.\n\nAgachada, marca la aldea y donde caíste.",
            "ARMAS\n\nAgachada: la pistola recarga y la carabina cambia de modo.\n\nLos disparos atraen guardias y monstruos.",
            "SI CAÉS\n\nTus cosas quedan 30 minutos en el lugar.\n\nAnotá las coordenadas que aparecen al volver."};

    public Guia(Properties propiedades) {
        super(propiedades);
    }

    static WrittenBookContent contenido() {
        return new WrittenBookContent(Filterable.passThrough("Diario de campo"), "Ritsuko", 0,
                Arrays.stream(PAGINAS).map(p -> Filterable.passThrough((Component) Component.literal(p))).toList(), true);
    }

    @Override
    public InteractionResult use(Level nivel, Player jugadora, InteractionHand mano) {
        if (jugadora instanceof ServerPlayer j) j.openItemGui(j.getItemInHand(mano), mano);
        return InteractionResult.SUCCESS;
    }
}
