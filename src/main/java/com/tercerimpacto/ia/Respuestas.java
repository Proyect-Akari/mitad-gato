package com.tercerimpacto.ia;

/** Lo que contestan cuando no hay conexión con la IA: corto, pero nunca silencio. */
final class Respuestas {
    static String local(String dicho, String quien, int azar) {
        String t = Ordenes.plano(dicho);
        if (!Ordenes.leer(dicho).isEmpty()) return elegir(azar, "Voy.", "Dale, me ocupo.", "Ahora mismo.");
        if (t.matches(".*\\b(hola|buen dia|buenas|hey)\\b.*")) {
            return switch (quien) {
                case "Asuka" -> "Ah, sos vos. ...Hola.";
                case "Mari" -> "¡Gatita! Ya te extrañaba.";
                case "Ritsuko" -> "Hola, Akari. ¿Dormiste algo?";
                case "Misato" -> "Buenas. ¿Todo en orden ahí afuera?";
                default -> elegir(azar, "Buenas, Akari.", "Hola. Lindo verte.");
            };
        }
        if (t.matches(".*(verdura|cosech|semilla|tomate|lechuga|fruta|frutilla|pepino|morron|naranja|huerta).*")) {
            return elegir(azar, "Si conseguís algo fresco, lavalo y mostramelo.", "Con luz violeta y bandeja, crece. Probá.",
                    "Lo que daría por una ensalada de verdad.");
        }
        if (t.matches(".*(mision|tarea|que hago|ayuda).*")) {
            return "Fijate la lista de hoy, apretá J. Y si no, siempre hace falta una mano acá.";
        }
        if (t.matches(".*(como estas|como andas|que tal|todo bien).*")) {
            return elegir(azar, "Tirando. ¿Y vos?", "Cansancio de siempre. Gracias por preguntar.", "Mejor ahora que hablás.");
        }
        if (t.matches(".*\\b(gracias|te quiero)\\b.*")) {
            return quien.equals("Asuka") ? "N-no te pongas rara." : "De nada. En serio.";
        }
        return elegir(azar, "Te escucho.", "Mm. Contame más.", "No sé qué decirte, pero me quedo un rato.", "Anotado.");
    }

    private static String elegir(int azar, String... opciones) {
        return opciones[azar % opciones.length];
    }

    private Respuestas() { }
}
