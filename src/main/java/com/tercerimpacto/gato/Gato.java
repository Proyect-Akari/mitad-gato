package com.tercerimpacto.gato;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import com.tercerimpacto.Datos;
import com.tercerimpacto.Ropa;
import com.tercerimpacto.TercerImpacto;

/** Lógica de la transformación (lado servidor). */
public final class Gato {
    // ===== Ajustá los buffos acá =====
    private static final double VELOCIDAD_EXTRA = 0.25; // +25 %
    private static final double SALTO_EXTRA = 0.08;     // salta ~1,6 bloques (normal: 1,25)
    private static final double CAIDA_SEGURA_EXTRA = 1.0;

    public static void registrarPaquetes(RegisterPayloadHandlersEvent evento) {
        evento.registrar("1").playToServer(AccionPayload.TYPE, AccionPayload.CODEC, (paquete, contexto) -> {
            if (contexto.player() instanceof ServerPlayer player) procesar(player, paquete.accion());
        });
    }

    public static void tick(PlayerTickEvent.Post evento) {
        ajustarPostura(evento.getEntity()); // en cliente y servidor
        if (evento.getEntity() instanceof ServerPlayer player) actualizar(player);
    }

    /** En cuatro patas mide menos de un bloque y cabe por huecos de uno de alto. */
    private static void ajustarPostura(Player player) {
        boolean baja = player.hasData(Datos.CUATRO_PATAS) && player.getData(Datos.CUATRO_PATAS)
                && !player.isPassenger() && !player.isFallFlying() && !player.isSleeping()
                && !player.isInWater() && !player.isSpectator();
        Pose deseada = baja ? Pose.STANDING : null;
        if (player.getForcedPose() != deseada) {
            player.setForcedPose(deseada);
            if (deseada != null) player.setPose(deseada);
            player.refreshDimensions();
        }
    }

    public static void tamano(EntityEvent.Size evento) {
        if (evento.getEntity() instanceof Player player && player.getForcedPose() == Pose.STANDING
                && evento.getPose() != Pose.SLEEPING) {
            evento.setNewSize(EntityDimensions.scalable(0.6F, 0.95F).withEyeHeight(0.75F));
        }
    }

    private static void procesar(ServerPlayer player, int accion) {
        boolean gato = player.getData(Datos.ES_GATO);

        if (accion == AccionPayload.TRANSFORMAR) {
            player.setData(Datos.ES_GATO, !gato);
            if (gato) {
                player.setData(Datos.CUATRO_PATAS, false);
                quitarVisionNocturna(player);
            }
            mensaje(player, gato ? "mensaje.tercerimpacto.humana" : "mensaje.tercerimpacto.gato");
        } else if (accion == AccionPayload.CUATRO_PATAS && gato) {
            boolean patas = !player.getData(Datos.CUATRO_PATAS);
            player.setData(Datos.CUATRO_PATAS, patas);
            mensaje(player, patas ? "mensaje.tercerimpacto.cuatro_patas" : "mensaje.tercerimpacto.dos_patas");
        }
        actualizar(player);
    }

    private static void mensaje(ServerPlayer player, String clave) {
        player.displayClientMessage(Component.translatable(clave), true);
    }

    private static void actualizar(ServerPlayer player) {
        boolean gato = player.getData(Datos.ES_GATO);
        boolean patas = gato && player.getData(Datos.CUATRO_PATAS);

        modificar(player, Attributes.MOVEMENT_SPEED, "velocidad", patas,
                VELOCIDAD_EXTRA, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        boolean agil = gato && !player.getItemBySlot(EquipmentSlot.CHEST).is(Ropa.TRAJE.get());
        modificar(player, Attributes.JUMP_STRENGTH, "salto_agil", agil,
                0.03, AttributeModifier.Operation.ADD_VALUE);
        modificar(player, Attributes.SAFE_FALL_DISTANCE, "caida_agil", agil,
                2.0, AttributeModifier.Operation.ADD_VALUE);
        modificar(player, Attributes.JUMP_STRENGTH, "salto", patas && agil,
                SALTO_EXTRA, AttributeModifier.Operation.ADD_VALUE);
        modificar(player, Attributes.SAFE_FALL_DISTANCE, "caida", patas && agil,
                CAIDA_SEGURA_EXTRA, AttributeModifier.Operation.ADD_VALUE);

        // Visión felina: solo en la oscuridad.
        if (gato) {
            int luz = player.level().getMaxLocalRawBrightness(player.blockPosition().above());
            if (luz <= 6) {
                MobEffectInstance actual = player.getEffect(MobEffects.NIGHT_VISION);
                // Se renueva antes de los 200 ticks para que la pantalla no parpadee.
                if (actual == null || (actual.isAmbient() && actual.getDuration() < 300)) {
                    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false, false));
                }
            } else if (luz >= 9) {
                quitarVisionNocturna(player);
            }
        }
    }

    /** El aterrizaje felino no hace ruido (ni lo oye el sculk). */
    public static void pasosSilenciosos(VanillaGameEvent evento) {
        if (evento.getCause() instanceof ServerPlayer player && evento.getVanillaEvent().equals(GameEvent.HIT_GROUND)
                && player.getData(Datos.ES_GATO)) {
            evento.setCanceled(true);
        }
    }

    // Solo quita el efecto del mod, no el de una poción.
    private static void quitarVisionNocturna(ServerPlayer player) {
        MobEffectInstance actual = player.getEffect(MobEffects.NIGHT_VISION);
        if (actual != null && actual.isAmbient() && !actual.isVisible() && actual.getDuration() <= 400) {
            player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    private static void modificar(ServerPlayer player, Holder<Attribute> atributo, String nombre,
            boolean activo, double cantidad, AttributeModifier.Operation operacion) {
        AttributeInstance instancia = player.getAttribute(atributo);
        if (instancia == null) return;

        Identifier id = TercerImpacto.id(nombre);
        if (!activo) {
            instancia.removeModifier(id);
        } else if (!instancia.hasModifier(id)) {
            instancia.addTransientModifier(new AttributeModifier(id, cantidad, operacion));
        }
    }

    private Gato() { }
}
