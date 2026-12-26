package com.tercerimpacto.sistemas;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;

import com.tercerimpacto.equipo.Ruido;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.progreso.TerminalPayload;

/** Compuerta con teclado de seis dígitos. La primera clave que se marca queda grabada. */
public class PuertaBlindadaBlock extends DoorBlock {
    public PuertaBlindadaBlock(Properties propiedades) {
        super(BlockSetType.IRON, propiedades);
    }

    public static class Claves extends SavedData {
        private static final Codec<Claves> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT)
                .fieldOf("claves").codec().xmap(Claves::new, c -> c.claves);
        private static final SavedDataType<Claves> TIPO =
                new SavedDataType<>("tercerimpacto_claves", Claves::new, CODEC);
        private final Map<String, Integer> claves;

        public Claves() {
            this.claves = new HashMap<>();
        }

        private Claves(Map<String, Integer> guardadas) {
            this.claves = new HashMap<>(guardadas);
        }
    }

    private static BlockPos abajo(BlockState estado, BlockPos pos) {
        return estado.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player jugadora, BlockHitResult golpe) {
        if (jugadora instanceof ServerPlayer j) {
            PacketDistributor.sendToPlayer(j, new TerminalPayload("juego_teclado",
                    Long.toString(abajo(estado, pos).asLong()), List.of(), List.of(), List.of()));
        }
        return InteractionResult.SUCCESS;
    }

    /** Llega la clave marcada en el cliente; solo vale estando junto a la puerta. */
    public static void marcar(ServerPlayer j, String donde, int clave) {
        BlockPos pos;
        try {
            pos = BlockPos.of(Long.parseLong(donde));
        } catch (NumberFormatException e) {
            return;
        }
        ServerLevel nivel = (ServerLevel) j.level();
        if (!pos.closerToCenterThan(j.position(), 6) || clave < 0 || clave > 999999) return;
        BlockState estado = nivel.getBlockState(pos);
        if (!(estado.getBlock() instanceof PuertaBlindadaBlock puerta)) return;
        Claves datos = nivel.getDataStorage().computeIfAbsent(Claves.TIPO);
        Integer grabada = datos.claves.get(donde);
        if (grabada == null) {
            datos.claves.put(donde, clave);
            datos.setDirty();
            j.displayClientMessage(Component.literal("Clave grabada. No la olvides."), true);
        } else if (grabada != clave) {
            nivel.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0F, 0.6F);
            Progreso.sumar(j, "fallos_clave", 1);
            boolean alarma = Progreso.ver(j, "fallos_clave") % 3 == 0;
            j.displayClientMessage(Component.literal(alarma ? "§cAlarma de sabotaje. Viene una patrulla." : "Clave incorrecta."), true);
            if (alarma) {
                Progreso.sumar(j, "brechas", 1);
                Ruido.emitir(nivel, j, 32);
            }
            return;
        }
        puerta.setOpen(j, nivel, estado, pos, true);
        nivel.scheduleTick(pos, puerta, 80);
    }

    @Override
    protected void tick(BlockState estado, ServerLevel nivel, BlockPos pos, RandomSource azar) {
        if (estado.getValue(OPEN)) setOpen(null, nivel, estado, pos, false);
    }
}
