package com.tercerimpacto.npc;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Datos;
import com.tercerimpacto.dialogo.Esperas;
import com.tercerimpacto.enemigo.Enemigos;
import com.tercerimpacto.mundo.Sitio;

/** Los NPC miran cómo está Akari, charlan entre ellos y la aldea tiene sus sobresaltos. */
public final class Vivencias {
    private static final String[][] CHARLAS = {
            {"¿Viste el cielo hoy? Menos rojo, juraría.", "Siempre decís lo mismo. Ojalá sea cierto."},
            {"Faltan filtros en el depósito.", "Anotalo. Si no lo anotás, no existe."},
            {"La chica gato volvió a salir sola.", "Y volvió. Eso es lo que importa."},
            {"Soñé con el mar.", "Contámelo después, que me quiero acordar de cómo era."},
            {"Ese pilar zumba raro.", "Mientras zumbe, dormimos."}};

    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.tickCount % 100 != 0 || j.isSpectator() || !j.isAlive()) return;
        ServerLevel nivel = (ServerLevel) j.level();
        var cerca = nivel.getEntitiesOfClass(Personaje.class, j.getBoundingBox().inflate(8, 4, 8),
                p -> p.isAlive() && !p.isSleeping() && p.getTarget() == null);
        if (!cerca.isEmpty()) {
            Personaje p = cerca.get(j.getRandom().nextInt(cerca.size()));
            if (!atender(j, p) && cerca.size() > 1 && Esperas.usar(j, "charla_npc", 2400)) {
                Personaje otro = cerca.get((cerca.indexOf(p) + 1) % cerca.size());
                String[] c = CHARLAS[j.getRandom().nextInt(CHARLAS.length)];
                p.getLookControl().setLookAt(otro);
                otro.getLookControl().setLookAt(p);
                decir(j, p.rol().nombre + ": " + c[0]);
                decir(j, otro.rol().nombre + ": " + c[1]);
            }
        }
        // Cada tanto algo sacude la aldea mientras ella está.
        if (Sitio.dentro(nivel, j.blockPosition()) && !j.isCreative() && j.getRandom().nextInt(60) == 0
                && Esperas.usar(j, "suceso_aldea", 18000)) {
            suceso(nivel, j, j.getRandom().nextInt(3));
        }
    }

    /** Devuelve true si el personaje decidió hacer algo por ella. */
    private static boolean atender(ServerPlayer j, Personaje p) {
        if (j.getHealth() < 10 && Esperas.usar(j, "atencion_herida", 3600)) {
            dar(j, p, com.tercerimpacto.equipo.Equipo.VENDA.get(), 2, "Estás sangrando. Tomá, vendate.");
        } else if (j.getFoodData().getFoodLevel() < 8 && Esperas.usar(j, "atencion_hambre", 3600)) {
            dar(j, p, Items.BREAD, 3, "¿Cuándo comiste por última vez? Agarrá esto.");
        } else if (j.getData(Datos.CORDURA) < 45 && Esperas.usar(j, "atencion_nervios", 4800)) {
            dar(j, p, Contenido.TE.get(), 1, "Tenés la mirada perdida. Tomá algo caliente.");
        } else {
            return false;
        }
        return true;
    }

    private static void dar(ServerPlayer j, Personaje p, Item cosa, int cuantos, String frase) {
        p.getNavigation().moveTo(j, 1.0);
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        j.getInventory().placeItemBackInInventory(new ItemStack(cosa, cuantos));
        decir(j, p.rol().nombre + ": " + frase);
    }

    static void suceso(ServerLevel nivel, ServerPlayer j, int cual) {
        if (cual == 0 && nivel.getDifficulty() != Difficulty.PEACEFUL) {
            decir(j, "§cCampana de alarma: ¡algo cruzó la muralla!");
            for (int i = 0; i < 3; i++) {
                var pos = j.blockPosition().offset(14 + i * 2, 1, 10);
                var bicho = Enemigos.ERRANTE.get().spawn(nivel, pos, EntitySpawnReason.EVENT);
                if (bicho != null) bicho.setTarget(j);
            }
        } else if (cual == 1) {
            decir(j, "§eLlegó una caravana de la estación de bombeo. Reparten provisiones.");
            j.getInventory().placeItemBackInInventory(new ItemStack(Items.BREAD, 4));
            j.getInventory().placeItemBackInInventory(new ItemStack(Contenido.FILTRO.get()));
        } else {
            decir(j, "§eAsamblea en la plaza: quieren decidir dónde va el próximo pilar.");
            Sitio.centro(nivel).ifPresent(c -> {
                List<Personaje> gente = nivel.getEntitiesOfClass(Personaje.class, j.getBoundingBox().inflate(64, 16, 64),
                        p -> !p.isSleeping() && !p.encargos().ocupado());
                for (int i = 0; i < gente.size(); i++) {
                    gente.get(i).encargos().reemplazar(List.of(new Encargo("ir", "plaza", 1, null)));
                }
            });
        }
    }

    private static void decir(ServerPlayer j, String texto) {
        j.displayClientMessage(Component.literal(texto), false);
    }

    private Vivencias() { }
}
