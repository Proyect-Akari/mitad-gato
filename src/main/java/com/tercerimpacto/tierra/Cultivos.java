package com.tercerimpacto.tierra;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.campo.CampoLData;

/** Con Campo L nada crece: hace falta un Pilar Anti-L, o estar bajo tierra. */
public final class Cultivos {
    private static final TagKey<Biome> CONTAMINADO =
            TagKey.create(Registries.BIOME, TercerImpacto.id("contaminado"));

    public static boolean sano(ServerLevel nivel, BlockPos pos) {
        return !nivel.getBiome(pos).is(CONTAMINADO) || pos.getY() < 60
                || CampoLData.de(nivel).purificado(pos, nivel.getGameTime());
    }

    public static void crecer(CropGrowEvent.Pre evento) {
        if (evento.getLevel() instanceof ServerLevel nivel && !sano(nivel, evento.getPos())) {
            evento.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
        }
    }

    private Cultivos() { }
}
