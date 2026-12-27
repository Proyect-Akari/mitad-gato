package com.tercerimpacto.rol;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredItem;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Datos;
import com.tercerimpacto.cordura.Cordura;
import com.tercerimpacto.dialogo.Esperas;
import com.tercerimpacto.npc.Habitante;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Diario;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.sistemas.ComidaItem;
import com.tercerimpacto.sistemas.CultivoBlock;
import com.tercerimpacto.sistemas.Sistemas;

/** Todo lo que sirve para meterse en el papel: objetos, gestos y lo que contestan los demás. */
public final class Rolplay {
    public static final DeferredItem<RolItem> MATE = item("mate", RolItem.Tipo.MATE);
    public static final DeferredItem<RolItem> CAMARA = item("camara_instantanea", RolItem.Tipo.CAMARA);
    public static final DeferredItem<RolItem> ARMONICA = item("armonica", RolItem.Tipo.ARMONICA);
    public static final DeferredItem<RolItem> PELUCHE = item("peluche_de_gato", RolItem.Tipo.PELUCHE);
    public static final DeferredItem<RolItem> CEPILLO = item("cepillo", RolItem.Tipo.CEPILLO);
    public static final DeferredItem<Item> FOTO = Contenido.ITEMS.registerSimpleItem("foto");

    private static final float[] MELODIA = {0.89F, 1.06F, 1.19F, 1.33F, 1.19F, 1.06F, 0.79F, 0.89F};
    private static final java.util.Map<ServerPlayer, Integer> TOCANDO = new java.util.WeakHashMap<>();

    private static DeferredItem<RolItem> item(String id, RolItem.Tipo tipo) {
        return Contenido.ITEMS.registerItem(id, p -> new RolItem(p, tipo), () -> new Item.Properties().stacksTo(1));
    }

    public static void cargar() { }

    /** Una sola vez: el celular y semillas. Los objetos de rol se ganan con los principales. */
    public static void bolso(ServerPlayer j) {
        if (Progreso.ver(j, "cel") == 0) {
            Progreso.poner(j, "cel", 1);
            if (!j.getInventory().contains(x -> x.is(Contenido.CELULAR.get()))) dar(j, new ItemStack(Contenido.CELULAR.get()));
            com.tercerimpacto.social.Mensajes.recibir(j, Rol.MISATO,
                    "Este es tu celular de WILLE. En «Mensajes» podés escribirnos; a veces tenemos cosas para vos.");
        }
        if (Progreso.ver(j, "bolso") != 0) return;
        Progreso.poner(j, "bolso", 1);
        dar(j, new ItemStack(Sistemas.SEMILLAS_LECHUGA.get(), 2));
        dar(j, new ItemStack(Sistemas.SEMILLAS_TOMATE.get(), 2));
        for (var v : Sistemas.VARIEDADES) dar(j, new ItemStack(v.semillas().get(), 2));
    }

    private static void dar(ServerPlayer j, ItemStack pila) {
        j.getInventory().placeItemBackInInventory(pila);
    }

    public static void usar(ServerPlayer j, RolItem.Tipo tipo) {
        switch (tipo) {
            case MATE -> {
                if (!Esperas.usar(j, "mate", 600)) {
                    decir(j, "La yerba está lavada. Dale un rato.");
                    return;
                }
                sonar(j, SoundEvents.GENERIC_DRINK.value(), 1.2F);
                vapor(j, ParticleTypes.CAMPFIRE_COSY_SMOKE, 2);
                Cordura.sumar(j, 8);
                decir(j, "Amargo y caliente. Por un momento el mundo se queda quieto.");
                comentar(j, "¿Y el mate no se convida?");
                Diario.evento(j, "mate", 1);
            }
            case CAMARA -> {
                if (!Esperas.usar(j, "foto", 400)) {
                    decir(j, "La foto anterior todavía se está revelando.");
                    return;
                }
                List<String> salen = new ArrayList<>();
                for (PathfinderMob m : cerca(j, 8)) salen.add(nombre(m));
                var foto = new ItemStack(FOTO.get());
                foto.set(DataComponents.CUSTOM_NAME, Component.literal("Foto · día " + (j.level().getDayTime() / 24000 + 1)
                        + (salen.isEmpty() ? " · el paisaje" : " · con " + String.join(", ", salen.subList(0, Math.min(3, salen.size()))))));
                dar(j, foto);
                sonar(j, SoundEvents.DISPENSER_DISPENSE, 1.6F);
                vapor(j, ParticleTypes.END_ROD, 12);
                if (!salen.isEmpty()) comentar(j, "¡Avisá antes! Salí con los ojos cerrados.");
                Diario.evento(j, "foto", 1);
                com.tercerimpacto.social.Archivo.foto(j);
            }
            case ARMONICA -> {
                if (TOCANDO.containsKey(j)) return;
                TOCANDO.put(j, 0);
                if (Esperas.usar(j, "armonica", 1200)) Cordura.sumar(j, 8);
                decir(j, "Tocás algo que no sabías que recordabas.");
                comentar(j, "...Seguí. Hacía mucho que no sonaba nada lindo.");
                Diario.evento(j, "armonica", 1);
            }
            case PELUCHE -> {
                sonar(j, SoundEvents.WOOL_PLACE, 0.9F);
                vapor(j, ParticleTypes.HEART, 4);
                if (Esperas.usar(j, "peluche", 1200)) Cordura.sumar(j, 6);
                decir(j, "Tiene una oreja descosida. No importa.");
                Diario.evento(j, "peluche", 1);
            }
            case CEPILLO -> {
                sonar(j, SoundEvents.CAT_PURREOW, 1.0F);
                if (Esperas.usar(j, "cepillo", 1200)) Cordura.sumar(j, 5);
                decir(j, j.getData(Datos.ES_GATO) ? "Orejas, pelo y cola en orden. Se te escapa un ronroneo."
                        : "Te desenredás el pelo con paciencia.");
                Diario.evento(j, "cepillo", 1);
            }
        }
    }

