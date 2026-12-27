package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import com.tercerimpacto.progreso.Progreso;

/** La vida vuelve a medida que la aldea crece: peces, conejos, abejas, pájaros y un gato. */
public final class Fauna {
    public static void tick(ServerPlayer j) {
        if (j.isSpectator() || j.tickCount % 600 != 0 || Progreso.aBordo(j)) return;
        ServerLevel nivel = (ServerLevel) j.level();
        int etapa = Obras.nivel(j) + Math.min(3, Progreso.ver(j, "con_total") / 3);
        if (etapa == 0 || !Sitio.dentro(nivel, j.blockPosition())) return;
        if (nivel.getEntitiesOfClass(Animal.class, j.getBoundingBox().inflate(48)).size()
                + nivel.getEntitiesOfClass(AbstractFish.class, j.getBoundingBox().inflate(48)).size() >= 4 + etapa * 2) return;
        var azar = j.getRandom();
        EntityType<?>[] tipos = {EntityType.RABBIT, EntityType.COD, EntityType.BEE, EntityType.SALMON,
                EntityType.PARROT, EntityType.CHICKEN, EntityType.FROG, EntityType.CAT};
        EntityType<?> tipo = tipos[azar.nextInt(Math.min(tipos.length, 2 + etapa))];
        boolean pez = tipo == EntityType.COD || tipo == EntityType.SALMON;
        for (int i = 0; i < 12; i++) {
            int x = j.getBlockX() + azar.nextInt(40) - 20, z = j.getBlockZ() + azar.nextInt(40) - 20;
            BlockPos p = new BlockPos(x, nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            boolean agua = nivel.getBlockState(p.below()).is(Blocks.WATER);
            if (agua != pez) continue;
            tipo.spawn(nivel, pez ? p.below() : p, EntitySpawnReason.EVENT);
            if (Progreso.ver(j, "fauna_vista") == 0) {
                Progreso.poner(j, "fauna_vista", 1);
                j.displayClientMessage(Component.literal("§aAlgo se mueve entre las plantas. Está volviendo la vida."), false);
            }
            return;
        }
    }

    private Fauna() { }
}
