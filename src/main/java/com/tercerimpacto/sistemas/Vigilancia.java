package com.tercerimpacto.sistemas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import com.tercerimpacto.Contenido;
import com.tercerimpacto.dialogo.Esperas;
import com.tercerimpacto.equipo.ArmaItem;
import com.tercerimpacto.equipo.Equipo;
import com.tercerimpacto.equipo.Ruido;
import com.tercerimpacto.progreso.Progreso;

/** Las cámaras registran en silencio; a la tercera brecha mandan una patrulla. */
public final class Vigilancia {
    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.tickCount % 20 != 0 || j.isSpectator() || j.isCreative()) return;
        ServerLevel nivel = (ServerLevel) j.level();
        Capitulos.tick(j);
        if (!sospechosa(j)) return;
        BlockPos centro = j.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(centro.offset(-12, -2, -12), centro.offset(12, 5, 12))) {
            var estado = nivel.getBlockState(p);
            if (!estado.is(Sistemas.CAMARA.get()) || !ve(nivel, j, p, estado.getValue(CamaraBlock.MIRA).getUnitVec3())) continue;
            nivel.sendParticles(ParticleTypes.RAID_OMEN, p.getX() + 0.5, p.getY() + 0.8, p.getZ() + 0.5, 3, 0.1, 0.1, 0.1, 0);
            if (!Esperas.usar(j, "camara", 200)) return;
            Progreso.sumar(j, "brechas", 1);
            boolean patrulla = Progreso.ver(j, "brechas") % 3 == 0;
            j.displayClientMessage(Component.literal(patrulla ? "§cBrecha registrada. Patrulla en camino."
                    : "§c● La cámara parpadea en rojo. Brecha registrada."), true);
            if (patrulla) Ruido.emitir(nivel, j, 32);
            return;
        }
    }

    /** Arma a la vista o credencial robada sin autorización propia. */
    private static boolean sospechosa(ServerPlayer j) {
        ItemStack mano = j.getMainHandItem();
        if (mano.getItem() instanceof ArmaItem || mano.is(Equipo.LANZA.get())) return true;
        return j.getInventory().contains(s -> s.is(Equipo.PLACA_GUARDIA.get()))
                && !j.getInventory().contains(s -> s.is(Contenido.PLACA_BIOMETRICA.get()));
    }

    private static boolean ve(ServerLevel nivel, ServerPlayer j, BlockPos camara, Vec3 mira) {
        Vec3 lente = Vec3.atCenterOf(camara).add(mira.scale(0.6));
        Vec3 hacia = j.getEyePosition().subtract(lente);
        if (hacia.length() > 12 || hacia.multiply(1, 0, 1).normalize().dot(mira) < 0.6) return false;
        return nivel.clip(new ClipContext(lente, j.getEyePosition(), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, j))
                .getType() == HitResult.Type.MISS;
    }

    private Vigilancia() { }
}
