package com.tercerimpacto.social;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.equipo.Equipo;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.supervivencia.Clima;

/** Onda corta: agachada y con la mano vacía sobre una radio. */
public final class Radio {
    public static void usar(PlayerInteractEvent.RightClickBlock e) {
        if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer j)
                || !j.isShiftKeyDown() || !j.getMainHandItem().isEmpty()) return;
        var id = BuiltInRegistries.BLOCK.getKey(e.getLevel().getBlockState(e.getPos()).getBlock());
        if (!id.getNamespace().equals(TercerImpacto.MOD_ID) || !id.getPath().equals("radio")) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        sintonizar(j);
    }

    public static void sintonizar(ServerPlayer j) {
        if (!com.tercerimpacto.dialogo.Esperas.usar(j, "onda", 200)) {
            decir(j, "§7Solo estática.");
            return;
        }
        ServerLevel nivel = (ServerLevel) j.level();
        nivel.playSound(null, j.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.6F, 0.5F);
        switch (j.getRandom().nextInt(5)) {
            case 0 -> decir(j, "§7§okshhh... ...no dejen la ventana... ...kshh");
            case 1 -> decir(j, "§7Parte táctico: " + switch (Clima.actual(nivel)) {
                case TORMENTA -> "tormenta de sal en el Páramo.";
                case ACIDA -> "llovizna ácida sobre los pilares.";
                case NIEBLA -> "niebla cerrada en el bosque.";
                case DESPEJADO -> "cielo estable, sin novedades.";
            });
            case 2 -> Contratos.pedir(j);
            default -> {
                if (Progreso.ver(j, "onda_activa") == 0) {
                    double a = j.getRandom().nextDouble() * Math.PI * 2;
                    int lejos = 60 + j.getRandom().nextInt(120);
                    Progreso.poner(j, "onda_x", j.getBlockX() + (int) (Math.cos(a) * lejos));
                    Progreso.poner(j, "onda_z", j.getBlockZ() + (int) (Math.sin(a) * lejos));
                    Progreso.poner(j, "onda_activa", 1);
                }
                decir(j, "§eVoz cifrada: «depósito en " + Progreso.ver(j, "onda_x") + " / " + Progreso.ver(j, "onda_z") + "».");
            }
        }
    }

    /** Al llegar a las coordenadas aparece el depósito. */
    public static void tick(ServerPlayer j) {
        if (Progreso.ver(j, "onda_activa") == 0 || j.isSpectator()) return;
        int x = Progreso.ver(j, "onda_x"), z = Progreso.ver(j, "onda_z");
        if (Math.abs(j.getX() - x) > 10 || Math.abs(j.getZ() - z) > 10) return;
        ServerLevel nivel = (ServerLevel) j.level();
        BlockPos p = new BlockPos(x, nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        nivel.setBlockAndUpdate(p, Blocks.BARREL.defaultBlockState());
        if (nivel.getBlockEntity(p) instanceof net.minecraft.world.Container c) {
            c.setItem(4, new ItemStack(Items.IRON_INGOT, 3 + j.getRandom().nextInt(4)));
            c.setItem(12, new ItemStack(Equipo.CARCASA.get()));
            c.setItem(14, new ItemStack(Items.CHARCOAL, 6));
            if (j.getRandom().nextInt(4) == 0) c.setItem(22, new ItemStack(Items.DIAMOND));
        }
        Progreso.poner(j, "onda_activa", 0);
        Progreso.sumar(j, "depositos", 1);
        decir(j, "§aEncontraste el depósito.");
    }

    private static void decir(ServerPlayer j, String s) {
        j.displayClientMessage(Component.literal(s), false);
    }

    private Radio() { }
}
