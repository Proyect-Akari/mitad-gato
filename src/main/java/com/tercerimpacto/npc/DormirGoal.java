package com.tercerimpacto.npc;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.BedBlock;

import com.tercerimpacto.mundo.Lugares;
import com.tercerimpacto.mundo.Sitio;

/** De noche camina hasta su cama y se acuesta; se levanta si amanece o pasa algo. */
public class DormirGoal extends Goal {
    private final PathfinderMob npc;
    private final Supplier<BlockPos> cama;
    private final BooleanSupplier puede;
    private int caminando;

    public DormirGoal(PathfinderMob npc, Supplier<BlockPos> cama, BooleanSupplier puede) {
        this.npc = npc;
        this.cama = cama;
        this.puede = puede;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    /** Posición de la cabecera de una cama de la aldea en este mundo, o null. */
    static BlockPos cabecera(PathfinderMob npc, Lugares.Cama c) {
        if (!(npc.level() instanceof net.minecraft.server.level.ServerLevel nivel)) return null;
        return Sitio.centro(nivel).map(p -> p.offset(c.u(), 0, c.cabeceraV())).orElse(null);
    }

    @Override
    public boolean canUse() {
        if (!puede.getAsBoolean()) return false;
        BlockPos p = cama.get();
        // Solo camas cercanas, cargadas y libres.
        return p != null && p.closerThan(npc.blockPosition(), 140) && npc.level().isLoaded(p)
                && npc.level().getBlockState(p).getBlock() instanceof BedBlock
                && !npc.level().getBlockState(p).getValue(BedBlock.OCCUPIED);
    }

    @Override
    public boolean canContinueToUse() {
        BlockPos p = cama.get();
        return p != null && puede.getAsBoolean() && npc.level().getBlockState(p).getBlock() instanceof BedBlock;
    }

    @Override
    public void start() {
        caminando = 0;
    }

    @Override
    public void stop() {
        if (npc.isSleeping()) npc.stopSleeping();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (npc.isSleeping()) return;
        BlockPos p = cama.get();
        if (p == null) return;
        double dx = p.getX() + 0.5 - npc.getX(), dz = p.getZ() + 0.5 - npc.getZ();
        if (dx * dx + dz * dz < 6 && Math.abs(p.getY() - npc.getY()) < 2) {
            npc.getNavigation().stop();
            npc.startSleeping(p);
            return;
        }
        if (caminando % 20 == 0) npc.getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.85);
        // Si no encuentra el camino y nadie mira, aparece acostado.
        if (++caminando > 700 && npc.level().getNearestPlayer(npc, 24) == null) npc.startSleeping(p);
    }
}
