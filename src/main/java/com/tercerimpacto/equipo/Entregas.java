package com.tercerimpacto.equipo;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import com.tercerimpacto.sistemas.Sistemas;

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
        if ((mano.getItem() instanceof com.tercerimpacto.sistemas.ComidaItem c && !c.sucia() || mano.is(Contenido.NARANJA.get()))
                && (rol == Rol.RITSUKO || rol == Rol.MISATO || rol == Rol.ASUKA || rol == Rol.MARI)
                && Progreso.ver(j, "moral") == 0) {
            if (!j.isCreative()) mano.shrink(1);
            decir(j, rol, "¿Esto es fresco? ...Que lo sirvan en el comedor. Hace años que no veían algo así.");
            j.displayClientMessage(Component.literal("§aLa moral de la nave sube."), false);
            Progreso.poner(j, "moral", 1);
            for (Personaje otro : ((net.minecraft.server.level.ServerLevel) j.level()).getEntitiesOfClass(Personaje.class,
                    j.getBoundingBox().inflate(256))) {
                otro.relacion(j).confianza += 8;
            }
            Progreso.premiar(j, 120, 100);
            com.tercerimpacto.progreso.Diario.evento(j, "mostrar", 1);
            return true;
        }
        // Una vez que demostró el procedimiento, el equipo de Ritsuko procesa lotes grandes.
        boolean sucia = mano.getItem() instanceof com.tercerimpacto.sistemas.ComidaItem s && s.sucia();
        if (sucia && rol == Rol.RITSUKO && Progreso.ver(j, "lotes") > 0 && mano.getCount() >= 16) {
            var receta = com.tercerimpacto.sistemas.Lavado.de(((net.minecraft.server.level.ServerLevel) j.level()).getServer(), mano.getItem());
            if (receta == null) return false;
            int lotes = (mano.getCount() + 15) / 16;
            int carbon = lotes * receta.carbon();
            if (j.getInventory().countItem(net.minecraft.world.item.Items.CHARCOAL) < carbon) {
                decir(j, rol, "Mi equipo lo hace, pero traeme " + carbon + " de carbón vegetal.");
                return true;
            }
            ArmaItem.sacar(j, net.minecraft.world.item.Items.CHARCOAL, carbon);
            int cuantos = mano.getCount();
            mano.shrink(cuantos);
            j.getInventory().placeItemBackInInventory(new ItemStack(receta.salida(), cuantos));
            decir(j, rol, "Siguiendo tu procedimiento. Listo, " + cuantos + " limpios.");
            return true;
        }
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
        return com.tercerimpacto.rol.Rolplay.gesto(j, p);
    }

    private static void decir(ServerPlayer j, Rol rol, String texto) {
        j.displayClientMessage(Component.literal(rol.nombre + ": " + texto), false);
    }

    private Entregas() { }
}