    /** La melodía suena nota a nota. */
    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.tickCount % 6 != 0) return;
        Integer n = TOCANDO.get(j);
        if (n == null) return;
        sonar(j, SoundEvents.NOTE_BLOCK_FLUTE.value(), MELODIA[n]);
        vapor(j, ParticleTypes.NOTE, 1);
        if (n + 1 >= MELODIA.length) TOCANDO.remove(j);
        else TOCANDO.put(j, n + 1);
    }

    /** Gestos sobre una persona. true si hubo reacción. */
    public static boolean gesto(ServerPlayer j, PathfinderMob npc) {
        ItemStack mano = j.getMainHandItem();
        String clave = npc instanceof Personaje p ? p.rol().id : ((Habitante) npc).oficio().id;
        boolean nuevo = Esperas.usar(j, "gesto:" + clave + ":" + (mano.isEmpty() ? "s" : "o"), 600);
        if (mano.isEmpty() && j.isShiftKeyDown()) {
            int honor = com.tercerimpacto.social.Honor.nivel(j);
            responder(j, npc, honor == 0 ? "...No me saludes." : honor == 1 ? "Ajá. Hola."
                    : confianza(j, npc) > 40 || honor == 4 ? "Vení acá. ...Listo, ya está, no lo cuentes." : "Hola, Akari. Qué bueno verte en pie.");
            corazones(j, npc);
            if (nuevo) {
                subir(j, npc, 1);
                if (Esperas.usar(j, "honor_saludo", 2400)) com.tercerimpacto.social.Honor.sumar(j, 1, "saludaste");
                Diario.evento(j, "saludo", 1);
            }
        } else if (mano.is(ItemTags.SMALL_FLOWERS)) {
            if (!j.isCreative()) mano.shrink(1);
            responder(j, npc, npc instanceof Personaje p && p.rol() == Rol.ASUKA ? "¿Una flor? ¡Qué cursi! ...Dámela igual."
                    : "¿Para mí? No veía una de estas desde antes.");
            corazones(j, npc);
            if (nuevo) {
                subir(j, npc, 3);
                com.tercerimpacto.social.Honor.sumar(j, 2, "un gesto amable");
            }
            Diario.evento(j, "flor", 1);
        } else if (mano.is(MATE.get())) {
            responder(j, npc, "Gracias. Está lavado, pero se agradece.");
            sonar(j, SoundEvents.GENERIC_DRINK.value(), 0.9F);
            if (nuevo) subir(j, npc, 2);
            Diario.evento(j, "mate", 1);
        } else if (mano.getItem() instanceof ComidaItem comida && comida.sucia()) {
            responder(j, npc, "¡Eso tiene tierra roja! Lavalo en el tanque antes de acercármelo.");
        } else if (mano.getItem() instanceof ComidaItem || mano.is(Contenido.NARANJA.get())) {
            responder(j, npc, "¿La cultivaste vos? Huele a verdad. Buen trabajo.");
            corazones(j, npc);
            if (nuevo) {
                subir(j, npc, 2);
                j.giveExperiencePoints(8);
            }
            Diario.evento(j, "mostrar", 1);
        } else if (mano.is(FOTO.get())) {
            responder(j, npc, "Guardala bien. Algún día vamos a querer acordarnos de esto.");
            if (nuevo) subir(j, npc, 2);
        } else {
            return false;
        }
        return true;
    }

    /** La agricultora reparte un sobre por día. */
    public static boolean semillas(ServerPlayer j, Habitante h) {
        int hoy = (int) (j.level().getDayTime() / 24000) + 1;
        if (!j.getMainHandItem().isEmpty() || h.oficio() != com.tercerimpacto.npc.Oficio.AGRICULTORA
                || Progreso.ver(j, "sobre") == hoy) return false;
        Progreso.poner(j, "sobre", hoy);
        var v = Sistemas.VARIEDADES.get(j.getRandom().nextInt(Sistemas.VARIEDADES.size()));
        dar(j, new ItemStack(v.semillas().get(), 3));
        responder(j, h, "Separé unas semillas para vos. Bandeja, luz violeta y paciencia.");
        return true;
    }

    private static int confianza(ServerPlayer j, PathfinderMob npc) {
        return npc instanceof Personaje p ? p.relacion(j).confianza : 0;
    }

    private static void subir(ServerPlayer j, PathfinderMob npc, int n) {
        if (npc instanceof Personaje p) p.relacion(j).confiar(n);
    }

    private static String nombre(PathfinderMob m) {
        return m instanceof Personaje p ? p.rol().nombre : ((Habitante) m).oficio().nombre;
    }

    private static List<PathfinderMob> cerca(ServerPlayer j, int radio) {
        return j.level().getEntitiesOfClass(PathfinderMob.class, j.getBoundingBox().inflate(radio),
                m -> m instanceof Personaje || m instanceof Habitante);
    }

    private static void comentar(ServerPlayer j, String texto) {
        var gente = cerca(j, 8);
        if (gente.isEmpty()) return;
        var quien = gente.get(j.getRandom().nextInt(gente.size()));
        quien.getLookControl().setLookAt(j);
        responder(j, quien, texto);
    }

    private static void responder(ServerPlayer j, PathfinderMob npc, String texto) {
        npc.getLookControl().setLookAt(j);
        npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        j.displayClientMessage(Component.literal(nombre(npc) + ": " + texto), false);
    }

    private static void corazones(ServerPlayer j, PathfinderMob npc) {
        ((ServerLevel) j.level()).sendParticles(ParticleTypes.HEART, npc.getX(), npc.getY() + 2.1, npc.getZ(), 3, 0.3, 0.2, 0.3, 0);
    }

    private static void decir(ServerPlayer j, String texto) {
        j.displayClientMessage(Component.literal("§7" + texto), true);
    }

    private static void sonar(ServerPlayer j, SoundEvent sonido, float tono) {
        j.level().playSound(null, j.blockPosition(), sonido, SoundSource.PLAYERS, 0.8F, tono);
    }

    private static void vapor(ServerPlayer j, net.minecraft.core.particles.SimpleParticleType tipo, int n) {
        ((ServerLevel) j.level()).sendParticles(tipo, j.getX(), j.getY() + 1.8, j.getZ(), n, 0.4, 0.2, 0.4, 0.01);
    }

    public static boolean hayFuego(ServerPlayer j) {
        return BlockPos.betweenClosedStream(j.blockPosition().offset(-3, -1, -3), j.blockPosition().offset(3, 1, 3))
                .anyMatch(p -> {
                    var s = j.level().getBlockState(p);
                    return s.is(Contenido.BRASERO.get()) || s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT);
                });
    }

    public static void calentarse(ServerPlayer j) {
        if (Esperas.usar(j, "fuego", 1200)) Cordura.sumar(j, 10);
        decir(j, "El calor te sube por las manos. Respirás hondo.");
        vapor(j, ParticleTypes.HEART, 2);
        Diario.evento(j, "fuego", 1);
    }

    public static void sembrar(BlockEvent.EntityPlaceEvent e) {
        if (e.getEntity() instanceof ServerPlayer j && e.getPlacedBlock().getBlock() instanceof CultivoBlock) {
            Diario.evento(j, "plantar", 1);
        }
    }

    public static void cosechar(BlockEvent.BreakEvent e) {
        if (e.getPlayer() instanceof ServerPlayer j && e.getState().getBlock() instanceof CultivoBlock c && c.isMaxAge(e.getState())) {
            Diario.evento(j, "cosechar", 1);
        }
    }

    private Rolplay() { }
}
