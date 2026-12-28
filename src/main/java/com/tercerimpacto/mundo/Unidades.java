package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.tercerimpacto.progreso.Progreso;

/** Las Unidades 02 y 08 se gastan con los días y los asedios, y se reparan en la aldea. */
public final class Unidades {
    private static final String[] NOMBRES = {"Unidad 02", "Unidad 08"};
    private static final Block[] COLOR = {Blocks.RED_CONCRETE, Blocks.PINK_CONCRETE};

    private static int desgaste(ServerPlayer j, int cual) {
        return Progreso.ver(j, "desgaste_" + cual);
    }

    public static void dano(ServerPlayer j, int n) {
        for (int i = 0; i < 2; i++) Progreso.poner(j, "desgaste_" + i, Math.min(100, desgaste(j, i) + n));
        j.displayClientMessage(Component.literal("§cLas unidades volvieron golpeadas. Mirá /unidades."), false);
    }

    public static void tick(ServerPlayer j) {
        if (j.tickCount % 100 != 0 || Obras.nivel(j) < 1) return;
        ServerLevel nivel = (ServerLevel) j.level();
        int dia = (int) (nivel.getDayTime() / 24000);
        if (Progreso.ver(j, "unidades_dia") < dia) {
            Progreso.poner(j, "unidades_dia", dia);
            for (int i = 0; i < 2; i++) Progreso.poner(j, "desgaste_" + i, Math.min(100, desgaste(j, i) + 8));
        }
        dibujar(j, nivel);
    }

    private static BlockPos base(ServerLevel nivel, int cual) {
        var centro = Sitio.centro(nivel);
        if (centro.isEmpty()) return null;
        BlockPos p = centro.get().offset(cual == 0 ? -18 : 18, 0, 72);
        return nivel.isLoaded(p) ? Sitio.suelo(nivel, p.getX(), p.getZ(), centro.get().getY() + 24) : null;
    }

    /** Armazón con paneles; cuanto más gasto, más paneles rotos. La altura se fija la primera vez. */
    public static void dibujar(ServerPlayer j, ServerLevel nivel) {
        for (int i = 0; i < 2; i++) {
            BlockPos b = base(nivel, i);
            if (b == null) continue;
            int y = Progreso.ver(j, "unidad_y_" + i);
            if (y == 0) Progreso.poner(j, "unidad_y_" + i, y = b.getY());
            b = b.atY(y);
            int roto = desgaste(j, i);
            for (int x = -3; x <= 3; x++) {
                nivel.setBlockAndUpdate(b.offset(x, -1, 0), Blocks.SMOOTH_STONE.defaultBlockState());
                nivel.setBlockAndUpdate(b.offset(x, 8, 0), Blocks.IRON_BARS.defaultBlockState());
            }
            for (int h = 0; h < 8; h++) {
                nivel.setBlockAndUpdate(b.offset(-3, h, 0), Blocks.IRON_BLOCK.defaultBlockState());
                nivel.setBlockAndUpdate(b.offset(3, h, 0), Blocks.IRON_BLOCK.defaultBlockState());
                for (int x = -1; x <= 1; x++) {
                    int orden = Math.floorMod((h * 37 + x * 53 + i * 11) * 29, 100);
                    Block panel = h % 3 == 2 ? Blocks.GRAY_CONCRETE : COLOR[i];
                    nivel.setBlockAndUpdate(b.offset(x, h, 0), (orden < roto
                            ? orden < roto / 2 ? Blocks.CRACKED_STONE_BRICKS : Blocks.BLACK_CONCRETE : panel).defaultBlockState());
                }
            }
        }
    }

    /** Construye los puestos aunque estén lejos y dice dónde quedaron. */
    private static void ubicar(ServerPlayer j) {
        ServerLevel nivel = (ServerLevel) j.level();
        var centro = Sitio.centro(nivel);
        if (centro.isEmpty()) return;
        if (Obras.nivel(j) < 1) {
            j.displayClientMessage(Component.literal("§7Todavía no hay puestos: entregá una obra con /aldea entregar."), false);
            return;
        }
        for (int i = 0; i < 2; i++) nivel.getChunkAt(centro.get().offset(i == 0 ? -18 : 18, 0, 72));
        dibujar(j, nivel);
        for (int i = 0; i < 2; i++) {
            BlockPos b = base(nivel, i);
            if (b != null) j.displayClientMessage(Component.literal("§7Puesto de la " + NOMBRES[i] + ": X " + b.getX()
                    + ", Y " + Progreso.ver(j, "unidad_y_" + i) + ", Z " + b.getZ()), false);
        }
    }

    public static void ver(ServerPlayer j) {
        ubicar(j);
        for (int i = 0; i < 2; i++) {
            j.displayClientMessage(Component.literal("§6" + NOMBRES[i] + ": §f" + (100 - desgaste(j, i)) + "% operativa"), false);
        }
        j.displayClientMessage(Component.literal("§7/unidades reparar: 8 hierro y 4 redstone, en la aldea (+25% a la más dañada)."), false);
    }

    public static void reparar(ServerPlayer j) {
        ServerLevel nivel = (ServerLevel) j.level();
        int cual = desgaste(j, 0) >= desgaste(j, 1) ? 0 : 1;
        if (desgaste(j, cual) == 0) {
            j.displayClientMessage(Component.literal("§7Las dos están al cien."), false);
            return;
        }
        if (!j.isCreative()) {
            if (!Sitio.dentro(nivel, j.blockPosition()) || j.getInventory().countItem(Items.IRON_INGOT) < 8
                    || j.getInventory().countItem(Items.REDSTONE) < 4) {
                ver(j);
                return;
            }
            gastar(j, Items.IRON_INGOT, 8);
            gastar(j, Items.REDSTONE, 4);
        }
        Progreso.poner(j, "desgaste_" + cual, Math.max(0, desgaste(j, cual) - 25));
        j.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        nivel.playSound(null, j.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.7F, 1.0F);
        j.giveExperiencePoints(25);
        dibujar(j, nivel);
        ver(j);
    }

    private static void gastar(ServerPlayer j, net.minecraft.world.item.Item que, int n) {
        for (int s = 0; s < j.getInventory().getContainerSize() && n > 0; s++) {
            ItemStack p = j.getInventory().getItem(s);
            if (!p.is(que)) continue;
            int saca = Math.min(n, p.getCount());
            p.shrink(saca);
            n -= saca;
        }
    }

    private Unidades() { }
}
