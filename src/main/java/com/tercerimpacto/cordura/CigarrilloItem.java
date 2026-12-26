package com.tercerimpacto.cordura;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.tercerimpacto.Datos;

/** Se fuma: brasa, humo al exhalar y la cordura vuelve a la normalidad. */
public class CigarrilloItem extends Item {
    public CigarrilloItem(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level nivel, net.minecraft.world.entity.player.Player jugadora,
            net.minecraft.world.InteractionHand mano) {
        if (!jugadora.isCreative() && !jugadora.getInventory().contains(s ->
                s.is(com.tercerimpacto.equipo.Equipo.ENCENDEDOR.get()) || s.is(net.minecraft.world.item.Items.FLINT_AND_STEEL))) {
            if (!nivel.isClientSide()) jugadora.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("No tenés con qué encenderlo."), true);
            return net.minecraft.world.InteractionResult.FAIL;
        }
        return super.use(nivel, jugadora, mano);
    }

    @Override
    public void onUseTick(Level nivel, LivingEntity quien, ItemStack pila, int restante) {
        if (nivel instanceof ServerLevel servidor) {
            if (restante % 20 < 2) { // una bocanada fina al exhalar
                Vec3 mira = quien.getLookAngle();
                Vec3 boca = quien.getEyePosition().add(mira.scale(0.8)).add(0, -0.45, 0);
                servidor.sendParticles(ParticleTypes.SMOKE, boca.x, boca.y, boca.z, 1, 0.02, 0.02, 0.02, 0.005);
            }
        }
        super.onUseTick(nivel, quien, pila, restante);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack pila, Level nivel, LivingEntity quien) {
        if (quien instanceof ServerPlayer jugadora) {
            jugadora.setData(Datos.ALIVIO, 100);
            com.tercerimpacto.progreso.Diario.evento(jugadora, "fumar", 1);
            // A bordo el humo dispara los detectores, salvo junto a un conducto de ventilación.
            if (com.tercerimpacto.progreso.Progreso.aBordo(jugadora) && net.minecraft.core.BlockPos
                    .betweenClosedStream(jugadora.blockPosition().offset(-4, -2, -4), jugadora.blockPosition().offset(4, 4, 4))
                    .noneMatch(p -> nivel.getBlockState(p).is(com.tercerimpacto.Contenido.CONDUCTO.get()))) {
                jugadora.displayClientMessage(net.minecraft.network.chat.Component.literal("§cEl detector de humo se activa."), false);
                com.tercerimpacto.equipo.Ruido.emitir((ServerLevel) nivel, jugadora, 24);
            }
            Vec3 boca = jugadora.getEyePosition().add(jugadora.getLookAngle().scale(1.1));
            ((ServerLevel) nivel).sendParticles(ParticleTypes.WHITE_SMOKE,
                    boca.x, boca.y - 0.45, boca.z, 5, 0.06, 0.04, 0.06, 0.01);
        }
        return super.finishUsingItem(pila, nivel, quien);
    }
}
