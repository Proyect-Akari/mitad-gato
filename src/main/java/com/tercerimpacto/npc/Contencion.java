package com.tercerimpacto.npc;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Datos;
import com.tercerimpacto.cordura.Cordura;

/** Con la cordura al límite, Asuka y Mari la alcanzan y la sujetan hasta que se calme. */
public final class Contencion {
    private static final int EMPIEZA = 20, SUELTA = 40;
    private static final Map<UUID, UUID> SUJETAS = new HashMap<>();

    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.tickCount % 10 != 0) return;
        UUID quien = SUJETAS.get(j.getUUID());
        int cordura = j.getData(Datos.CORDURA);
        ServerLevel nivel = (ServerLevel) j.level();
        boolean libre = j.isCreative() || j.isSpectator() || !j.isAlive()
                || cordura >= (quien == null ? EMPIEZA + 1 : SUELTA);
        if (libre) {
            if (SUJETAS.remove(j.getUUID()) != null) {
                j.removeEffect(MobEffects.SLOWNESS);
                decir(j, "§aTe sueltan despacio. Ya pasó.");
            }
            return;
        }
        var cerca = nivel.getEntitiesOfClass(Personaje.class, j.getBoundingBox().inflate(40, 12, 40),
                p -> p.isAlive() && (p.rol() == Rol.ASUKA || p.rol() == Rol.MARI));
        Personaje agarra = null;
        for (Personaje p : cerca) {
            if (p.distanceToSqr(j) > 6) {
                p.acudir(j);
            } else if (agarra == null) {
                agarra = p;
            }
        }
        if (agarra == null) {
            SUJETAS.remove(j.getUUID());
            return;
        }
        agarra.getNavigation().stop();
        agarra.getLookControl().setLookAt(j);
        j.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 6, false, false));
        j.stopRiding();
        if (j.tickCount % 20 == 0) Cordura.sumar(j, 2);
        if (SUJETAS.put(j.getUUID(), agarra.getUUID()) == null) {
            agarra.swing(InteractionHand.MAIN_HAND);
            decir(j, agarra.rol() == Rol.ASUKA ? "Asuka: ¡Te tengo! Quieta. Respirá conmigo, idiota, no me voy a ningún lado."
                    : "Mari: Ey, ey, gatita. Te agarré. Mirame a mí, no a las sombras.");
        } else if (j.tickCount % 100 == 0) {
            decir(j, agarra.rol() == Rol.ASUKA ? "Asuka: Despacio... Así. Otra vez."
                    : "Mari: Contá conmigo. Uno... dos... lo estás haciendo bien.");
        }
    }

    private static void decir(ServerPlayer j, String texto) {
        j.displayClientMessage(Component.literal(texto), false);
    }

    private Contencion() { }
}
