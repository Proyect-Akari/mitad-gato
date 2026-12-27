package com.tercerimpacto.npc;

import static com.tercerimpacto.npc.Oficio.*;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.mundo.Nave;
import com.tercerimpacto.mundo.Sitio;

/** Mantiene poblados la aldea y la nave: un puesto, una persona. */
public class Poblacion extends SavedData {
    static final int EN_TIERRA = 13;
    private static final int REEMPLAZO = 12000;
    private static final long OCUPADO = -1;

    private record Puesto(Oficio oficio, int u, int h, int v) { }

    private static final int C = Nave.CUBIERTA;
    private static final int AIRE = 1000; // marca de "a bordo de la nave"
    private static final Puesto[] PUESTOS = {
            new Puesto(AGRICULTORA, -48, 0, 12), new Puesto(AGRICULTORA, -42, 0, 24), new Puesto(AGRICULTORA, 42, 0, 17),
            new Puesto(LENADOR, -48, 0, -14), new Puesto(MECANICO, -23, 0, -11), new Puesto(COCINERA, 22, 0, -12),
            new Puesto(MEDICA, -23, 0, 12), new Puesto(ALMACENERO, 23, 0, 11), new Puesto(PESCADOR, 49, 0, 22),
            new Puesto(SOLDADO, -56, 0, 0), new Puesto(SOLDADO, 56, 0, 0), new Puesto(SOLDADO, 0, 0, -46),
            new Puesto(SOLDADO, 0, 0, 46),
            // Tripulación, por cubierta; aparecen en los pasillos y entran a las salas.
            new Puesto(OPERADORA, 45, AIRE + 4 * C, -13), new Puesto(OPERADORA, 38, AIRE + 4 * C, 13),
            new Puesto(OPERADORA, -137, AIRE + 4 * C, -13), new Puesto(OPERADORA, -77, AIRE + 4 * C, 13),
            new Puesto(TECNICO, -215, AIRE, 12), new Puesto(TECNICO, -215, AIRE + C, -12),
            new Puesto(MECANICO, -15, AIRE, -13), new Puesto(MECANICO, 15, AIRE, 13),
            new Puesto(ALMACENERO, -105, AIRE + C, -13), new Puesto(COCINERA, -75, AIRE + 3 * C, -13),
            new Puesto(MEDICA, -105, AIRE + 2 * C, -13), new Puesto(AGRICULTORA, -15, AIRE + 2 * C, 13),
            new Puesto(SOLDADO, -120, AIRE + 3 * C, 13), new Puesto(SOLDADO, 0, AIRE + 4 * C, 13),
            new Puesto(SOLDADO, 175, AIRE + C, 12), new Puesto(SOLDADO, -30, AIRE + 5 * C, 26),
            new Puesto(MECANICO, 90, AIRE + C, 6), new Puesto(COCINERA, -35, AIRE + 3 * C, 13),
            new Puesto(MEDICA, -77, AIRE + 2 * C, 13), new Puesto(TECNICO, -160, AIRE + 2 * C, -13),
            new Puesto(SOLDADO, -300, AIRE + 3 * C, -12),
            new Puesto(SOLDADO, -200, AIRE + 3 * C, 12),
            new Puesto(SOLDADO, -80, AIRE + 4 * C, -12),
            new Puesto(SOLDADO, 60, AIRE + 4 * C, 12),
            new Puesto(SOLDADO, 200, AIRE + 4 * C, -12),
            new Puesto(SOLDADO, -250, AIRE + 2 * C, 12),
            new Puesto(SOLDADO, -60, AIRE + 2 * C, -12),
            new Puesto(SOLDADO, 120, AIRE + 2 * C, 12),
            new Puesto(SOLDADO, -150, AIRE + 0 * C, -12),
            new Puesto(SOLDADO, 100, AIRE + 0 * C, 12),
            new Puesto(SOLDADO, -20, AIRE + 1 * C, 12),
            new Puesto(SOLDADO, 220, AIRE + 1 * C, -12),
            new Puesto(TECNICO, -290, AIRE + 0 * C, 12),
            new Puesto(OPERADORA, 240, AIRE + 4 * C, 12),
            new Puesto(MEDICA, -40, AIRE + 2 * C, -12),
            new Puesto(COCINERA, -200, AIRE + 3 * C, -12),
            new Puesto(ALMACENERO, -100, AIRE + 1 * C, 12),
            new Puesto(MECANICO, 150, AIRE + 0 * C, -12),
            new Puesto(SOLDADO, 23, 0, 4),
            new Puesto(SOLDADO, -23, 0, -4),
            new Puesto(SOLDADO, -23, 0, 4),
            new Puesto(AGRICULTORA, -44, 0, 18),
            new Puesto(LENADOR, -44, 0, -18),
            new Puesto(PESCADOR, 46, 0, 26),
            new Puesto(COCINERA, 12, 0, -20),
            new Puesto(ALMACENERO, 30, 0, 22),
            new Puesto(SOLDADO, -335, AIRE + 0 * C, -11),
            new Puesto(SOLDADO, -265, AIRE + 0 * C, 11),
            new Puesto(SOLDADO, -195, AIRE + 0 * C, -11),
            new Puesto(SOLDADO, -125, AIRE + 0 * C, 11),
            new Puesto(SOLDADO, -55, AIRE + 0 * C, -11),
            new Puesto(SOLDADO, 15, AIRE + 0 * C, 11),
            new Puesto(SOLDADO, 85, AIRE + 0 * C, -11),
            new Puesto(SOLDADO, 155, AIRE + 0 * C, 11),
            new Puesto(SOLDADO, 225, AIRE + 0 * C, -11),
            new Puesto(SOLDADO, -324, AIRE + 1 * C, -11),
            new Puesto(SOLDADO, -254, AIRE + 1 * C, 11),
            new Puesto(SOLDADO, -184, AIRE + 1 * C, -11),
            new Puesto(SOLDADO, -114, AIRE + 1 * C, 11),
            new Puesto(SOLDADO, -44, AIRE + 1 * C, -11),
            new Puesto(SOLDADO, 26, AIRE + 1 * C, 11),
            new Puesto(SOLDADO, 96, AIRE + 1 * C, -11),
            new Puesto(SOLDADO, 166, AIRE + 1 * C, 11),
            new Puesto(SOLDADO, 236, AIRE + 1 * C, -11),
            new Puesto(SOLDADO, -313, AIRE + 2 * C, -11),
            new Puesto(SOLDADO, -243, AIRE + 2 * C, 11),
            new Puesto(SOLDADO, -173, AIRE + 2 * C, -11),
            new Puesto(SOLDADO, -103, AIRE + 2 * C, 11),
            new Puesto(SOLDADO, -33, AIRE + 2 * C, -11),
            new Puesto(SOLDADO, 37, AIRE + 2 * C, 11),
            new Puesto(SOLDADO, 107, AIRE + 2 * C, -11),
            new Puesto(SOLDADO, 177, AIRE + 2 * C, 11),
            new Puesto(SOLDADO, 247, AIRE + 2 * C, -11),
            new Puesto(SOLDADO, -302, AIRE + 3 * C, -11),
            new Puesto(SOLDADO, -232, AIRE + 3 * C, 11),
            new Puesto(SOLDADO, -162, AIRE + 3 * C, -11),
            new Puesto(SOLDADO, -92, AIRE + 3 * C, 11),
            new Puesto(SOLDADO, -22, AIRE + 3 * C, -11),
            new Puesto(SOLDADO, 48, AIRE + 3 * C, 11),
            new Puesto(SOLDADO, 118, AIRE + 3 * C, -11),
            new Puesto(SOLDADO, 188, AIRE + 3 * C, 11),
            new Puesto(SOLDADO, -291, AIRE + 4 * C, -11),
            new Puesto(SOLDADO, -221, AIRE + 4 * C, 11),
            new Puesto(SOLDADO, -151, AIRE + 4 * C, -11),
            new Puesto(SOLDADO, -81, AIRE + 4 * C, 11),
            new Puesto(SOLDADO, -11, AIRE + 4 * C, -11),
            new Puesto(SOLDADO, 59, AIRE + 4 * C, 11),
            new Puesto(SOLDADO, 129, AIRE + 4 * C, -11),
            new Puesto(SOLDADO, 199, AIRE + 4 * C, 11),
            new Puesto(TECNICO, -310, AIRE + 0 * C, 11),
            new Puesto(OPERADORA, -205, AIRE + 0 * C, -11),
            new Puesto(MECANICO, -100, AIRE + 0 * C, 11),
            new Puesto(MEDICA, 5, AIRE + 0 * C, -11),
            new Puesto(COCINERA, 110, AIRE + 0 * C, 11),
            new Puesto(ALMACENERO, 215, AIRE + 0 * C, -11),
            new Puesto(AGRICULTORA, -293, AIRE + 1 * C, 11),
            new Puesto(TECNICO, -188, AIRE + 1 * C, -11),
            new Puesto(OPERADORA, -83, AIRE + 1 * C, 11),
            new Puesto(MECANICO, 22, AIRE + 1 * C, -11),
            new Puesto(MEDICA, 127, AIRE + 1 * C, 11),
            new Puesto(COCINERA, 232, AIRE + 1 * C, -11),
            new Puesto(ALMACENERO, -276, AIRE + 2 * C, 11),
            new Puesto(AGRICULTORA, -171, AIRE + 2 * C, -11),
            new Puesto(TECNICO, -66, AIRE + 2 * C, 11),
            new Puesto(OPERADORA, 39, AIRE + 2 * C, -11),
            new Puesto(MECANICO, 144, AIRE + 2 * C, 11),
            new Puesto(MEDICA, -259, AIRE + 3 * C, 11),
            new Puesto(COCINERA, -154, AIRE + 3 * C, -11),
            new Puesto(ALMACENERO, -49, AIRE + 3 * C, 11),
            new Puesto(AGRICULTORA, 56, AIRE + 3 * C, -11),
            new Puesto(TECNICO, 161, AIRE + 3 * C, 11),
            new Puesto(OPERADORA, -242, AIRE + 4 * C, 11),
            new Puesto(MECANICO, -137, AIRE + 4 * C, -11),
            new Puesto(MEDICA, -32, AIRE + 4 * C, 11),
            new Puesto(COCINERA, 73, AIRE + 4 * C, -11),
            new Puesto(ALMACENERO, 178, AIRE + 4 * C, 11),
            new Puesto(SOLDADO, 33, 0, 12),
            new Puesto(SOLDADO, -33, 0, 12),
            new Puesto(SOLDADO, -33, 0, -12),
            new Puesto(SOLDADO, 10, 0, 24),
            new Puesto(AGRICULTORA, -10, 0, 30),
            new Puesto(MECANICO, 30, 0, -30),
            new Puesto(LENADOR, -30, 0, -30),
            new Puesto(COCINERA, 8, 0, 16),
    };

