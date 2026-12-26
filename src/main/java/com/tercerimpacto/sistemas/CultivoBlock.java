package com.tercerimpacto.sistemas;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import com.tercerimpacto.Contenido;

/** Solo prende en bandeja y necesita una lámpara ultravioleta cerca. */
public class CultivoBlock extends CropBlock {
    private final java.util.function.Supplier<? extends ItemLike> semilla;
    private final int lentitud;

    public CultivoBlock(Properties propiedades, java.util.function.Supplier<? extends ItemLike> semilla, int lentitud) {
        super(propiedades);
        this.semilla = semilla;
        this.lentitud = lentitud;
    }

    @Override
    protected boolean mayPlaceOn(BlockState estado, BlockGetter nivel, BlockPos pos) {
        return estado.is(Sistemas.BANDEJA.get());
    }

    @Override
    protected boolean canSurvive(BlockState estado, LevelReader nivel, BlockPos pos) {
        return mayPlaceOn(nivel.getBlockState(pos.below()), nivel, pos.below());
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return semilla.get();
    }

    private static boolean conLuzUv(ServerLevel nivel, BlockPos pos) {
        return BlockPos.betweenClosedStream(pos.offset(-4, 0, -4), pos.offset(4, 4, 4))
                .anyMatch(p -> nivel.getBlockState(p).is(Contenido.LAMPARA_UV.get()));
    }

    @Override
    protected void randomTick(BlockState estado, ServerLevel nivel, BlockPos pos, RandomSource azar) {
        if (getAge(estado) < getMaxAge() && conLuzUv(nivel, pos) && azar.nextInt(lentitud) == 0) {
            nivel.setBlock(pos, getStateForAge(getAge(estado) + 1), 2);
        }
    }
}
