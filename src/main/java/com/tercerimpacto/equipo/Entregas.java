package com.tercerimpacto.equipo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.cordura.Cordura;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;

/** Cosas que cambian algo cuando llegan a las manos de alguien. */
public final class Entregas {
    /** true si el personaje reaccionó al objeto que Akari le muestra. */
    public static boolean mostrar(ServerPlayer j, Personaje p) {
        ItemStack mano = j.getMainHandItem();
        Rol rol = p.rol();
        if (mano.is(Equipo.MEMORIA.get()) && rol == Rol.RITSUKO) {
            if (!j.isCreative()) mano.shrink(1);
            decir(j, rol, "El sello está borrado, pero reconozco el formato... Recuperé una receta. Tomá, no preguntes.");
            j.getInventory().placeItemBackInInventory(new ItemStack(Equipo.PERFORANTES.get(), 6));
            j.getInventory().placeItemBackInInventory(new ItemStack(Contenido.TE.get(), 2));
            Progreso.sumar(j, "memorias", 1);
            Progreso.premiar(j, 80, 60);
            return true;
        }
        if (mano.is(Contenido.CUADERNO.get()) && (rol == Rol.RITSUKO || rol == Rol.ASUKA || rol == Rol.MARI)) {
            String clave = "cuaderno_" + rol.id;
            boolean primera = Progreso.ver(j, clave) == 0;
            decir(j, rol, switch (rol) {
                case RITSUKO -> primera ? "...Guardaste mis notas. Esa letra es la mía. Sentate, hay cosas que te debo."
                        : "Seguí escribiendo. Yo dejé de hacerlo demasiado pronto.";
                case ASUKA -> primera ? "¿Por qué me mostrás esto? ...Idiota. No estás tan sola como escribís."
                        : "No pienso leer más. Bueno, una página.";
                default -> primera ? "Ajá, secretos de gatita. Tranquila, yo también tengo los míos."
                        : "¿Hay un dibujo mío? Debería haber un dibujo mío.";
            });
            if (primera) {
                Progreso.poner(j, clave, 1);
                p.relacion(j).confianza += 10;
                Cordura.sumar(j, 15);
            }
            return true;
        }
        return false;
    }

    private static void decir(ServerPlayer j, Rol rol, String texto) {
        j.displayClientMessage(Component.literal(rol.nombre + ": " + texto), false);
    }

    private Entregas() { }
}
