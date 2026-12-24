package com.tercerimpacto.npc;

/** Gente que puede recibir encargos: personajes con nombre y habitantes. */
public interface Trabajador {
    Encargos encargos();

    String nombreVisible();

    Oficio oficioVisible();
}