    private static final SavedDataType<Poblacion> TIPO = new SavedDataType<>("tercerimpacto_habitantes",
            Poblacion::new, Codec.unboundedMap(Codec.STRING, Codec.LONG).fieldOf("puestos").codec()
                    .xmap(Poblacion::new, p -> p.estado));

    /** Por puesto: ocupado, o el momento desde el que puede llegar un reemplazo. */
    private final Map<String, Long> estado;

    public Poblacion() {
        this.estado = new HashMap<>();
    }

    private Poblacion(Map<String, Long> guardado) {
        this.estado = new HashMap<>(guardado);
    }

    public static Poblacion de(MinecraftServer servidor) {
        return servidor.overworld().getDataStorage().computeIfAbsent(TIPO);
    }

    void libre(ServerLevel nivel, int puesto) {
        estado.put(Integer.toString(puesto), nivel.getGameTime() + REEMPLAZO);
        setDirty();
    }

    public static void tick(ServerTickEvent.Post evento) {
        ServerLevel nivel = evento.getServer().overworld();
        if (evento.getServer().getTickCount() % 100 != 0) return;
        var centro = Sitio.centro(nivel);
        if (centro.isEmpty()) return;
        BlockPos c = centro.get();
        Poblacion poblacion = de(evento.getServer());
        for (int i = 0; i < PUESTOS.length; i++) {
            long cuando = poblacion.estado.getOrDefault(Integer.toString(i), 0L);
            if (cuando == OCUPADO || cuando > nivel.getGameTime()) continue;
            Puesto p = PUESTOS[i];
            BlockPos pos = p.h() >= AIRE
                    ? new BlockPos(c.getX() + p.u(), Nave.ALTURA + p.h() - AIRE + 1, c.getZ() + p.v())
                    : c.offset(p.u(), 0, p.v());
            // Cerca de este puesto, no del centro: el arca mide casi mil bloques.
            if (nivel.players().stream().noneMatch(j -> Math.abs(j.getX() - pos.getX()) < 96
                    && Math.abs(j.getZ() - pos.getZ()) < 96) || !nivel.isPositionEntityTicking(pos)) continue;
            Habitante h = Contenido.HABITANTE.get().create(nivel, EntitySpawnReason.EVENT);
            if (h == null) continue;
            h.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, nivel.getRandom().nextFloat() * 360, 0);
            h.asignar(p.oficio(), pos, i);
            nivel.addFreshEntity(h);
            poblacion.estado.put(Integer.toString(i), OCUPADO);
            poblacion.setDirty();
        }
    }

    /** La aldea y la nave son zona segura: no aparecen monstruos solos. */
    public static void sinMonstruos(FinalizeSpawnEvent evento) {
        if (evento.getSpawnType() == EntitySpawnReason.NATURAL
                && evento.getEntity().getType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER
                && Sitio.dentro(evento.getLevel().getLevel(), evento.getEntity().blockPosition())) {
            evento.setSpawnCancelled(true);
        }
    }
}
