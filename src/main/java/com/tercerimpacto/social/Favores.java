package com.tercerimpacto.social;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.rol.Rolplay;

/** Los encargos de los principales: así se consiguen los objetos de rol. */
public final class Favores {
    /** evento null = hay que entregar "cuantos" del objeto "pide". */
    private record Favor(Rol rol, String evento, Item pide, int cuantos, Supplier<? extends Item> premio, String resumen,
            String pedido, String gracias) { }

    private static List<Favor> todos() {
        return List.of(
                new Favor(Rol.MISATO, null, Items.WHEAT, 6, Rolplay.MATE, "Llevarle 6 trigos a Misato",
                        "Tengo un mate guardado desde antes del Impacto. Traeme 6 trigos para la cocina y es tuyo.",
                        "Cumpliste. Tomá, cuidalo: ya no se fabrican."),
                new Favor(Rol.ASUKA, "baja", null, 3, Rolplay.CEPILLO, "Abatir 3 amenazas (Asuka)",
                        "El perímetro está lleno de bichos. Bajá tres y te doy algo para esa maraña que tenés de pelo.",
                        "No estuvo mal. Peinate, das vergüenza."),
                new Favor(Rol.MARI, "saludo", null, 3, Rolplay.CAMARA, "Saludar a 3 personas (Mari)",
                        "Gatita, estás muy sola. Saludá a tres personas (agachada, mano vacía) y te presto mi cámara.",
                        "¡Sociable! La cámara es tuya. La primera foto me la debés."),
                new Favor(Rol.MARI, "cosechar", null, 4, Rolplay.ARMONICA, "Cosechar 4 plantas (Mari)",
                        "Quiero ver algo verde creciendo. Cosechá cuatro plantas y te regalo una armónica.",
                        "Trato es trato. Si desafinás, lo niego todo."),
                new Favor(Rol.RITSUKO, "mostrar", null, 1, Rolplay.PELUCHE, "Mostrar comida limpia (Ritsuko)",
                        "Necesito saber que el lavado funciona. Mostrale a alguien algo fresco y limpio. Tengo... algo que era tuyo.",
                        "Lo guardé todos estos años. No hagas preguntas."));
    }

    private static Favor actual(ServerPlayer j, Rol rol) {
        var suyos = todos().stream().filter(f -> f.rol() == rol).toList();
        int hechos = Progreso.ver(j, "fav_" + rol.id);
        return hechos < suyos.size() ? suyos.get(hechos) : null;
    }

    private static boolean aceptado(ServerPlayer j, Rol rol) {
        return Progreso.ver(j, "fav_on_" + rol.id) == 1;
    }

    /** Texto del botón en el chat del celular; vacío si no hay nada. */
    static String boton(ServerPlayer j, Rol rol) {
        Favor f = actual(j, rol);
        if (f == null) return "";
        if (!aceptado(j, rol)) return "¿Tenés algo para mí?";
        return f.evento() == null ? "Entregar" : "";
    }

    static boolean pendiente(ServerPlayer j, Rol rol) {
        return actual(j, rol) != null && !aceptado(j, rol);
    }

    static void pulsar(ServerPlayer j, Rol rol) {
        Favor f = actual(j, rol);
        if (f == null) return;
        if (!aceptado(j, rol)) {
            Mensajes.anotar(j, rol, "yo", "¿Tenés algo para mí?");
            Progreso.poner(j, "fav_on_" + rol.id, 1);
            Progreso.poner(j, "fav_n_" + rol.id, 0);
            Mensajes.recibir(j, rol, f.pedido());
        } else if (f.evento() == null) {
            int tiene = j.getInventory().countItem(f.pide());
            if (tiene < f.cuantos()) {
                Mensajes.recibir(j, rol, "Todavía no llegás: tenés " + tiene + " de " + f.cuantos() + ".");
                return;
            }
            com.tercerimpacto.equipo.ArmaItem.sacar(j, f.pide(), f.cuantos());
            cumplir(j, f);
        }
    }

    public static void evento(ServerPlayer j, String que, int n) {
        for (Favor f : todos()) {
            if (f.evento() == null || !f.evento().equals(que) || !f.premio().equals(premio(actual(j, f.rol())))
                    || !aceptado(j, f.rol())) continue;
            Progreso.sumar(j, "fav_n_" + f.rol().id, n);
            if (Progreso.ver(j, "fav_n_" + f.rol().id) >= f.cuantos()) cumplir(j, f);
        }
    }

    private static Object premio(Favor f) {
        return f == null ? null : f.premio();
    }

    private static void cumplir(ServerPlayer j, Favor f) {
        Progreso.sumar(j, "fav_" + f.rol().id, 1);
        Progreso.poner(j, "fav_on_" + f.rol().id, 0);
        j.getInventory().placeItemBackInInventory(new ItemStack(f.premio().get()));
        Mensajes.recibir(j, f.rol(), f.gracias() + " (Recibiste: " + new ItemStack(f.premio().get()).getHoverName().getString() + ")");
        Honor.sumar(j, 5, "cumpliste un encargo");
        Progreso.premiar(j, 40, 25);
    }

    public static List<String> lineas(ServerPlayer j) {
        List<String> salida = new ArrayList<>();
        for (Rol rol : Rol.values()) {
            Favor f = actual(j, rol);
            if (f == null || !aceptado(j, rol)) continue;
            int n = f.evento() == null ? j.getInventory().countItem(f.pide()) : Progreso.ver(j, "fav_n_" + rol.id);
            salida.add("F|0|" + f.resumen() + " " + Math.min(n, f.cuantos()) + "/" + f.cuantos());
        }
        return salida;
    }

    private Favores() { }
}
