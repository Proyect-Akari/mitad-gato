package com.tercerimpacto.progreso;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Datos;
import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.cordura.Cordura;
import com.tercerimpacto.enemigo.Enemigo;
import com.tercerimpacto.mundo.Nave;
import com.tercerimpacto.mundo.Sitio;

/** Rango, créditos, mejoras, sincronía y estado de los sistemas de la nave. */
public final class Progreso {
    public static final Supplier<AttachmentType<Map<String, Integer>>> DATOS = Datos.TIPOS.register("progreso",
            () -> AttachmentType.<Map<String, Integer>>builder(() -> Map.of())
                    .serialize(Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("valor"))
                    .copyOnDeath()
                    .build());

    private static final String[] RANGOS = {"Civil", "Cadete", "Piloto", "Capitana", "Comandante"};
    private static final int[] UMBRAL = {0, 100, 300, 700, 1500};

    public static final String[] SISTEMAS = {"reactor", "soporte", "armamento", "hidroponia", "comunicaciones"};
    /** Segundos que tarda un sistema en pasar de 100 % a 0 %. */
    private static final int DESGASTE = 5400;

    public static int ver(ServerPlayer j, String clave) {
        return j.getData(DATOS).getOrDefault(clave, 0);
    }

    public static void poner(ServerPlayer j, String clave, int valor) {
        Map<String, Integer> copia = new HashMap<>(j.getData(DATOS));
        copia.put(clave, valor);
        j.setData(DATOS, copia);
    }

    public static void sumar(ServerPlayer j, String clave, int n) {
        poner(j, clave, ver(j, clave) + n);
    }

    public static int rango(ServerPlayer j) {
        int xp = ver(j, "xp"), r = 0;
        while (r < UMBRAL.length - 1 && xp >= UMBRAL[r + 1]) r++;
        return r;
    }

    public static String nombreRango(int r) {
        return RANGOS[r];
    }

    public static String ficha(ServerPlayer j) {
        int r = rango(j);
        return "§6" + RANGOS[r] + "§r · " + ver(j, "xp") + (r < UMBRAL.length - 1 ? "/" + UMBRAL[r + 1] : "")
                + " XP · §e" + ver(j, "creditos") + " créditos§r";
    }

    public static void premiar(ServerPlayer j, int xp, int creditos) {
        int antes = rango(j);
        sumar(j, "xp", xp);
        sumar(j, "creditos", creditos);
        if (rango(j) > antes) {
            j.displayClientMessage(Component.literal("§6Ascenso: ahora eres " + RANGOS[rango(j)] + " de WILLE."), false);
        }
    }

    public static int segundos(ServerPlayer j) {
        return (int) (j.level().getGameTime() / 20);
    }

    /** Integridad de un sistema, 0..100. */
    public static int integridad(ServerPlayer j, String sistema) {
        String clave = "sis_" + sistema;
        if (!j.getData(DATOS).containsKey(clave)) {
            // Al empezar, cada sistema está a medias.
            poner(j, clave, segundos(j) - DESGASTE * (30 + j.getRandom().nextInt(30)) / 100);
        }
        return Math.clamp(100 - (segundos(j) - ver(j, clave)) * 100L / DESGASTE, 0, 100);
    }

    public static void reparar(ServerPlayer j, String sistema) {
        poner(j, "sis_" + sistema, segundos(j));
    }

    public static boolean aBordo(ServerPlayer j) {
        return j.getY() >= Nave.ALTURA - 35 && Sitio.dentro((net.minecraft.server.level.ServerLevel) j.level(), j.blockPosition());
    }

    public static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j) || j.tickCount % 20 != 0) return;
        modificar(j, Attributes.MAX_HEALTH, "mejora_vida", ver(j, "mej_vida") * 2);
        modificar(j, Attributes.MOVEMENT_SPEED, "mejora_agil", ver(j, "mej_agil") * 0.004);
        modificar(j, Attributes.ATTACK_DAMAGE, "sincronia", ver(j, "sincro") / 20 * 0.5);
        Misiones.evento(j, "bioma:" + j.level().getBiome(j.blockPosition()).getRegisteredName(), 1);
        if (aBordo(j)) Misiones.evento(j, "accion:abordo", 1);
        Misiones.recordar(j);
        Diario.tick(j);
        if (j.tickCount % 1200 == 0 && ver(j, "mej_mente") > 0) Cordura.sumar(j, ver(j, "mej_mente"));
        if (j.tickCount % 200 == 0 && aBordo(j)) {
            for (String s : SISTEMAS) if (integridad(j, s) < 70) return;
            // Con la nave en buen estado, estar a bordo reconforta.
            j.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 220, 0, true, false, true));
        }
    }

    private static void modificar(ServerPlayer j, Holder<Attribute> atributo, String nombre, double cantidad) {
        var instancia = j.getAttribute(atributo);
        if (instancia == null) return;
        var id = TercerImpacto.id(nombre);
        var actual = instancia.getModifier(id);
        if (actual != null && actual.amount() == cantidad) return;
        instancia.removeModifier(id);
        if (cantidad != 0) {
            instancia.addTransientModifier(new AttributeModifier(id, cantidad, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /** Para que otros sistemas avisen de algo que cuenta en los encargos. */
    public static void accion(ServerPlayer j, String que) {
        Misiones.evento(j, "accion:" + que, 1);
        Diario.evento(j, que, 1);
    }

    public static void muerte(LivingDeathEvent evento) {
        if (!(evento.getSource().getEntity() instanceof ServerPlayer j)) return;
        String id = evento.getEntity().getType().toShortString();
        Misiones.evento(j, "baja:" + id, 1);
        if (evento.getEntity() instanceof net.minecraft.world.entity.monster.Enemy) Diario.evento(j, "baja", 1);
        if (!(evento.getEntity() instanceof Enemigo e)) return;
        sumar(j, "baja_" + id, 1);
        int valor = (int) e.getMaxHealth();
        premiar(j, Math.max(2, valor / 4), Math.max(1, valor / 6));
    }

    private Progreso() { }
}
