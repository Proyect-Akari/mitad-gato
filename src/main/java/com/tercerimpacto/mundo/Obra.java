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
    /** La misma obra desplazada a lo largo de la eslora. */
    Obra mover(int du) {
        return new Obra(l, c.offset(du, 0, 0), minX, minZ);
    }

    /** ¿Toca este chunk el tramo u0..u1? */
    boolean toca(int u0, int u1) {
        return c.getX() + u1 >= minX && c.getX() + u0 < minX + 16;
    }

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

    /** Cama de verdad: pie en (u,h,v) y cabecera un bloque hacia {@code haciaCabeza}. */
    void cama(int u, int h, int v, Block cama, Direction haciaCabeza) {
        BlockState e = cama.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, haciaCabeza);
        poner(u, h, v, e.setValue(net.minecraft.world.level.block.BedBlock.PART,
                net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        poner(u + haciaCabeza.getStepX(), h, v + haciaCabeza.getStepZ(), e.setValue(
                net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
    }

    void mueble(int u, int h, int v, com.tercerimpacto.mueble.Mueble m, Direction mira) {
        poner(u, h, v, com.tercerimpacto.mueble.Muebles.BLOQUES.get(m).get().defaultBlockState()
                .setValue(com.tercerimpacto.mueble.MuebleBlock.FACING, mira));
    }

    /** Cartel de pared con texto; mira = hacia dónde se lee. */
    void cartel(int u, int h, int v, Direction mira, String arriba, String abajo) {
        int x = c.getX() + u, z = c.getZ() + v;
        if (x < minX || x >= minX + 16 || z < minZ || z >= minZ + 16) return;
        BlockPos p = new BlockPos(x, c.getY() + h, z);
        l.poner(x, p.getY(), z, Blocks.DARK_OAK_WALL_SIGN.defaultBlockState()
                .setValue(net.minecraft.world.level.block.WallSignBlock.FACING, mira));
        var entidad = l.nivel().getBlockEntity(p);
        if (entidad == null) return;
        var texto = new net.minecraft.nbt.CompoundTag();
        var lineas = new net.minecraft.nbt.ListTag();
        for (String linea : new String[] {"", arriba, abajo, ""}) lineas.add(net.minecraft.nbt.StringTag.valueOf(linea));
        texto.put("messages", lineas);
        texto.putString("color", "orange");
        texto.putBoolean("has_glowing_text", true);
        var etiqueta = new net.minecraft.nbt.CompoundTag();
        etiqueta.put("front_text", texto);
        entidad.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, l.nivel().registryAccess(), etiqueta));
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
