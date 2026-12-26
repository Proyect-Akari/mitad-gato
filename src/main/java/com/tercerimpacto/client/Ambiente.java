package com.tercerimpacto.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Datos;
import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.enemigo.Enemigo;

/** Paisaje sonoro según dónde esté Akari: un solo tipo de ambiente a la vez. */
public final class Ambiente {
    private static final TagKey<Biome> CONTAMINADO = TagKey.create(Registries.BIOME, TercerImpacto.id("contaminado"));

    private enum Lugar { PARAMO, NAVE, ALDEA, SUBSUELO, NADA }

    private static Lugar lugar = Lugar.NADA;
    private static int reloj;

    public static void tick(ClientTickEvent.Post evento) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer yo = mc.player;
        ClientLevel nivel = mc.level;
        if (yo == null || nivel == null || mc.isPaused()) return;
        reloj++;
        RandomSource azar = yo.getRandom();
        if (reloj % 100 == 1) lugar = donde(nivel, yo);

        switch (lugar) {
            case PARAMO -> {
                if (reloj % 160 == 0) sonar(nivel, yo, SoundEvents.ELYTRA_FLYING, 0, 0.12F, 0.5F);
                if (azar.nextInt(500) == 0) sonar(nivel, yo, SoundEvents.GLASS_HIT, 8, 0.5F, 0.6F);
            }
            case NAVE -> {
                if (reloj % 80 == 0) sonar(nivel, yo, SoundEvents.BEACON_AMBIENT, 0, 0.35F, 0.5F);
                if (azar.nextInt(300) == 0) sonar(nivel, yo, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 8, 0.8F, 0.8F);
                if (azar.nextInt(600) == 0) sonar(nivel, yo, SoundEvents.IRON_DOOR_CLOSE, 14, 0.7F, 0.6F);
                if (azar.nextInt(500) == 0) sonar(nivel, yo, SoundEvents.FIRE_EXTINGUISH, 10, 0.2F, 0.6F);
            }
            case ALDEA -> {
                if (azar.nextInt(240) == 0) sonar(nivel, yo, SoundEvents.ANVIL_LAND, 24, 0.25F, 1.4F);
                if (azar.nextInt(200) == 0) sonar(nivel, yo, SoundEvents.VILLAGER_AMBIENT, 16, 0.3F, 1.0F);
                if (azar.nextInt(80) == 0) sonar(nivel, yo, SoundEvents.CAMPFIRE_CRACKLE, 5, 0.8F, 1.0F);
            }
            case SUBSUELO -> {
                if (azar.nextInt(400) == 0) sonar(nivel, yo, SoundEvents.GRAVEL_FALL, 10, 0.5F, 0.6F);
                if (azar.nextInt(250) == 0) sonar(nivel, yo, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 8, 1.0F, 0.6F);
            }
            default -> { }
        }
        // Un Ángel cerca se anuncia con un acorde cristalino.
        if (reloj % 120 == 0 && !nivel.getEntitiesOfClass(Enemigo.class, yo.getBoundingBox().inflate(32),
                e -> e.getMaxHealth() >= 70).isEmpty()) {
            sonar(nivel, yo, SoundEvents.AMETHYST_BLOCK_CHIME, 6, 2.0F, 0.5F);
        }
        // Latido cuando casi no queda cordura.
        if (reloj % 30 == 0 && yo.getData(Datos.CORDURA) < 25 && nivel.getGameTime() >= yo.getData(Datos.CALMA_HASTA)) {
            sonar(nivel, yo, SoundEvents.WARDEN_HEARTBEAT, 0, 0.6F, 1.0F);
        }
    }

    /** Se decide por los bloques que rodean y por el bioma. */
    private static Lugar donde(ClientLevel nivel, LocalPlayer yo) {
        BlockPos centro = yo.blockPosition();
        boolean fuego = false;
        for (BlockPos p : BlockPos.betweenClosed(centro.offset(-6, -3, -6), centro.offset(6, 6, 6))) {
            var estado = nivel.getBlockState(p);
            if (estado.isAir()) continue;
            if (estado.is(Contenido.BRASERO.get())) fuego = true;
            var id = BuiltInRegistries.BLOCK.getKey(estado.getBlock());
            if (id.getNamespace().equals(TercerImpacto.MOD_ID) && id.getPath().contains("nave")) return Lugar.NAVE;
        }
        if (fuego) return Lugar.ALDEA;
        if (centro.getY() < 55 && !nivel.canSeeSky(centro)) return Lugar.SUBSUELO;
        return nivel.getBiome(centro).is(CONTAMINADO) && nivel.canSeeSky(centro) ? Lugar.PARAMO : Lugar.NADA;
    }

    private static void sonar(ClientLevel nivel, LocalPlayer yo, SoundEvent sonido, int lejos, float volumen, float tono) {
        RandomSource azar = yo.getRandom();
        double dx = lejos == 0 ? 0 : azar.nextInt(lejos * 2 + 1) - lejos;
        double dz = lejos == 0 ? 0 : azar.nextInt(lejos * 2 + 1) - lejos;
        nivel.playLocalSound(yo.getX() + dx, yo.getY() + 1, yo.getZ() + dz, sonido, SoundSource.AMBIENT, volumen, tono, false);
    }

    private Ambiente() { }
}
