package com.tercerimpacto.npc;

/** Estado de la máquina de estados de cada personaje. */
public enum Rutina {
    DESCANSO, COMEDOR, TRABAJO, PATRULLA, ALERTA, ESCOLTA, DORMIR;

    /** Horario según la hora del mundo (0 = 06:00). */
    public static Rutina segunHora(Rol rol, long hora) {
        // La guardia hace el turno de noche y duerme de día.
        if (rol == Rol.GUARDIA) return hora >= 1500 && hora < 9000 ? DORMIR : PATRULLA;
        if (hora >= 23500 || hora < 1000) return COMEDOR;
        if (hora < 6000) return TRABAJO;
        if (hora < 7000) return COMEDOR;
        if (hora < 10000) return rol == Rol.RITSUKO ? TRABAJO : PATRULLA;
        if (hora < 12000) return TRABAJO;
        if (hora < 13500) return COMEDOR;
        if (hora < 14500) return DESCANSO;
        return DORMIR;
    }
}
