package com.tercerimpacto.energia;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.registries.DeferredBlock;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.enemigo.Angel;

public final class Energia {
    public static final DeferredBlock<GeneradorBlock> GENERADOR = Contenido.BLOQUES.registerBlock("grupo_electrogeno",
            GeneradorBlock::new, () -> BlockBehaviour.Properties.of().strength(2.0F));
    public static final DeferredBlock<ReleBlock> RELE = Contenido.BLOQUES.registerBlock("rele",
            ReleBlock::new, () -> BlockBehaviour.Properties.of().strength(1.0F));
    public static final DeferredBlock<FocoBlock> FOCO = Contenido.BLOQUES.registerBlock("foco", FocoBlock::new,
            () -> BlockBehaviour.Properties.of().strength(1.0F)
                    .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 15 : 0));

    public static final DeferredBlock<BateriaBlock> BATERIA = Contenido.BLOQUES.registerBlock("bateria_de_litio",
            BateriaBlock::new, () -> BlockBehaviour.Properties.of().strength(2.0F));
    public static final DeferredBlock<FocoBlock> UV = Contenido.BLOQUES.registerBlock("lampara_uv_de_cultivo", FocoBlock::new,
            () -> BlockBehaviour.Properties.of().strength(1.0F)
                    .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 14 : 0));
    public static final DeferredBlock<FocoBlock> EXTRACTOR = Contenido.BLOQUES.registerBlock("extractor_de_humo",
            FocoBlock::new, () -> BlockBehaviour.Properties.of().strength(2.0F));

    static {
        Contenido.ITEMS.registerSimpleBlockItem(BATERIA);
        Contenido.ITEMS.registerSimpleBlockItem(UV);
        Contenido.ITEMS.registerSimpleBlockItem(EXTRACTOR);
        Contenido.ITEMS.registerSimpleBlockItem(GENERADOR);
        Contenido.ITEMS.registerSimpleBlockItem(RELE);
        Contenido.ITEMS.registerSimpleBlockItem(FOCO);
    }

    public static void cargar() { }

    /** Focos encendidos a menos de 8 bloques de la jugadora empujan a los monstruos (no a los Ángeles). */
    public static void tick(ServerPlayer j) {
        if (j.isSpectator() || j.tickCount % 20 != 0) return;
        ServerLevel nivel = (ServerLevel) j.level();
        // Un Ángel cerca hace saltar los relés.
        boolean angel = !nivel.getEntitiesOfClass(Angel.class, j.getBoundingBox().inflate(32)).isEmpty();
        if (angel) {
            for (BlockPos p : BlockPos.betweenClosed(j.blockPosition().offset(-10, -4, -10), j.blockPosition().offset(10, 6, 10))) {
                var r = nivel.getBlockState(p);
                if (r.is(RELE.get()) && !r.getValue(BlockStateProperties.OPEN)) {
                    nivel.setBlockAndUpdate(p, r.setValue(BlockStateProperties.OPEN, true));
                    Red.repartir(nivel, p.immutable(), false);
                    j.displayClientMessage(net.minecraft.network.chat.Component.literal("§cUn relé salta: se corta la línea."), false);
                }
            }
        }
        for (BlockPos p : BlockPos.betweenClosed(j.blockPosition().offset(-8, -4, -8), j.blockPosition().offset(8, 6, 8))) {
            var e = nivel.getBlockState(p);
            if (e.getBlock() instanceof FocoBlock && e.getValue(BlockStateProperties.LIT)) {
                if (e.is(UV.get())) {
                    // La luz violeta apura lo que crece debajo.
                    for (int dy = 1; dy <= 4; dy++) {
                        var abajo = p.below(dy);
                        var cultivo = nivel.getBlockState(abajo);
                        if (cultivo.isRandomlyTicking() && j.getRandom().nextInt(4) == 0) cultivo.randomTick(nivel, abajo, j.getRandom());
                    }
                } else if (e.is(EXTRACTOR.get()) && j.tickCount % 200 == 0) {
                    int sucia = j.getData(com.tercerimpacto.Datos.EXPOSICION);
                    if (sucia > 0) j.setData(com.tercerimpacto.Datos.EXPOSICION, sucia - 1);
                    nivel.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.01);
                }
            }
            if (!e.is(FOCO.get()) || !e.getValue(BlockStateProperties.LIT)) continue;
            for (Monster m : nivel.getEntitiesOfClass(Monster.class, new net.minecraft.world.phys.AABB(p).inflate(7),
                    m -> !(m instanceof Angel))) {
                m.knockback(0.6, p.getX() + 0.5 - m.getX(), p.getZ() + 0.5 - m.getZ());
                nivel.sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + 1, m.getZ(), 6, 0.2, 0.4, 0.2, 0.02);
            }
        }
    }

    private Energia() { }
}
