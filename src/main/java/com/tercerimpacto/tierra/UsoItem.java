package com.tercerimpacto.tierra;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.cordura.Cordura;
import com.tercerimpacto.dialogo.Esperas;

/** Recuerdos que se usan: el cuaderno, el reproductor, las semillas selladas. */
public class UsoItem extends Item {
    public enum Tipo { CUADERNO, REPRODUCTOR, SEMILLAS }

    private static final String[] PAGINAS = {
        "«Hoy la tierra del vaso número cuatro no cambió de color.»",
        "«A. dice sopa antes de saber decir mamá. No sé si reírme.»",
        "«Si la sal se lava tres veces, la raíz aguanta.»",
        "«Las orejas no son un error. El error fue mío.»",
        "«Misato pregunta por ti como si preguntara por el inventario.»",
        "«Los naranjos guardados en las bóvedas ya están injertados. Solo necesitan luz.»"
    };

    private final Tipo tipo;

    public UsoItem(Properties propiedades, Tipo tipo) {
        super(propiedades);
        this.tipo = tipo;
    }

    @Override
    public InteractionResult use(Level nivel, Player jugadora, InteractionHand mano) {
        if (!(jugadora instanceof ServerPlayer j)) return InteractionResult.SUCCESS;
        switch (tipo) {
            case CUADERNO -> {
                j.displayClientMessage(Component.literal(PAGINAS[j.getRandom().nextInt(PAGINAS.length)]), false);
                if (Esperas.usar(j, "cuaderno", 6000)) Cordura.sumar(j, 8);
            }
            case REPRODUCTOR -> {
                if (!Esperas.usar(j, "reproductor", 3600)) {
                    j.displayClientMessage(Component.literal("La cinta todavía se está rebobinando."), true);
                    return InteractionResult.SUCCESS;
                }
                Cordura.sumar(j, 20);
                sonar(j, SoundEvents.NOTE_BLOCK_CHIME.value());
                j.displayClientMessage(Component.literal("La cinta vieja suena bajito. Las voces se alejan."), true);
            }
            case SEMILLAS -> {
                Item[] posibles = {net.minecraft.world.item.Items.WHEAT_SEEDS, net.minecraft.world.item.Items.CARROT,
                        net.minecraft.world.item.Items.POTATO, net.minecraft.world.item.Items.BEETROOT_SEEDS,
                        net.minecraft.world.item.Items.PUMPKIN_SEEDS};
                for (int i = 0; i < 4; i++) {
                    j.getInventory().placeItemBackInInventory(new net.minecraft.world.item.ItemStack(
                            posibles[j.getRandom().nextInt(posibles.length)], 2));
                }
                if (j.getRandom().nextInt(3) == 0) {
                    j.getInventory().placeItemBackInInventory(new net.minecraft.world.item.ItemStack(Contenido.ESQUEJE.get()));
                }
                sonar(j, SoundEvents.BUNDLE_DROP_CONTENTS);
                if (!j.isCreative()) j.getItemInHand(mano).shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void sonar(ServerPlayer j, SoundEvent sonido) {
        j.level().playSound(null, j.blockPosition(), sonido, SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
