package com.tercerimpacto.progreso;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import com.tercerimpacto.dialogo.Esperas;
import com.tercerimpacto.mundo.Hallazgos;

/** Señala el sitio sin revisar más cercano. */
public class DetectorItem extends Item {
    private static final String[] RUMBOS = {"norte", "noreste", "este", "sudeste", "sur", "sudoeste", "oeste", "noroeste"};

    public DetectorItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResult use(Level nivel, Player jugadora, InteractionHand mano) {
        if (!(jugadora instanceof ServerPlayer j) || !(nivel instanceof ServerLevel mundo)) return InteractionResult.SUCCESS;
        if (!Esperas.usar(j, "detector", 60)) return InteractionResult.SUCCESS;
        if (j.isShiftKeyDown()) {
            com.tercerimpacto.mundo.Sitio.centro(mundo).ifPresent(c -> decir(j, "Aldea de WILLE: " + rumbo(j, c.getX(), c.getZ())));
            if (Progreso.ver(j, "caida") > 0) {
                decir(j, "Donde caíste: " + rumbo(j, Progreso.ver(j, "caida_x"), Progreso.ver(j, "caida_z")));
            }
            return InteractionResult.SUCCESS;
        }
        var h = cercano(mundo, j);
        String texto = "Solo estática. No hay señales cerca.";
        if (h != null) {
            texto = "Señal de " + h.tipo().nombre + ": " + rumbo(j, h.caja().getX(), h.caja().getZ());
        }
        j.displayClientMessage(Component.literal("§e[Detector] §r" + texto), false);
        mundo.playSound(null, j.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 1.0F, h == null ? 0.6F : 1.6F);
        return InteractionResult.SUCCESS;
    }

    private static void decir(ServerPlayer j, String texto) {
        j.displayClientMessage(Component.literal("§e[Detector] §r" + texto), false);
    }

    /** Distancia y punto cardinal; 0 grados es el norte (-z) y crece hacia el este. */
    private static String rumbo(ServerPlayer j, int x, int z) {
        double dx = x - j.getX(), dz = z - j.getZ();
        int r = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45), 8);
        return (int) Math.sqrt(dx * dx + dz * dz) + " m al " + RUMBOS[r];
    }

    public static Hallazgos.Hallazgo cercano(ServerLevel nivel, ServerPlayer j) {
        int cx = Math.floorDiv(j.getBlockX(), Hallazgos.CELDA), cz = Math.floorDiv(j.getBlockZ(), Hallazgos.CELDA);
        Hallazgos.Hallazgo mejor = null;
        double distancia = Double.MAX_VALUE;
        for (int a = -5; a <= 5; a++) {
            for (int b = -5; b <= 5; b++) {
                var h = Hallazgos.en(nivel, cx + a, cz + b).orElse(null);
                if (h == null || Registros.leido(j, h)) continue;
                double d = h.centro().distSqr(j.blockPosition());
                if (d < distancia) {
                    distancia = d;
                    mejor = h;
                }
            }
        }
        return mejor;
    }
}
