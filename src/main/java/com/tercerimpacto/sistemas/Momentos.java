package com.tercerimpacto.sistemas;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.cordura.Cordura;

/** Cosas buenas que pasan sin avisar, cada tanto. */
public final class Momentos {
    public static final int CUANTOS = 15;
    private static final Map<ServerPlayer, Long> PROXIMO = new WeakHashMap<>();

    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.tickCount % 100 != 0 || j.isSpectator()) return;
        long ahora = j.level().getGameTime();
        Long proximo = PROXIMO.get(j);
        if (proximo != null && ahora < proximo) return;
        PROXIMO.put(j, ahora + 7200 + j.getRandom().nextInt(6000));
        if (proximo != null) ocurrir(j, j.getRandom().nextInt(CUANTOS));
    }

    public static void ocurrir(ServerPlayer j, int cual) {
        ServerLevel nivel = (ServerLevel) j.level();
        boolean cielo = nivel.canSeeSky(j.blockPosition());
        boolean noche = nivel.getDayTime() % 24000 > 13000;
        switch (cual) {
            case 0 -> {
                if (cielo && noche) {
                    decir(j, "Lluvia de estrellas. Pedí un deseo.");
                    particulas(j, ParticleTypes.END_ROD, 60, 12, 14);
                } else {
                    decir(j, "La radio agarra una canción vieja. Alguien la tararea.");
                }
                sonar(j, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.3F);
                Cordura.sumar(j, 10);
            }
            case 1 -> {
                var gato = EntityType.CAT.spawn(nivel, j.blockPosition().offset(2, 0, 2), EntitySpawnReason.EVENT);
                decir(j, gato == null ? "Se oye un maullido cerca." : "Un gato callejero se acerca. Te reconoce como una de los suyos.");
                sonar(j, SoundEvents.CAT_PURREOW, 1.0F);
            }
            case 2 -> {
                var v = Sistemas.VARIEDADES.get(j.getRandom().nextInt(Sistemas.VARIEDADES.size()));
                regalar(j, new ItemStack(v.semillas().get(), 2), "Un chico de la aldea te deja semillas y sale corriendo.");
            }
            case 3 -> regalar(j, new ItemStack(Sistemas.CALDO.get()), "La cocinera te guardó un plato. «Comé, que estás flaca».");
            case 4 -> {
                decir(j, "Nota de Mari en tu bolsillo: un gato dibujado, bastante mal, y un corazón.");
                Cordura.sumar(j, 8);
                j.giveExperiencePoints(10);
            }
            case 5 -> {
                int brotes = 0;
                for (int i = 0; i < 60 && brotes < 8; i++) {
                    BlockPos p = j.blockPosition().offset(j.getRandom().nextInt(11) - 5, 0, j.getRandom().nextInt(11) - 5);
                    var flor = (j.getRandom().nextBoolean() ? Blocks.DANDELION : Blocks.CORNFLOWER).defaultBlockState();
                    if (nivel.getBlockState(p).isAir() && nivel.getBlockState(p.below()).is(Blocks.GRASS_BLOCK)) {
                        nivel.setBlockAndUpdate(p, flor);
                        brotes++;
                    }
                }
                decir(j, brotes > 0 ? "Alrededor tuyo brotaron flores. La tierra está sanando."
                        : "El viento trae olor a flores desde algún lado.");
                particulas(j, ParticleTypes.HAPPY_VILLAGER, 25, 5, 1);
            }
            case 6 -> {
                decir(j, "Pétalos en el aire. Nadie sabe de qué árbol vienen.");
                particulas(j, ParticleTypes.CHERRY_LEAVES, 120, 8, 6);
                Cordura.sumar(j, 6);
            }
            case 7 -> {
                decir(j, "WILLE informa: la ración de hoy incluye yerba. Hay festejo en los pasillos.");
                Cordura.sumar(j, 6);
                j.giveExperiencePoints(20);
                sonar(j, SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F);
            }
            case 9 -> {
                decir(j, noche ? "Alguien lanza bengalas desde la aldea. Todo el cielo se ve de colores."
                        : "Pasa una bandada de pájaros. Hacía años que nadie veía una.");
                if (noche) particulas(j, ParticleTypes.FIREWORK, 80, 10, 16);
                sonar(j, noche ? SoundEvents.FIREWORK_ROCKET_TWINKLE : SoundEvents.PARROT_AMBIENT, 1.0F);
                Cordura.sumar(j, 8);
            }
            case 10 -> {
                regalar(j, new ItemStack(net.minecraft.world.item.Items.BREAD, 2), "Pasa una caravana y te deja pan y carbón.");
                j.getInventory().placeItemBackInInventory(new ItemStack(net.minecraft.world.item.Items.CHARCOAL, 3));
            }
            case 11 -> {
                decir(j, noche ? "Luciérnagas. Creías que ya no quedaban." : "El sol calienta de verdad por primera vez en días.");
                particulas(j, noche ? ParticleTypes.GLOW : ParticleTypes.WAX_ON, 40, 6, 3);
                Cordura.sumar(j, 8);
            }
            case 12 -> regalar(j, new ItemStack(com.tercerimpacto.Contenido.TE.get()),
                    "Asuka dejó un té a tu lado y finge que no fue ella.");
            case 13 -> {
                decir(j, "Los altavoces pasan buenas noticias: el agua del embalse bajó de contaminación.");
                sonar(j, SoundEvents.NOTE_BLOCK_BELL.value(), 1.4F);
                j.giveExperiencePoints(25);
                Cordura.sumar(j, 6);
            }
            case 14 -> regalar(j, new ItemStack(net.minecraft.world.item.Items.POPPY), "Entre los escombros encontraste una amapola entera.");
            default -> regalar(j, new ItemStack(net.minecraft.world.item.Items.DANDELION),
                    "Una nena te regala una flor. Quizás quieras regalársela a alguien.");
        }
    }

    private static void regalar(ServerPlayer j, ItemStack pila, String texto) {
        j.getInventory().placeItemBackInInventory(pila);
        decir(j, texto);
        sonar(j, SoundEvents.ITEM_PICKUP, 1.0F);
    }

    private static void particulas(ServerPlayer j, SimpleParticleType tipo, int n, double ancho, double alto) {
        ((ServerLevel) j.level()).sendParticles(tipo, j.getX(), j.getY() + alto / 2 + 1, j.getZ(), n, ancho, alto / 3, ancho, 0.02);
    }

    private static void sonar(ServerPlayer j, SoundEvent sonido, float tono) {
        j.level().playSound(null, j.blockPosition(), sonido, SoundSource.PLAYERS, 0.8F, tono);
    }

    private static void decir(ServerPlayer j, String texto) {
        j.displayClientMessage(Component.literal("§d✿ " + texto), false);
    }

    private Momentos() { }
}
