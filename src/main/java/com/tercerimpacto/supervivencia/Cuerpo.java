package com.tercerimpacto.supervivencia;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import com.tercerimpacto.mundo.Sitio;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.rol.Rolplay;
import com.tercerimpacto.sistemas.ComidaItem;

/** Frío, polvo y heridas. Cada herida tiene su cura. */
public final class Cuerpo {
    public enum Herida {
        CORTE("corte en un pie", "venda"), QUEMADURA("quemadura química", "parche médico"),
        MORETON("moretones", "parche médico, o esperar"), TOXINA("intoxicación", "té medicado o antídoto");

        final String nombre;
        final String cura;

        Herida(String nombre, String cura) {
            this.nombre = nombre;
            this.cura = cura;
        }

        public String clave() {
            return "herida_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final Map<ServerPlayer, Integer> FRIO = new WeakHashMap<>();

    /** Modo narrativo: sin heridas ni frío. */
    private static boolean suave(ServerPlayer j) {
        return !com.tercerimpacto.Ajustes.REALISMO_DURO.get() || Progreso.ver(j, "modo_narrativo") == 1 || j.isCreative() || j.isSpectator();
    }

    public static void herir(ServerPlayer j, Herida h) {
        if (suave(j) || Progreso.ver(j, h.clave()) > 0) return;
        // Los moretones se van solos en unos minutos; lo demás pide cura.
        Progreso.poner(j, h.clave(), h == Herida.MORETON ? 300 : 1);
        j.displayClientMessage(Component.literal("§cAhora tenés " + h.nombre + ". §7Cura: " + h.cura + "."), false);
    }

    public static boolean curar(ServerPlayer j, Herida... heridas) {
        boolean alguna = false;
        for (Herida h : heridas) {
            if (Progreso.ver(j, h.clave()) == 0) continue;
            Progreso.poner(j, h.clave(), 0);
            j.displayClientMessage(Component.literal("§aSe te pasa: " + h.nombre + "."), false);
            alguna = true;
        }
        return alguna;
    }

    public static void lavarse(ServerPlayer j) {
        if (Progreso.ver(j, "polvo") > 0) j.displayClientMessage(Component.literal("§aTe sacás el polvo de encima."), true);
        Progreso.poner(j, "polvo", 0);
    }

    public static void tick(ServerPlayer j) {
        if (j.isSpectator()) return;
        ServerLevel nivel = (ServerLevel) j.level();
        boolean afuera = nivel.canSeeSky(j.blockPosition()) && !Progreso.aBordo(j);
        int polvo = Progreso.ver(j, "polvo");
        if (j.isInWater() && polvo > 0) {
            Progreso.poner(j, "polvo", Math.max(0, polvo - 5));
        } else if (afuera && !Sitio.dentro(nivel, j.blockPosition()) && j.tickCount % 120 == 0 && polvo < 100) {
            Progreso.poner(j, "polvo", polvo + 1);
            if (polvo + 1 == 80) j.displayClientMessage(Component.literal("§7Estás cubierta de polvo rojo. Te vendría bien una ducha."), false);
        }
        if (suave(j)) return;

        long hora = nivel.getDayTime() % 24000;
        if (afuera && hora > 13000 && hora < 23000 && j.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && !Rolplay.hayFuego(j)
                && Progreso.ver(j, "abrigada_hasta") <= Progreso.segundos(j)) {
            int s = FRIO.merge(j, 1, Integer::sum);
            if (s == 30) j.displayClientMessage(Component.literal("§bEl frío te entumece. Abrigate o buscá un fuego."), false);
            if (s >= 30) j.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, true, false, true));
        } else {
            FRIO.remove(j);
        }

        if (afuera && j.isSprinting() && j.onGround() && j.getItemBySlot(EquipmentSlot.FEET).isEmpty()
                && j.getRandom().nextInt(150) == 0) {
            herir(j, Herida.CORTE);
        }
        if (Progreso.ver(j, Herida.CORTE.clave()) > 0) j.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, true, false, true));
        if (Progreso.ver(j, Herida.QUEMADURA.clave()) > 0) j.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, true, false, true));
        int golpe = Progreso.ver(j, Herida.MORETON.clave());
        if (golpe > 0) {
            Progreso.poner(j, Herida.MORETON.clave(), golpe - 1);
            j.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 40, 0, true, false, true));
        }
        if (Progreso.ver(j, Herida.TOXINA.clave()) > 0) j.addEffect(new MobEffectInstance(MobEffects.HUNGER, 40, 0, true, false, true));
    }

    public static void golpe(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer j && e.getSource().getEntity() != null && e.getAmount() >= 4) {
            herir(j, Herida.MORETON);
        }
    }

    public static void comio(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer j)) return;
        if (e.getItem().getItem() instanceof ComidaItem c && c.sucia()) herir(j, Herida.TOXINA);
        String id = BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath();
        if (id.equals("te_medicado") || id.equals("antidoto")) curar(j, Herida.TOXINA);
    }

    public static List<String> lineas(ServerPlayer j) {
        List<String> salida = new ArrayList<>();
        for (Herida h : Herida.values()) {
            if (Progreso.ver(j, h.clave()) > 0) salida.add("B|0|" + h.nombre + " (" + h.cura + ")");
        }
        int polvo = Progreso.ver(j, "polvo");
        if (polvo >= 30) salida.add("B|0|Polvo " + polvo / 10 * 10 + "% (ducha o agua)");
        return salida;
    }

    private Cuerpo() { }
}
