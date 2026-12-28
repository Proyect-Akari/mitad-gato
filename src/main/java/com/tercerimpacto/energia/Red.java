package com.tercerimpacto.energia;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import com.tercerimpacto.Contenido;

/** La corriente viaja del generador por cables y relés cerrados hasta los focos. */
public final class Red {
    private static final int ALCANCE = 128;

    /** Enciende o apaga todos los focos conectados. Devuelve cuántos alcanzó. */
    public static int repartir(ServerLevel nivel, BlockPos origen, boolean con) {
        return repartir(nivel, origen, con, new java.util.ArrayList<>());
    }

    static int repartir(ServerLevel nivel, BlockPos origen, boolean con, java.util.List<BlockPos> baterias) {
        Set<BlockPos> vistos = new HashSet<>();
        ArrayDeque<BlockPos> cola = new ArrayDeque<>();
        cola.add(origen);
        vistos.add(origen);
        int focos = 0;
        while (!cola.isEmpty() && vistos.size() < ALCANCE) {
            BlockPos p = cola.poll();
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (vistos.contains(q) || !nivel.isLoaded(q)) continue;
                BlockState e = nivel.getBlockState(q);
                if (e.is(Contenido.PILAR_ANTI_L.get())) {
                    // Un pilar cableado depende de la línea.
                    vistos.add(q);
                    com.tercerimpacto.campo.CampoLData.de(nivel).apagar(q, !con);
                } else if (e.is(Energia.BATERIA.get())) {
                    vistos.add(q);
                    baterias.add(q);
                    cola.add(q);
                } else if (e.getBlock() instanceof FocoBlock) {
                    vistos.add(q);
                    focos++;
                    if (e.getValue(BlockStateProperties.LIT) != con) {
                        nivel.setBlockAndUpdate(q, e.setValue(BlockStateProperties.LIT, con));
                        if (!con) nivel.playSound(null, q, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.4F);
                    }
                    cola.add(q);
                } else if (e.is(Contenido.CABLE.get()) || e.is(Energia.RELE.get()) && !e.getValue(BlockStateProperties.OPEN)) {
                    vistos.add(q);
                    cola.add(q);
                }
            }
        }
        return focos;
    }

    private Red() { }
}
