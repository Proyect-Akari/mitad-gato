package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

import com.tercerimpacto.TercerImpacto;

/** Dibuja una construcción en coordenadas propias, recortada al chunk que se genera. */
record Obra(Lienzo l, BlockPos c, int minX, int minZ) {
    void poner(int u, int h, int v, BlockState estado) {
        int x = c.getX() + u, z = c.getZ() + v;
        if (x >= minX && x < minX + 16 && z >= minZ && z < minZ + 16) l.poner(x, c.getY() + h, z, estado);
    }

    void caja(int u0, int h0, int v0, int u1, int h1, int v1, BlockState estado) {
        int ua = Math.max(u0, minX - c.getX()), ub = Math.min(u1, minX + 15 - c.getX());
        int va = Math.max(v0, minZ - c.getZ()), vb = Math.min(v1, minZ + 15 - c.getZ());
        for (int u = ua; u <= ub; u++) {
            for (int v = va; v <= vb; v++) {
                for (int h = h0; h <= h1; h++) l.poner(c.getX() + u, c.getY() + h, c.getZ() + v, estado);
            }
        }
    }

    void caja(int u0, int h0, int v0, int u1, int h1, int v1, Block bloque) {
        caja(u0, h0, v0, u1, h1, v1, bloque.defaultBlockState());
    }

    void poner(int u, int h, int v, Block bloque) {
        poner(u, h, v, bloque.defaultBlockState());
    }

    void cofre(int u, int h, int v, String tabla, Direction mira) {
        int x = c.getX() + u, z = c.getZ() + v;
        if (x < minX || x >= minX + 16 || z < minZ || z >= minZ + 16) return;
        l.poner(x, c.getY() + h, z, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, mira));
        ResourceKey<LootTable> clave = ResourceKey.create(Registries.LOOT_TABLE, TercerImpacto.id("chests/" + tabla));
        RandomizableContainer.setBlockEntityLootTable(l.nivel(), l.nivel().getRandom(),
                new BlockPos(x, c.getY() + h, z), clave);
    }
}
