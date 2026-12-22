package com.tercerimpacto.npc;

/** Los personajes del mod. */
public enum Rol {
    RITSUKO("ritsuko", "Ritsuko Akagi", false, false),
    MISATO("misato", "Misato Katsuragi", true, true),
    ASUKA("asuka", "Asuka Langley", true, false),
    MARI("mari", "Mari Makinami", true, false),
    GUARDIA("guardia", "Guardia de WILLE", true, true);

    public final String id;
    public final String nombre;
    public final boolean combate;
    public final boolean vigila;

    Rol(String id, String nombre, boolean combate, boolean vigila) {
        this.id = id;
        this.nombre = nombre;
        this.combate = combate;
        this.vigila = vigila;
    }
}
