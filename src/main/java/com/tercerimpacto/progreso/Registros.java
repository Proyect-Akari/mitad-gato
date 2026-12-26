package com.tercerimpacto.progreso;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.enemigo.Enemigos;
import com.tercerimpacto.mundo.Hallazgos;

/** Las cajas negras: cada sitio guarda un pedazo de lo que pasó en estos catorce años. */
public final class Registros {
    private static final String[][] TEXTOS = {
        {"«Convoy 3. Llevamos semillas y filtros a la aldea. Si no llegamos, que alguien venga a buscarlos.»",
         "«La radio repite nuestra propia voz con un día de atraso. La comandante ordenó no contestar.»",
         "«Kilómetro 40. El conductor dice que la carretera era más corta ayer.»"},
        {"«Somos cinco. La nena pregunta de qué color era el cielo. Le dije azul y no me creyó.»",
         "«Vimos pasar la nave. Encendimos fuego pero no bajó. Mañana caminamos hacia donde fue.»",
         "«Si encontrás esto: hervir el agua no alcanza. La sal roja la limpia un poco.»"},
        {"«La unidad dejó de responder con la piloto afuera. La mano siguió moviéndose tres horas.»",
         "«No la toquen. El registro interno todavía marca pulso cada catorce minutos.»",
         "«Orden de WILLE: dejarla donde cayó. Nadie quiso firmarla.»"},
        {"«Torre 7. Patrón azul al este. Repito, patrón azul. ¿Queda alguien escuchando?»",
         "«Capté una canción de antes. La dejé sonar toda la noche. No la denuncien.»",
         "«Las señales de la aldea llegan bien. Mientras haya señal, hay gente.»"},
        {"«R. Akagi, notas de campo. La tierra responde al agente neutralizador. Hay margen. Poco.»",
         "«Muestra 14: el cristal crece hacia donde hay personas. No encuentro explicación.»",
         "«Mi hija dibujó un árbol con hojas. Nunca vio uno. Voy a conseguirle uno.»"},
        {"«Perdemos altura. No es el motor: el suelo está subiendo.»",
         "«Aterrizamos sin instrumentos. Los tres salimos caminando. Contamos cuatro.»",
         "«Carga entregada a medias. Lo que falta está en la cola, si la encuentran.»"},
        {"«Bóveda 2. Las semillas aguantan si nadie abre la puerta más de un minuto.»",
         "«Los esquejes de naranjo brotaron a oscuras. No sé si eso es bueno.»",
         "«Sellamos con 400 variedades. Que quien abra sepa cuidarlas.»"},
        {"«La bomba tres todavía funciona. El agua sale clara, pero canta.»",
         "«Turno de noche. Nivel del embalse estable. Algo respira abajo.»",
         "«Sin carbón activado no entreguen ni un litro a la aldea.»"},
        {"«Orden: nadie pasa sin placa. No ha pasado nadie en ocho meses.»",
         "«El relevo no llegó. Nos repartimos las raciones y seguimos vigilando.»",
         "«Vimos a una nena con orejas cruzando de noche. No disparamos.»"},
        {"«No tenemos los cuerpos. Pusimos una estaca por cada nombre que recordamos.»",
         "«Si venís, encendé una vela. No hace falta que los hayas conocido.»",
         "«El cielo estaba rojo ese día también. Ya casi nadie lo recuerda azul.»"}
    };

    public static boolean leido(ServerPlayer j, Hallazgos.Hallazgo h) {
        return Progreso.ver(j, clave(h.cx(), h.cz())) > 0;
    }

    private static String clave(int cx, int cz) {
        return "h_" + cx + "_" + cz;
    }

    public static void leer(ServerPlayer j, net.minecraft.core.BlockPos caja) {
        ServerLevel nivel = (ServerLevel) j.level();
        var h = Hallazgos.en(nivel, Math.floorDiv(caja.getX(), Hallazgos.CELDA), Math.floorDiv(caja.getZ(), Hallazgos.CELDA));
        int tipo = h.map(x -> x.tipo().ordinal()).orElse(0);
        String clave = clave(Math.floorDiv(caja.getX(), Hallazgos.CELDA), Math.floorDiv(caja.getZ(), Hallazgos.CELDA));
        String[] textos = TEXTOS[tipo];
        String texto = textos[Math.floorMod(caja.getX() * 31 + caja.getZ(), textos.length)];
        j.displayClientMessage(Component.literal("§6[Caja negra] §r" + texto), false);
        if (Progreso.ver(j, clave) > 0) return;
        Progreso.poner(j, clave, 1);
        Progreso.sumar(j, "hallazgos", 1);
        int n = Progreso.ver(j, "hallazgos");
        Progreso.premiar(j, 40, 30);
        Progreso.accion(j, "hallazgo");
        nivel.playSound(null, caja, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 0.6F);
        j.displayClientMessage(Component.literal("Registro recuperado (" + n + " en total) · +40 XP, +30 créditos"), false);
        switch (n) {
            case 3 -> premio(j, "Archivo abierto", new ItemStack(Contenido.ESQUEJE.get(), 2), new ItemStack(Contenido.NEUTRALIZADOR.get(), 8));
            case 7 -> premio(j, "Cartógrafa del páramo", new ItemStack(Items.DIAMOND, 4), new ItemStack(Contenido.TE.get(), 4));
            case 12 -> premio(j, "Memoria de WILLE", new ItemStack(Items.NETHERITE_INGOT), new ItemStack(Contenido.INSIGNIA.get()));
            default -> { }
        }
        // Algo estaba esperando junto a los restos.
        if (tipo == Hallazgos.Tipo.UNIDAD.ordinal() && !j.isCreative()) {
            for (int i = -1; i <= 1; i += 2) Enemigos.ERRANTE.get().spawn(nivel, caja.offset(i * 7, 0, 4), EntitySpawnReason.EVENT);
            j.displayClientMessage(Component.literal("§cLa arena se mueve alrededor de la mano..."), false);
        }
    }

    private static void premio(ServerPlayer j, String titulo, ItemStack... cosas) {
        for (ItemStack s : cosas) j.getInventory().placeItemBackInInventory(s);
        j.displayClientMessage(Component.literal("§6Logro de exploración: " + titulo), false);
    }

    private Registros() { }
}
