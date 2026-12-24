package com.tercerimpacto.npc;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.tercerimpacto.Contenido;

/** Cada personaje es único: aquí se guarda quién es, su memoria y cuándo vuelve. */
public class Registro extends SavedData {
    private static final int ESPERA_REVIVIR = 6000; // 5 minutos

    public static final class Ficha {
        static final Codec<Ficha> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.STRING_CODEC.optionalFieldOf("uuid").forGetter(f -> Optional.ofNullable(f.uuid)),
                Codec.LONG.fieldOf("vuelve").forGetter(f -> f.vuelve),
                Codec.STRING.fieldOf("modo").forGetter(f -> f.modo.name()),
                UUIDUtil.STRING_CODEC.optionalFieldOf("duenia").forGetter(f -> Optional.ofNullable(f.duenia)),
                BlockPos.CODEC.optionalFieldOf("casa").forGetter(f -> Optional.ofNullable(f.casa)),
                Codec.unboundedMap(UUIDUtil.STRING_CODEC, Relacion.CODEC).fieldOf("memoria").forGetter(f -> f.memoria)
        ).apply(i, (uuid, vuelve, modo, duenia, casa, memoria) -> {
            Ficha f = new Ficha();
            f.uuid = uuid.orElse(null);
            f.vuelve = vuelve;
            f.modo = Modo.valueOf(modo);
            f.duenia = duenia.orElse(null);
            f.casa = casa.orElse(null);
            f.memoria.putAll(memoria);
            return f;
        }));

        public UUID uuid;
        /** Momento del mundo en que revive; 0 si está viva. */
        public long vuelve;
        public Modo modo = Modo.LIBRE;
        public UUID duenia;
        public BlockPos casa;
        public final Map<UUID, Relacion> memoria = new HashMap<>();
    }

    public enum Modo { LIBRE, SEGUIR, QUIETO }

    private static final Codec<Registro> CODEC = Codec.unboundedMap(Codec.STRING, Ficha.CODEC)
            .fieldOf("fichas").codec()
            .xmap(Registro::new, r -> r.fichas);
    private static final SavedDataType<Registro> TIPO =
            new SavedDataType<>("tercerimpacto_personajes", Registro::new, CODEC);

    private final Map<String, Ficha> fichas;

    public Registro() {
        this.fichas = new HashMap<>();
    }

    private Registro(Map<String, Ficha> guardadas) {
        this.fichas = new HashMap<>(guardadas);
    }

    public static Registro de(MinecraftServer servidor) {
        return servidor.overworld().getDataStorage().computeIfAbsent(TIPO);
    }

    public Ficha ficha(Rol rol) {
        return fichas.computeIfAbsent(rol.id, k -> new Ficha());
    }

    public static Personaje buscar(MinecraftServer servidor, UUID uuid) {
        if (uuid == null) return null;
        for (ServerLevel nivel : servidor.getAllLevels()) {
            Entity e = nivel.getEntity(uuid);
            if (e instanceof Personaje p && p.isAlive()) return p;
        }
        return null;
    }

    /** Trae al personaje junto a un punto; si no está cargado, lo vuelve a crear. */
    public static Personaje traer(ServerLevel nivel, Rol rol, BlockPos destino) {
        Registro r = de(nivel.getServer());
        Ficha f = r.ficha(rol);
        Personaje p = buscar(nivel.getServer(), f.uuid);
        if (p != null && p.level() == nivel) {
            p.getNavigation().stop();
            p.teleportTo(destino.getX() + 0.5, destino.getY(), destino.getZ() + 0.5);
            return p;
        }
        if (p != null) p.discard();
        f.uuid = null;
        p = Contenido.PERSONAJES.get(rol).get().spawn(nivel, destino, EntitySpawnReason.EVENT);
        if (p != null) {
            f.uuid = p.getUUID();
            f.vuelve = 0;
            r.setDirty();
        }
        return p;
    }

    public void murio(ServerLevel nivel, Rol rol) {
        Ficha f = ficha(rol);
        f.uuid = null;
        f.vuelve = nivel.getGameTime() + ESPERA_REVIVIR;
        setDirty();
        nivel.getServer().getPlayerList().broadcastSystemMessage(Component.literal(
                rol.nombre + " cayó. WILLE la recupera: volverá en 5 minutos."), false);
    }

    /** La primera vez, cada personaje aparece al lado de su cama en cuanto la aldea está cargada. */
    private static void estrenar(ServerLevel nivel, Rol rol) {
        var centro = com.tercerimpacto.mundo.Sitio.centro(nivel);
        if (centro.isEmpty()) return;
        var c = switch (rol) {
            case RITSUKO -> com.tercerimpacto.mundo.Lugares.RITSUKO;
            case MISATO -> com.tercerimpacto.mundo.Lugares.MISATO;
            case ASUKA -> com.tercerimpacto.mundo.Lugares.ASUKA;
            case MARI -> com.tercerimpacto.mundo.Lugares.MARI;
            default -> com.tercerimpacto.mundo.Lugares.GUARDIA;
        };
        // Un paso hacia el centro de la habitación.
        int lado = rol == Rol.RITSUKO || rol == Rol.MISATO || rol == Rol.GUARDIA ? 1 : 0;
        BlockPos pos = centro.get().offset(c.u() + lado, 0, lado == 1 ? c.v() : c.v() + 2);
        if (nivel.isPositionEntityTicking(pos)) traer(nivel, rol, pos);
    }

    public static void tick(ServerTickEvent.Post evento) {
        MinecraftServer servidor = evento.getServer();
        if (servidor.getTickCount() % 40 != 0) return;
        Registro r = de(servidor);
        long ahora = servidor.overworld().getGameTime();
        for (Rol rol : Rol.values()) {
            Ficha f = r.ficha(rol);
            if (f.uuid == null && f.vuelve == 0 && f.casa == null) {
                estrenar(servidor.overworld(), rol);
                continue;
            }
            ServerPlayer duenia = f.duenia == null ? null : servidor.getPlayerList().getPlayer(f.duenia);
            if (f.vuelve > 0) {
                if (ahora < f.vuelve) continue;
                ServerLevel nivel = servidor.overworld();
                BlockPos donde = null;
                if (f.modo == Modo.SEGUIR && duenia != null) {
                    nivel = (ServerLevel) duenia.level();
                    donde = duenia.blockPosition();
                } else if (f.casa != null && nivel.isLoaded(f.casa)) {
                    donde = f.casa;
                }
                if (donde != null && traer(nivel, rol, donde) != null) {
                    servidor.getPlayerList().broadcastSystemMessage(
                            Component.literal(rol.nombre + " vuelve a estar en pie."), false);
                }
                continue;
            }
            // Quien te sigue nunca se queda atrás.
            if (f.modo == Modo.SEGUIR && duenia != null && !duenia.isSpectator() && duenia.onGround()) {
                Personaje p = buscar(servidor, f.uuid);
                if (p == null || p.level() != duenia.level() || p.distanceToSqr(duenia) > 576) {
                    traer((ServerLevel) duenia.level(), rol, duenia.blockPosition());
                }
            }
        }
    }
}
