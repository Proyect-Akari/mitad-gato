package com.tercerimpacto.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Datos;
import com.tercerimpacto.cordura.Figura;

/** Susurros, la figura y la sal roja. Todo es local: no cambia el mundo real. */
public final class Alucinaciones {
    private record Parche(BlockPos pos, BlockState original) { }

    private static final List<Parche> PARCHES = new ArrayList<>();
    private static ClientLevel mundo;
    private static Figura figura;
    private static int vidaFigura;
    private static int vidaParches;

    public static void tick(ClientTickEvent.Post evento) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer yo = mc.player;
        if (yo == null || mc.level == null || mc.isPaused()) return;
        if (mundo != mc.level) {
            mundo = mc.level;
            figura = null;
            PARCHES.clear();
        }

        if (vidaParches > 0 && --vidaParches == 0) restaurar();
        if (figura != null) vigilarFigura(yo);

        int cordura = yo.getData(Datos.CORDURA);
        boolean calmada = mc.level.getGameTime() < yo.getData(Datos.CALMA_HASTA);
        if (calmada || cordura >= 60) return;

        RandomSource azar = yo.getRandom();
        if (azar.nextInt(cordura < 30 ? 120 : 300) == 0) susurro(yo, azar);
        if (cordura < 40 && figura == null && azar.nextInt(600) == 0) aparecer(yo, azar);
        if (cordura < 25 && PARCHES.isEmpty() && azar.nextInt(500) == 0) salRoja(yo);
    }

    private static void susurro(LocalPlayer yo, RandomSource azar) {
        Vec3 atras = yo.position().subtract(yo.getLookAngle().scale(3))
                .add(azar.nextDouble() * 4 - 2, 1, azar.nextDouble() * 4 - 2);
        mundo.playLocalSound(atras.x, atras.y, atras.z, SoundEvents.SOUL_ESCAPE.value(),
                SoundSource.AMBIENT, 1.5F, 0.5F + azar.nextFloat() * 0.2F, false);
    }

    private static void aparecer(LocalPlayer yo, RandomSource azar) {
        // En la visión periférica: 60 grados hacia un costado.
        double yaw = Math.toRadians(yo.getYRot() + (azar.nextBoolean() ? 60 : -60));
        double x = yo.getX() - Math.sin(yaw) * 14;
        double z = yo.getZ() + Math.cos(yaw) * 14;
        int y = mundo.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
        if (Math.abs(y - yo.getY()) > 8) return;
        figura = new Figura(Contenido.FIGURA.get(), mundo);
        figura.setId(-1400);
        figura.setPos(x, y, z);
        mundo.addEntity(figura);
        vidaFigura = 100;
    }

    private static void vigilarFigura(LocalPlayer yo) {
        Vec3 hacia = figura.position().add(0, 1.6, 0).subtract(yo.getEyePosition()).normalize();
        // Desaparece al mirarla de frente.
        if (--vidaFigura <= 0 || yo.getLookAngle().dot(hacia) > 0.93) {
            mundo.removeEntity(figura.getId(), Entity.RemovalReason.DISCARDED);
            figura = null;
        }
    }

    private static void salRoja(LocalPlayer yo) {
        for (BlockPos p : BlockPos.betweenClosed(yo.blockPosition().offset(-5, -2, -5), yo.blockPosition().offset(5, 0, 5))) {
            BlockState estado = mundo.getBlockState(p);
            if (estado.is(Contenido.TIERRA_ROJA.get()) || estado.is(Blocks.DIRT) || estado.is(Blocks.MUD)) {
                PARCHES.add(new Parche(p.immutable(), estado));
                mundo.setBlock(p, Contenido.SAL_ROJA.get().defaultBlockState(), 19);
            }
        }
        vidaParches = 20;
    }

    private static void restaurar() {
        for (Parche p : PARCHES) {
            if (mundo.getBlockState(p.pos()).is(Contenido.SAL_ROJA.get())) mundo.setBlock(p.pos(), p.original(), 19);
        }
        PARCHES.clear();
    }

    private Alucinaciones() { }
}
