package com.tercerimpacto.campo;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Pilares Anti-L activos en el mundo. */
public class CampoLData extends SavedData {
    private static final int RADIO_INICIAL = 8;
    private static final int RADIO_MAXIMO = 48;
    private static final int TICKS_POR_BLOQUE = 100; // crece 1 bloque cada 5 segundos

    public record Pilar(BlockPos pos, long colocado) {
        static final Codec<Pilar> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Pilar::pos),
                Codec.LONG.fieldOf("colocado").forGetter(Pilar::colocado)
        ).apply(i, Pilar::new));

        public double radio(long ahora) {
            return Math.min(RADIO_MAXIMO, RADIO_INICIAL + Math.max(0, ahora - colocado) / TICKS_POR_BLOQUE);
        }
    }

    private static final Codec<CampoLData> CODEC = Pilar.CODEC.listOf()
            .fieldOf("pilares").codec()
            .xmap(CampoLData::new, d -> d.pilares);

    private static final SavedDataType<CampoLData> TIPO =
            new SavedDataType<>("tercerimpacto_campo_l", CampoLData::new, CODEC);

    private final List<Pilar> pilares;

    public CampoLData() {
        this.pilares = new ArrayList<>();
    }

    private CampoLData(List<Pilar> guardados) {
        this.pilares = new ArrayList<>(guardados);
    }

    public static CampoLData de(ServerLevel nivel) {
        return nivel.getDataStorage().computeIfAbsent(TIPO);
    }

    public List<Pilar> lista() {
        return List.copyOf(pilares);
    }

    public void agregar(BlockPos pos, long ahora) {
        quitar(pos);
        pilares.add(new Pilar(pos.immutable(), ahora));
        setDirty();
    }

    public void quitar(BlockPos pos) {
        if (pilares.removeIf(p -> p.pos().equals(pos))) setDirty();
    }

    /** Pilares cableados sin corriente; no se guarda, al reabrir el mundo arrancan encendidos. */
    private final java.util.Set<BlockPos> apagados = new java.util.HashSet<>();

    public void apagar(BlockPos pos, boolean si) {
        if (si) apagados.add(pos.immutable());
        else apagados.remove(pos);
    }

    public boolean purificado(BlockPos pos, long ahora) {
        for (Pilar p : pilares) {
            if (apagados.contains(p.pos())) continue;
            double dx = p.pos().getX() - pos.getX();
            double dz = p.pos().getZ() - pos.getZ();
            double radio = p.radio(ahora);
            if (dx * dx + dz * dz <= radio * radio) return true;
        }
        return false;
    }
}
