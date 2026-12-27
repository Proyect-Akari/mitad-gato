package com.tercerimpacto.equipo;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Armas de fuego: cargador limitado, recarga con tiempo y mucho ruido. */
public class ArmaItem extends Item {
    public enum Tipo { PISTOLA, CARABINA }

    private final Tipo tipo;

    public ArmaItem(Properties propiedades, Tipo tipo) {
        super(propiedades);
        this.tipo = tipo;
    }

    private static int modo(ItemStack pila) {
        return pila.getOrDefault(Equipo.MODO.get(), 0);
    }

    private int cargador(ItemStack pila) {
        return tipo == Tipo.PISTOLA ? 8 : modo(pila) == 0 ? 4 : 3;
    }

    private Item municion(ItemStack pila) {
        return tipo == Tipo.PISTOLA ? Equipo.BALAS.get() : modo(pila) == 0 ? Equipo.ATURDIDORES.get() : Equipo.PERFORANTES.get();
    }

    public static int sacar(ServerPlayer j, Item item, int cuantos) {
        var inv = j.getInventory();
        int van = 0;
        for (int i = 0; i < inv.getContainerSize() && van < cuantos; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(item)) continue;
            van += s.split(cuantos - van).getCount();
        }
        return van;
    }

    /** Disparar con clic derecho. Agachada: la pistola recarga y la carabina cambia de modo. */
    @Override
    public InteractionResult use(Level nivel, Player jugadora, InteractionHand mano) {
        if (!(jugadora instanceof ServerPlayer j) || !(nivel instanceof ServerLevel mundo)) return InteractionResult.SUCCESS;
        ItemStack pila = j.getItemInHand(mano);
        int balas = pila.getOrDefault(Equipo.CARGA.get(), 0);
        if (j.getCooldowns().isOnCooldown(pila)) return InteractionResult.SUCCESS;
        if (j.isShiftKeyDown() && tipo == Tipo.CARABINA) {
            // Al cambiar de modo, lo que había en el cargador vuelve a la mochila.
            if (balas > 0) j.getInventory().placeItemBackInInventory(new ItemStack(municion(pila), balas));
            pila.set(Equipo.MODO.get(), 1 - modo(pila));
            pila.set(Equipo.CARGA.get(), 0);
            sonar(mundo, j, SoundEvents.COMPARATOR_CLICK, 1.0F);
            decir(j, modo(pila) == 0 ? "Modo aturdidor" : "Modo perforante");
            return InteractionResult.SUCCESS;
        }
        if (balas == 0 || j.isShiftKeyDown()) {
            int nuevas = j.isCreative() ? cargador(pila) - balas : sacar(j, municion(pila), cargador(pila) - balas);
            if (nuevas == 0) {
                sonar(mundo, j, SoundEvents.DISPENSER_FAIL, 1.6F);
                decir(j, balas == 0 ? "Sin munición" : "Cargador lleno");
                j.getCooldowns().addCooldown(pila, 10);
                return InteractionResult.SUCCESS;
            }
            pila.set(Equipo.CARGA.get(), balas + nuevas);
            j.getCooldowns().addCooldown(pila, tipo == Tipo.PISTOLA ? 40 : 60);
            sonar(mundo, j, SoundEvents.CROSSBOW_LOADING_END.value(), 0.9F);
            decir(j, "Recargando... " + (balas + nuevas) + "/" + cargador(pila));
            return InteractionResult.SUCCESS;
        }
        pila.set(Equipo.CARGA.get(), balas - 1);
        disparar(mundo, j, pila);
        j.getCooldowns().addCooldown(pila, tipo == Tipo.PISTOLA ? 8 : 25);
        decir(j, (balas - 1) + "/" + cargador(pila));
        return InteractionResult.SUCCESS;
    }

    private void disparar(ServerLevel nivel, ServerPlayer j, ItemStack pila) {
        boolean aturde = tipo == Tipo.CARABINA && modo(pila) == 0;
        double alcance = tipo == Tipo.PISTOLA ? 24 : 40;
        Vec3 ojos = j.getEyePosition(), mira = j.getLookAngle();
        HitResult pared = nivel.clip(new ClipContext(ojos, ojos.add(mira.scale(alcance)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, j));
        Vec3 fin = pared.getLocation();
        var golpe = ProjectileUtil.getEntityHitResult(nivel, j, ojos, fin, j.getBoundingBox().expandTowards(fin.subtract(ojos)).inflate(1),
                e -> e instanceof LivingEntity l && l.isAlive() && e != j, 0.3F);
        if (golpe != null) fin = golpe.getLocation();
        for (double d = 1.5; d < ojos.distanceTo(fin); d += 1.5) {
            Vec3 p = ojos.add(mira.scale(d));
            nivel.sendParticles(aturde ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CRIT, p.x, p.y - 0.15, p.z, 1, 0, 0, 0, 0);
        }
        sonar(nivel, j, aturde ? SoundEvents.TRIDENT_THUNDER.value() : SoundEvents.FIREWORK_ROCKET_BLAST,
                aturde ? 2.0F : tipo == Tipo.PISTOLA ? 1.4F : 0.8F);
        Ruido.emitir(nivel, j, aturde ? 12 : tipo == Tipo.PISTOLA ? 28 : 36);
        if (golpe == null || !(golpe.getEntity() instanceof LivingEntity blanco)) return;
        if (aturde) {
            // Inmoviliza sin hacer daño: para huir o quitarse un guardia de encima.
            blanco.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 6));
            blanco.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 2));
            return;
        }
        blanco.hurtServer(nivel, nivel.damageSources().playerAttack(j), tipo == Tipo.PISTOLA ? 6.0F : 12.0F);
    }

    private static void sonar(ServerLevel nivel, ServerPlayer j, SoundEvent sonido, float tono) {
        nivel.playSound(null, j.blockPosition(), sonido, SoundSource.PLAYERS, 1.0F, tono);
    }

    private static void decir(ServerPlayer j, String texto) {
        j.displayClientMessage(Component.literal(texto), true);
    }

    @Override
    public boolean isBarVisible(ItemStack pila) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack pila) {
        return Math.round(13.0F * pila.getOrDefault(Equipo.CARGA.get(), 0) / cargador(pila));
    }

    @Override
    public int getBarColor(ItemStack pila) {
        return tipo == Tipo.CARABINA && modo(pila) == 0 ? 0x35D9FF : 0xFFA020;
    }
}
