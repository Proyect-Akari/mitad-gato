package com.tercerimpacto.social;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.tercerimpacto.enemigo.Enemigos;
import com.tercerimpacto.equipo.Equipo;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;

/** Contratos sin fin por radio. Suben de nivel, pagan mejor y destapan registros perdidos. */
public final class Contratos {
    private enum Tipo {
        COSECHA("Abastecer la bodega", "cosechar", "Cosechá para llenar la bodega."),
        PURGA("Limpiar la ruta", "baja", "Hay cosas rondando la ruta. Despejala."),
        SIEMBRA("Ampliar los cultivos", "plantar", "Hace falta sembrar más."),
        LAVADO("Lotes para el hospital", "lavar", "El hospital pide verdura limpia."),
        SENAL("Señal codificada", "", "Capté una señal. Seguí el humo y aguantá lo que aparezca."),
        BOVEDA("Asegurar la bóveda", "", "Encontramos una bóveda botánica. Llegá y defendela un minuto."),
        ESCOLTA("Escolta a un civil", "", "Hay alguien varado. Andá al humo y traelo a la aldea."),
        RESCATE("Rescatar al técnico", "", "Un técnico quedó atrapado. Llegá y sacale los bichos de encima.");

        final String titulo;
        final String evento;
        final String mensaje;

        Tipo(String titulo, String evento, String mensaje) {
            this.titulo = titulo;
            this.evento = evento;
            this.mensaje = mensaje;
        }
    }

    private static final String[] REGISTROS = {
            "Turno 1. Sacamos la primera tierra limpia en catorce años. Nadie quiso irse a dormir.",
            "Inventario: cuarenta semillas viables. Anoté cada una con el nombre de alguien.",
            "La doctora Akagi pidió una cuna para el laboratorio. No explicó para quién.",
            "Misato firmó el traslado sin leerlo. Después lo leyó tres veces.",
            "La piloto de la unidad roja dejó comida en una puerta y se fue antes de que abrieran.",
            "Mari canta en la radio de madrugada. Los guardias fingen que es interferencia.",
            "Se oyeron maullidos en los conductos del nivel tres. Cerramos el informe como 'gato'.",
            "El mar no huele a nada. Eso es lo que más asusta a los chicos.",
            "Plantamos un naranjo junto al embalse. Si prende, hay fiesta.",
            "Campo L estable por primera vez. Alguien lloró en la sala de control.",
            "Si estás leyendo esto, los pilares aguantaron. Regá de nuestra parte.",
            "Para Akari: no tenés que salvar todo. Alcanza con que vuelvas a cenar."};

    private static final Map<ServerPlayer, Integer> ESPERA = new WeakHashMap<>();

    private static Tipo actual(ServerPlayer j) {
        int t = Progreso.ver(j, "con_tipo");
        return t > 0 && t <= Tipo.values().length ? Tipo.values()[t - 1] : null;
    }

    public static int nivel(ServerPlayer j) {
        return Math.min(10, 1 + Progreso.ver(j, "con_total") / 3);
    }

    public static int cuantos() {
        return Tipo.values().length;
    }

    private static int meta(ServerPlayer j, Tipo t) {
        int n = nivel(j);
        return switch (t) {
            case COSECHA, SIEMBRA -> 6 + 2 * n;
            case PURGA -> 4 + n;
            case LAVADO -> 1 + n / 2;
            case SENAL -> 2 + n / 2;
            case BOVEDA -> 60;
            case ESCOLTA -> 1;
            case RESCATE -> 3 + n / 2;
        };
    }

    public static void pedir(ServerPlayer j) {
        Tipo t = actual(j);
        if (t != null) {
            Mensajes.recibir(j, Rol.MISATO, "Ya tenés uno: " + t.titulo + ". Escribime «abandonar» si no podés.");
            return;
        }
        empezar(j, j.getRandom().nextInt(cuantos()));
    }

    public static void abandonar(ServerPlayer j) {
        if (actual(j) == null) return;
        Progreso.poner(j, "con_tipo", 0);
        ESPERA.put(j, 0);
        Mensajes.recibir(j, Rol.MISATO, "Anotado. Sin reproches, ya saldrá otro.");
    }

