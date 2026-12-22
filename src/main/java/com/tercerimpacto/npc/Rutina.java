package com.tercerimpacto.npc;

/** Estado de la máquina de estados de cada personaje. */
public enum Rutina {
    DESCANSO, COMEDOR, TRABAJO, PATRULLA, ALERTA, ESCOLTA;

    /** Horario según la hora del mundo. */
    public static Rutina segunHora(Rol rol, long hora) {
        if (rol == Rol.GUARDIA) return PATRULLA;
        if (hora < 1000 || (hora >= 11000 && hora < 13000)) return COMEDOR;
        if (hora < 11000) return rol == Rol.RITSUKO ? TRABAJO : PATRULLA;
        if (hora < 18000) return rol == Rol.RITSUKO ? TRABAJO : PATRULLA;
        return DESCANSO;
    }
}
