package com.tercerimpacto.sistemas;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import com.tercerimpacto.cordura.Cordura;
import com.tercerimpacto.dialogo.Esperas;
import com.tercerimpacto.progreso.Progreso;

/** Mayor o menor: clic apuesta a mayor, agachada a menor. Tres seguidas calman. */
public class CartasItem extends Item {
    private static final String[] VALORES = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"};

    public CartasItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResult use(Level nivel, Player jugadora, InteractionHand mano) {
        if (!(jugadora instanceof ServerPlayer j)) return InteractionResult.SUCCESS;
        int antes = Progreso.ver(j, "carta");
        int nueva = 1 + j.getRandom().nextInt(13);
        String texto;
        if (antes == 0) {
            texto = "Sale " + VALORES[nueva - 1] + ". ¿La próxima es mayor (clic) o menor (agachada)?";
        } else {
            boolean acierto = j.isShiftKeyDown() ? nueva < antes : nueva > antes;
            int racha = nueva == antes ? Progreso.ver(j, "racha") : acierto ? Progreso.ver(j, "racha") + 1 : 0;
            Progreso.poner(j, "racha", racha);
            texto = "Sale " + VALORES[nueva - 1] + (nueva == antes ? ": empate." : acierto ? ": acertaste." : ": fallaste.")
                    + " Racha " + racha + ".";
            if (acierto && racha % 3 == 0 && Esperas.usar(j, "cartas", 2400)) Cordura.sumar(j, 10);
        }
        Progreso.poner(j, "carta", nueva);
        com.tercerimpacto.progreso.Diario.evento(j, "cartas", 1);
        j.displayClientMessage(Component.literal(texto), true);
        return InteractionResult.SUCCESS;
    }
}