    public static void empezar(ServerPlayer j, int cual) {
        Tipo t = Tipo.values()[cual];
        Progreso.poner(j, "con_tipo", cual + 1);
        Progreso.poner(j, "con_hecho", 0);
        Progreso.poner(j, "con_fase", 0);
        if (conLugar(t)) {
            double angulo = j.getRandom().nextDouble() * Math.PI * 2;
            int lejos = 70 + nivel(j) * 20 + j.getRandom().nextInt(60);
            Progreso.poner(j, "con_x", j.getBlockX() + (int) (Math.cos(angulo) * lejos));
            Progreso.poner(j, "con_z", j.getBlockZ() + (int) (Math.sin(angulo) * lejos));
        }
        Mensajes.recibir(j, Rol.MISATO, "Contrato nivel " + nivel(j) + ": " + t.titulo + ". " + t.mensaje);
    }

    public static void tick(ServerPlayer j) {
        if (j.isSpectator()) return;
        Tipo t = actual(j);
        if (t == null) {
            // Uno nuevo cada cinco minutos de calma.
            if (!j.isCreative() && ESPERA.merge(j, 1, Integer::sum) >= com.tercerimpacto.Ajustes.MINUTOS_CONTRATO.get() * 60) {
                ESPERA.put(j, 0);
                pedir(j);
            }
            return;
        }
        if (!conLugar(t)) return;
        ServerLevel nivel = (ServerLevel) j.level();
        int x = Progreso.ver(j, "con_x"), z = Progreso.ver(j, "con_z");
        int fase = Progreso.ver(j, "con_fase");
        double dx = x - j.getX(), dz = z - j.getZ(), lejos = Math.sqrt(dx * dx + dz * dz);
        if (fase == 0) {
            nivel.sendParticles(j, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, x + 0.5, j.getY() + 8, z + 0.5, 6, 0.3, 4, 0.3, 0.01);
            if (lejos < 8) {
                Progreso.poner(j, "con_fase", 1);
                if (t == Tipo.ESCOLTA) {
                    civil(j, nivel);
                    return;
                }
                if (t == Tipo.RESCATE) civil(j, nivel);
                j.displayClientMessage(Component.literal("§cAlgo se mueve entre la sal. Preparate."), false);
                invocar(j, nivel, meta(j, t));
            }
        } else if (t == Tipo.ESCOLTA) {
            var h = CIVILES.get(j);
            if (h == null || !h.isAlive()) {
                civil(j, nivel);
                return;
            }
            if (h.distanceTo(j) > 3) h.getNavigation().moveTo(j, 0.9);
            var centro = com.tercerimpacto.mundo.Sitio.centro(nivel);
            if (centro.isPresent() && h.blockPosition().distSqr(centro.get().atY(h.getBlockY())) < 30 * 30) cumplir(j);
        } else if (t == Tipo.BOVEDA && lejos < 16) {
            Progreso.sumar(j, "con_hecho", 1);
            int s = Progreso.ver(j, "con_hecho");
            nivel.sendParticles(j, ParticleTypes.HAPPY_VILLAGER, true, true, x + 0.5, j.getY() + 1, z + 0.5, 12, 3, 1, 3, 0);
            if (s % 20 == 0 && s < 60) invocar(j, nivel, 1 + nivel(j) / 3);
            if (s >= 60) cumplir(j);
        }
    }

    private static final Map<ServerPlayer, com.tercerimpacto.npc.Habitante> CIVILES = new WeakHashMap<>();

    private static boolean conLugar(Tipo t) {
        return t == Tipo.SENAL || t == Tipo.BOVEDA || t == Tipo.ESCOLTA || t == Tipo.RESCATE;
    }

    private static void civil(ServerPlayer j, ServerLevel nivel) {
        var h = com.tercerimpacto.Contenido.HABITANTE.get().create(nivel, EntitySpawnReason.EVENT);
        if (h == null) return;
        BlockPos p = j.blockPosition().offset(2, 0, 0);
        h.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        h.asignar(com.tercerimpacto.npc.Oficio.TECNICO, p, -1);
        nivel.addFreshEntity(h);
        CIVILES.put(j, h);
        j.displayClientMessage(Component.literal("§7«Menos mal que viniste.»"), false);
    }

