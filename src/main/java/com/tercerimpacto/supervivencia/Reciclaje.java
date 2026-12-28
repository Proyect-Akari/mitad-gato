package com.tercerimpacto.supervivencia;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.equipo.Equipo;
import com.tercerimpacto.equipo.Ruido;
import com.tercerimpacto.progreso.TerminalPayload;

/** Desarmar chatarra con pulso fino: si sale mal, se oye. */
public final class Reciclaje {
    private static final Set<String> DESARMABLES = Set.of("chatarra", "tuberia", "monitor", "radio", "cable", "servidor", "tanque");
    private static final Map<ServerPlayer, BlockPos> EN_CURSO = new WeakHashMap<>();

    private static boolean desarmable(ServerLevel nivel, BlockPos pos) {
        var id = BuiltInRegistries.BLOCK.getKey(nivel.getBlockState(pos).getBlock());
        if (nivel.getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.DoorBlock
                || nivel.getBlockState(pos).is(com.tercerimpacto.social.Accesos.CAMARA.get())) return true;
        return id.getNamespace().equals(TercerImpacto.MOD_ID) && DESARMABLES.contains(id.getPath());
    }

    public static void usar(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || !j.isShiftKeyDown()
                || !e.getItemStack().is(Equipo.CORTADOR.get()) || !desarmable((ServerLevel) e.getLevel(), e.getPos())) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        empezar(j, e.getPos());
    }

    public static void empezar(ServerPlayer j, BlockPos pos) {
        EN_CURSO.put(j, pos.immutable());
        PacketDistributor.sendToPlayer(j, new TerminalPayload("juego_precision", "Desarmado de precisión",
                List.of(), List.of(), List.of()));
    }

    public static void resolver(ServerPlayer j, boolean bien) {
        BlockPos pos = EN_CURSO.remove(j);
        ServerLevel nivel = (ServerLevel) j.level();
        if (pos == null || j.blockPosition().distSqr(pos) > 64 || !desarmable(nivel, pos)) return;
        if (!bien) {
            nivel.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0F, 1.6F);
            Ruido.emitir(nivel, j, 24);
            j.displayClientMessage(Component.literal("§cChasquido metálico. Eso se oyó lejos."), false);
            return;
        }
        var estado = nivel.getBlockState(pos);
        if (estado.is(com.tercerimpacto.social.Accesos.CAMARA.get())) {
            nivel.setBlockAndUpdate(pos, estado.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, false));
            nivel.scheduleTick(pos, estado.getBlock(), 2400);
            j.displayClientMessage(Component.literal("§aCámara apagada por dos minutos."), true);
            return;
        }
        if (estado.getBlock() instanceof net.minecraft.world.level.block.DoorBlock puerta) {
            com.tercerimpacto.social.Accesos.forzada(j, estado.getValue(net.minecraft.world.level.block.DoorBlock.HALF)
                    == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER ? pos : pos.below());
            puerta.setOpen(j, nivel, estado, pos, true);
            nivel.scheduleTick(pos, puerta, 80);
            j.displayClientMessage(Component.literal("§aLa cerradura cede."), true);
            return;
        }
        nivel.destroyBlock(pos, false);
        var azar = j.getRandom();
        j.getInventory().placeItemBackInInventory(new ItemStack(Items.COPPER_INGOT, 1 + azar.nextInt(2)));
        j.getInventory().placeItemBackInInventory(new ItemStack(Items.REDSTONE, 1 + azar.nextInt(2)));
        if (azar.nextBoolean()) j.getInventory().placeItemBackInInventory(new ItemStack(Items.QUARTZ));
        if (azar.nextInt(4) == 0) j.getInventory().placeItemBackInInventory(new ItemStack(Equipo.CARCASA.get()));
        nivel.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 0.8F);
        j.displayClientMessage(Component.literal("§aDesarmado sin un ruido."), true);
    }

    private Reciclaje() { }
}
