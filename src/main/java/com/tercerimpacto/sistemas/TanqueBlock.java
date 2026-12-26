package com.tercerimpacto.sistemas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import com.tercerimpacto.progreso.Progreso;

/** Carbón activado, agua, verdura y tiempo: en ese orden o en cualquiera, pero sin saltarse nada. */
public class TanqueBlock extends Block {
    public TanqueBlock(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack pila, BlockState estado, Level nivel, BlockPos pos, Player jugadora,
            InteractionHand mano, BlockHitResult golpe) {
        if (mano != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(nivel instanceof ServerLevel mundo) || !(jugadora instanceof ServerPlayer j)) return InteractionResult.SUCCESS;
        LavadoData datos = LavadoData.de(mundo);
        var t = datos.ver(pos);
        if (!t.entrada().isEmpty()) {
            retirar(mundo, j, datos, t);
        } else if ((pila.is(Items.COAL) || pila.is(Items.CHARCOAL)) && t.carbon() < 4) {
            datos.poner(new LavadoData.Tanque(t.pos(), t.carbon() + 1, t.agua(), "", 0, 0));
            if (!j.isCreative()) pila.shrink(1);
            sonar(mundo, pos, j, "Carbón activado: " + (t.carbon() + 1));
        } else if (pila.is(Items.WATER_BUCKET) && !t.agua()) {
            datos.poner(new LavadoData.Tanque(t.pos(), t.carbon(), true, "", 0, 0));
            if (!j.isCreative()) j.setItemInHand(mano, new ItemStack(Items.BUCKET));
            sonar(mundo, pos, j, "Tanque lleno de agua.");
        } else {
            var receta = Lavado.de(mundo.getServer(), pila.getItem());
            if (receta == null) {
                decir(j, "Tanque: carbón " + t.carbon() + ", agua " + (t.agua() ? "sí" : "no") + ".");
            } else if (!t.agua()) {
                decir(j, "Falta agua.");
            } else if (t.carbon() < receta.carbon()) {
                decir(j, "Falta carbón activado: hacen falta " + receta.carbon() + ".");
            } else {
                int cuantos = Math.min(16, pila.getCount());
                String id = BuiltInRegistries.ITEM.getKey(pila.getItem()).toString();
                datos.poner(new LavadoData.Tanque(t.pos(), t.carbon() - receta.carbon(), true, id, cuantos,
                        mundo.getGameTime() + receta.segundos() * 20L));
                if (!j.isCreative()) pila.shrink(cuantos);
                sonar(mundo, pos, j, "En inmersión: " + receta.segundos() + " segundos. No lo saques antes.");
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Sacarlo antes de tiempo devuelve la verdura tal como entró. */
    private static void retirar(ServerLevel nivel, ServerPlayer j, LavadoData datos, LavadoData.Tanque t) {
        var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(t.entrada()));
        var receta = Lavado.de(nivel.getServer(), item);
        boolean listo = nivel.getGameTime() >= t.listo() && receta != null;
        if (!listo && !j.isShiftKeyDown()) {
            decir(j, "Faltan " + (t.listo() - nivel.getGameTime()) / 20 + " s. (Agachada: sacar ya, sin terminar.)");
            return;
        }
        j.getInventory().placeItemBackInInventory(new ItemStack(listo ? receta.salida() : item, t.cantidad()));
        datos.poner(new LavadoData.Tanque(t.pos(), t.carbon(), false, "", 0, 0));
        if (listo) {
            Progreso.sumar(j, "lotes", 1);
            com.tercerimpacto.progreso.Diario.evento(j, "lavar", 1);
        }
        sonar(nivel, t.pos(), j, listo ? "Lote limpio." : "Lo sacaste antes: sigue contaminado.");
    }

    private static void sonar(ServerLevel nivel, BlockPos pos, ServerPlayer j, String texto) {
        nivel.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.7F, 1.2F);
        decir(j, texto);
    }

    private static void decir(ServerPlayer j, String texto) {
        j.displayClientMessage(Component.literal(texto), true);
    }
}
