package com.tercerimpacto.ia;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Entiende las órdenes más comunes sin depender de que el modelo las traduzca bien. */
final class Ordenes {
    private static final String[][] MATERIALES = {
            {"hierro", "hierro"}, {"carbon", "carbon"}, {"cobre", "cobre"}, {"chatarra|metal", "chatarra"},
            {"madera|tronco|lena|arbol", "madera"}, {"piedra|roca", "piedra"}, {"tierra|arena", "tierra"}};
    private static final Pattern JUNTAR = Pattern.compile(
            "\\b(mina|minar|mines|pica|picar|piques|tala|talar|tales|junta|juntar|juntes|busca|buscar|busques|consegui|conseguir|consigas"
                    + "|trae|traer|traeme|traigas|recolecta|recolectar|recoge|recoger)(me|lo|la)?\\b");
    private static final Pattern NEGADO = Pattern.compile("\\b(no|deja de|para de)\\b");
    private static final Pattern NUMERO = Pattern.compile("\\b(\\d{1,2})\\b");

    static String plano(String texto) {
        return Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    /** Lista vacía si la frase no es un pedido claro de juntar o cosechar. */
    static List<Gemini.Accion> leer(String texto) {
        String t = plano(texto);
        List<Gemini.Accion> salida = new ArrayList<>();
        if (NEGADO.matcher(t).find()) return salida;
        Matcher n = NUMERO.matcher(t);
        int cantidad = n.find() ? Integer.parseInt(n.group(1)) : 8;
        boolean traer = t.contains("trae") || t.contains("traig") || t.contains("dame");
        if (t.matches(".*\\b(cosecha|cosechar|coseches)\\b.*")) {
            salida.add(new Gemini.Accion("cosechar", "", cantidad));
            return salida;
        }
        if (t.matches(".*\\b(construi|construir|construyan|construyas|construye|arma|levanta|levantar|amplia|amplien|ampliar)\\b.*"
                + "\\b(puesto|puestos|pilar|refugio|zona|base)\\b.*")) {
            salida.add(new Gemini.Accion("construir", "puesto", 1));
            return salida;
        }
        if (!JUNTAR.matcher(t).find()) return salida;
        for (String[] m : MATERIALES) {
            if (t.matches(".*\\b(" + m[0] + ")(s|es)?\\b.*")) {
                salida.add(new Gemini.Accion("juntar", m[1], cantidad));
                if (traer) salida.add(new Gemini.Accion("dar", m[1], cantidad));
                return salida;
            }
        }
        return salida;
    }

    /** Corrige sinónimos que el modelo use en vez de los nombres del juego. */
    static Gemini.Accion normalizar(Gemini.Accion a) {
        String tipo = switch (a.tipo()) {
            case "minar", "picar", "talar", "buscar", "recolectar", "conseguir", "recoger" -> "juntar";
            case "entregar", "traer" -> "dar";
            case "craftear" -> "fabricar";
            case "edificar", "ampliar" -> "construir";
            default -> a.tipo();
        };
        String objetivo = a.objetivo();
        if (tipo.equals("juntar") || tipo.equals("dar")) {
            for (String[] m : MATERIALES) {
                if (objetivo.matches("(" + m[0] + ")(s|es)?")) objetivo = m[1];
            }
        }
        return new Gemini.Accion(tipo, objetivo, a.cantidad());
    }

    private Ordenes() { }
}
