package com.tercerimpacto.sistemas;

import java.util.ArrayList;
import java.util.List;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Qué tiene cada tanque de lavado. */
public class LavadoData extends SavedData {
    public record Tanque(BlockPos pos, int carbon, boolean agua, String entrada, int cantidad, long listo) {
        static final Codec<Tanque> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Tanque::pos),
                Codec.INT.fieldOf("carbon").forGetter(Tanque::carbon),
                Codec.BOOL.fieldOf("agua").forGetter(Tanque::agua),
                Codec.STRING.fieldOf("entrada").forGetter(Tanque::entrada),
                Codec.INT.fieldOf("cantidad").forGetter(Tanque::cantidad),
                Codec.LONG.fieldOf("listo").forGetter(Tanque::listo)
        ).apply(i, Tanque::new));
    }

    private static final Codec<LavadoData> CODEC = Tanque.CODEC.listOf().fieldOf("tanques").codec()
            .xmap(LavadoData::new, d -> d.tanques);
    private static final SavedDataType<LavadoData> TIPO =
            new SavedDataType<>("tercerimpacto_lavado", LavadoData::new, CODEC);

    private final List<Tanque> tanques;

    public LavadoData() {
        this.tanques = new ArrayList<>();
    }

    private LavadoData(List<Tanque> guardados) {
        this.tanques = new ArrayList<>(guardados);
    }

    public static LavadoData de(ServerLevel nivel) {
        return nivel.getDataStorage().computeIfAbsent(TIPO);
    }

    public Tanque ver(BlockPos pos) {
        for (Tanque t : tanques) {
            if (t.pos().equals(pos)) return t;
        }
        return new Tanque(pos.immutable(), 0, false, "", 0, 0);
    }

    public void poner(Tanque t) {
        tanques.removeIf(x -> x.pos().equals(t.pos()));
        tanques.add(t);
        setDirty();
    }
}
