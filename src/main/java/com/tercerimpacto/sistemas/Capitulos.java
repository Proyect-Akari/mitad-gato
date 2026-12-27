package com.tercerimpacto.sistemas;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.tercerimpacto.campo.CampoLData;
import com.tercerimpacto.progreso.Progreso;

/** Los cinco capítulos, que avanzan por lo que Akari va logrando. */
public final class Capitulos {
    public static final String[] NOMBRES = {"Capítulo 0 · Ermitaña", "Capítulo 1 · A bordo del Wunder",
            "Capítulo 2 · El invernadero", "Capítulo 3 · El cuaderno", "Capítulo 4 · Reconstrucción"};
    public static final String[] METAS = {
            "Sobrevivir en el puesto y subir al AAA Wunder.",
            "Cultivar, lavar un lote y mostrar verdura limpia a Ritsuko, Misato, Asuka o Mari.",
            "Mostrar el cuaderno a Ritsuko, Asuka o Mari.",
            "Mantener tres Pilares Anti-L activos.",
            "Purificar el valle: sin final, a tu ritmo."};

    static void tick(ServerPlayer j) {
        int c = Progreso.ver(j, "capitulo");
        boolean cumplido = switch (c) {
            case 0 -> Progreso.aBordo(j);
            case 1 -> Progreso.ver(j, "moral") > 0;
            case 2 -> Progreso.ver(j, "cuaderno_ritsuko") + Progreso.ver(j, "cuaderno_asuka") + Progreso.ver(j, "cuaderno_mari") > 0;
            case 3 -> CampoLData.de((ServerLevel) j.level()).lista().size() >= 3;
            default -> false;
        };
        if (!cumplido) return;
        Progreso.poner(j, "capitulo", c + 1);
        Progreso.premiar(j, 100, 80);
        com.tercerimpacto.social.Archivo.respaldar(j, c + 1);
        j.displayClientMessage(Component.literal("§6" + NOMBRES[c + 1]), false);
        j.displayClientMessage(Component.literal("§7" + METAS[c + 1]), false);
    }

    private Capitulos() { }
}
