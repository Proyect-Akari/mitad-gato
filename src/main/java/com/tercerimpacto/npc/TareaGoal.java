package com.tercerimpacto.npc;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Ciclo de trabajo: ir a buscar material, sacarlo, llevarlo al taller, fabricar y descansar. */
public class TareaGoal extends Goal {
    private final PathfinderMob npc;
    private final Supplier<Oficio> oficio;
    private final Supplier<BlockPos> base;
    private final BooleanSupplier puede;

    private BlockPos destino;
    private boolean fabricando;
    private int caminando;
    private int trabajando;
    private int pausa;
    private ItemStack anterior = ItemStack.EMPTY;

    public TareaGoal(PathfinderMob npc, Supplier<Oficio> oficio, Supplier<BlockPos> base, BooleanSupplier puede) {
        this.npc = npc;
        this.oficio = oficio;
        this.base = base;
        this.puede = puede;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        pausa = 40 + npc.getRandom().nextInt(80);
    }

    @Override
    public boolean canUse() {
        if (!puede.getAsBoolean() || base.get() == null || --pausa > 0) return false;
        destino = buscar(oficio.get().recursos.get());
        pausa = 100;
        return destino != null;
    }

    @Override
    public boolean canContinueToUse() {
        return destino != null && puede.getAsBoolean();
    }

    @Override
    public void start() {
        fabricando = false;
        anterior = npc.getItemBySlot(EquipmentSlot.MAINHAND).copy();
        mano(new ItemStack(oficio.get().herramienta));
        caminar();
    }

    @Override
    public void stop() {
        destino = null;
        mano(anterior);
        npc.getNavigation().stop();
        pausa = 60 + npc.getRandom().nextInt(200);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private void mano(ItemStack item) {
        npc.setItemSlot(EquipmentSlot.MAINHAND, item);
    }

    private void caminar() {
        caminando = 0;
        trabajando = 0;
        npc.getNavigation().moveTo(destino.getX() + 0.5, destino.getY(), destino.getZ() + 0.5, 1, 0.85);
    }

    @Override
    public void tick() {
        // El juego puede llamar a tick una vez más después de terminar la tarea.
        if (destino == null) return;
        npc.getLookControl().setLookAt(destino.getX() + 0.5, destino.getY() + 0.5, destino.getZ() + 0.5);
        if (trabajando == 0) {
            boolean cerca = npc.blockPosition().distSqr(destino) <= 6;
            // Si no logra llegar, trabaja donde haya quedado: nunca se traba.
            if (!cerca && ++caminando < 200) {
                if (caminando % 40 == 0) npc.getNavigation().moveTo(destino.getX() + 0.5, destino.getY(), destino.getZ() + 0.5, 1, 0.85);
                return;
            }
            npc.getNavigation().stop();
            trabajando = 80 + npc.getRandom().nextInt(80);
            return;
        }
        if (trabajando % 12 == 0 && npc.level() instanceof ServerLevel nivel) golpe(nivel);
        if (--trabajando > 0) return;
        if (!fabricando) {
            cosechar();
            fabricando = true;
            mano(new ItemStack(oficio.get().producto));
            destino = buscar(oficio.get().talleres.get());
            if (destino != null) caminar();
        } else {
            destino = null;
        }
    }

    private void golpe(ServerLevel nivel) {
        npc.swing(InteractionHand.MAIN_HAND);
        BlockState estado = nivel.getBlockState(destino);
        if (estado.isAir()) return;
        if (estado.getFluidState().isEmpty()) {
            nivel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, estado),
                    destino.getX() + 0.5, destino.getY() + 0.8, destino.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.01);
            var sonido = estado.getSoundType(nivel, destino, npc);
            nivel.playSound(null, destino, sonido.getHitSound(), SoundSource.NEUTRAL, 0.4F, sonido.getPitch());
        } else {
            nivel.sendParticles(ParticleTypes.SPLASH, destino.getX() + 0.5, destino.getY() + 1, destino.getZ() + 0.5,
                    6, 0.2, 0, 0.2, 0);
        }
    }

    /** Las agricultoras cosechan de verdad y vuelven a sembrar. */
    private void cosechar() {
        BlockState estado = npc.level().getBlockState(destino);
        if (estado.getBlock() instanceof CropBlock cultivo && cultivo.isMaxAge(estado)) {
            npc.level().setBlock(destino, cultivo.getStateForAge(1), 2);
        }
    }

    private BlockPos buscar(List<Block> bloques) {
        BlockPos centro = base.get();
        List<BlockPos> hallados = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(centro.offset(-14, -2, -14), centro.offset(14, 2, 14))) {
            if (bloques.contains(npc.level().getBlockState(p).getBlock())) hallados.add(p.immutable());
        }
        return hallados.isEmpty() ? null : hallados.get(npc.getRandom().nextInt(hallados.size()));
    }
}