    private static void invocar(ServerPlayer j, ServerLevel nivel, int n) {
        for (int i = 0; i < n; i++) {
            double a = j.getRandom().nextDouble() * Math.PI * 2;
            int x = (int) Math.floor(j.getX() + Math.cos(a) * 10), z = (int) Math.floor(j.getZ() + Math.sin(a) * 10);
            BlockPos p = com.tercerimpacto.mundo.Sitio.suelo(nivel, x, z, j.getBlockY() + 24);
            var tipo = nivel(j) >= 4 && i % 2 == 1 ? Enemigos.RASTRERO.get() : Enemigos.ERRANTE.get();
            tipo.spawn(nivel, p, EntitySpawnReason.EVENT);
        }
    }

    public static void evento(ServerPlayer j, String que, int n) {
        Tipo t = actual(j);
        if (t == null) return;
        boolean senal = (t == Tipo.SENAL || t == Tipo.RESCATE) && que.equals("baja") && Progreso.ver(j, "con_fase") == 1;
        if (!senal && !t.evento.equals(que)) return;
        Progreso.sumar(j, "con_hecho", n);
        if (Progreso.ver(j, "con_hecho") >= meta(j, t)) cumplir(j);
    }

    private static void cumplir(ServerPlayer j) {
        Tipo t = actual(j);
        int n = nivel(j);
        Progreso.poner(j, "con_tipo", 0);
        ESPERA.put(j, 0);
        Progreso.sumar(j, "con_total", 1);
        int total = Progreso.ver(j, "con_total");
        dar(j, new ItemStack(Items.IRON_INGOT, 2 + n));
        dar(j, new ItemStack(Items.BONE_MEAL, 4 + n));
        if (t == Tipo.SENAL || t == Tipo.BOVEDA) {
            dar(j, new ItemStack(Items.GOLD_INGOT, 1 + n / 2));
            dar(j, new ItemStack(Equipo.CARCASA.get(), 1 + n / 3));
        }
        if (total % 5 == 0) dar(j, new ItemStack(Items.DIAMOND, 1 + n / 4));
        Progreso.premiar(j, 25 + 10 * n, 20 + 10 * n);
        j.giveExperiencePoints(20 + 10 * n);
        Honor.sumar(j, 2, "contrato cumplido");
        j.level().playSound(null, j.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.9F);
        Mensajes.recibir(j, Rol.MISATO, "Contrato cumplido: " + t.titulo + ". Van " + total + ".");
        if (total % 2 == 0 && total / 2 <= REGISTROS.length) {
            j.displayClientMessage(Component.literal("§6Registro perdido " + total / 2 + "/" + REGISTROS.length
                    + ": §f§o" + REGISTROS[total / 2 - 1]), false);
        }
        if (nivel(j) > n) j.displayClientMessage(Component.literal("§a¡Tus contratos suben a nivel " + nivel(j) + "!"), false);
    }

    private static void dar(ServerPlayer j, ItemStack pila) {
        j.getInventory().placeItemBackInInventory(pila);
    }

    /** Repasar los registros ya encontrados. */
    public static void leer(ServerPlayer j) {
        int n = Math.min(REGISTROS.length, Progreso.ver(j, "con_total") / 2);
        if (n == 0) j.displayClientMessage(Component.literal("§7Todavía no encontraste ningún registro. Cumplí contratos."), false);
        for (int i = 0; i < n; i++) j.displayClientMessage(Component.literal("§6" + (i + 1) + ". §f§o" + REGISTROS[i]), false);
    }

    public static List<String> lineas(ServerPlayer j) {
        Tipo t = actual(j);
        if (t == null) return List.of();
        String avance;
        if (conLugar(t) && Progreso.ver(j, "con_fase") == 0) {
            double dx = Progreso.ver(j, "con_x") - j.getX(), dz = Progreso.ver(j, "con_z") - j.getZ();
            String rumbo = (Math.abs(dz) > Math.abs(dx) / 2 ? dz < 0 ? "N" : "S" : "")
                    + (Math.abs(dx) > Math.abs(dz) / 2 ? dx < 0 ? "O" : "E" : "");
            avance = " " + (int) Math.sqrt(dx * dx + dz * dz) / 5 * 5 + " m " + rumbo;
        } else {
            avance = " " + Progreso.ver(j, "con_hecho") + "/" + meta(j, t);
        }
        return List.of("K|0|" + t.titulo + avance);
    }

    private Contratos() { }
}
