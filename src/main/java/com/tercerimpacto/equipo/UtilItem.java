package com.tercerimpacto.equipo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.enemigo.Enemigo;

/** Carga disruptora, curaciones y el mapa de conductos. */
public class UtilItem extends Item {
    public enum Tipo { DISRUPTORA, VENDA, PARCHE, MAPA }

    private final Tipo tipo;

    public UtilItem(Properties propiedades, Tipo tipo) {
        super(propiedades);
        this.tipo = tipo;
    }

    @Override
    public InteractionResult use(Level nivel, Player jugadora, InteractionHand mano) {
        if (!(jugadora instanceof ServerPlayer j) || !(nivel instanceof ServerLevel mundo)) return InteractionResult.SUCCESS;
        ItemStack pila = j.getItemInHand(mano);
        if (j.getCooldowns().isOnCooldown(pila)) return InteractionResult.SUCCESS;
        int espera = 40;
        switch (tipo) {
            case DISRUPTORA -> {
                for (Enemigo e : mundo.getEntitiesOfClass(Enemigo.class, j.getBoundingBox().inflate(9))) {
                    e.anularCampo(160);
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 6));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 3));
                }
                mundo.sendParticles(ParticleTypes.END_ROD, j.getX(), j.getY() + 1, j.getZ(), 160, 4, 1.5, 4, 0.05);
                mundo.playSound(null, j.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 2.0F, 1.6F);
                Ruido.emitir(mundo, j, 40);
                espera = 200;
            }
            case VENDA, PARCHE -> {
                boolean curo = tipo == Tipo.VENDA
                        ? com.tercerimpacto.supervivencia.Cuerpo.curar(j, com.tercerimpacto.supervivencia.Cuerpo.Herida.CORTE)
                        : com.tercerimpacto.supervivencia.Cuerpo.curar(j, com.tercerimpacto.supervivencia.Cuerpo.Herida.QUEMADURA,
                                com.tercerimpacto.supervivencia.Cuerpo.Herida.MORETON);
                if (!curo && j.getHealth() >= j.getMaxHealth()) {
                    j.displayClientMessage(Component.literal("No tenés heridas."), true);
                    return InteractionResult.SUCCESS;
                }
                if (tipo == Tipo.VENDA) j.heal(4.0F);
                else j.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                mundo.playSound(null, j.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1.0F, 1.3F);
                espera = tipo == Tipo.VENDA ? 60 : 300;
            }
            case MAPA -> conductos(mundo, j);
        }
        j.getCooldowns().addCooldown(pila, espera);
        if (tipo != Tipo.MAPA && !j.isCreative()) pila.shrink(1);
        return InteractionResult.SUCCESS;
    }

    /** Marca el conducto de ventilación más cercano. */
    private static void conductos(ServerLevel nivel, ServerPlayer j) {
        BlockPos centro = j.blockPosition(), mejor = null;
        for (BlockPos p : BlockPos.betweenClosed(centro.offset(-32, -8, -32), centro.offset(32, 8, 32))) {
            if (nivel.isLoaded(p) && nivel.getBlockState(p).is(Contenido.CONDUCTO.get())
                    && (mejor == null || p.distSqr(centro) < mejor.distSqr(centro))) {
                mejor = p.immutable();
            }
        }
        if (mejor == null) {
            j.displayClientMessage(Component.literal("[Mapa] No figura ningún conducto cerca."), false);
            return;
        }
        String lado = Math.abs(mejor.getX() - centro.getX()) > Math.abs(mejor.getZ() - centro.getZ())
                ? (mejor.getX() > centro.getX() ? "este" : "oeste") : (mejor.getZ() > centro.getZ() ? "sur" : "norte");
        j.displayClientMessage(Component.literal("[Mapa] Conducto a " + (int) Math.sqrt(mejor.distSqr(centro)) + " m al " + lado
                + ", " + (mejor.getY() >= centro.getY() ? "arriba" : "abajo") + " (x " + mejor.getX() + ", y " + mejor.getY()
                + ", z " + mejor.getZ() + ")."), false);
    }
}
