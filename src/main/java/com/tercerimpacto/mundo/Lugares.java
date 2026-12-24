package com.tercerimpacto.mundo;

/** Camas y puntos de la aldea que comparten la construcción y las rutinas. u = este, v = sur. */
public final class Lugares {
    /** Pie de la cama y sentido (en v) hacia la cabecera. */
    public record Cama(int u, int v, int cabeza) {
        public int cabeceraV() {
            return v + cabeza;
        }
    }

    /** Casas: esquina noroeste y hacia dónde mira la puerta. */
    static final int[][] CASAS = {
            {-56, -34, 1}, {-36, -34, 1}, {24, -34, 1}, {44, -34, 1},
            {-56, -52, 1}, {-36, -52, 1}, {24, -52, 1}, {44, -52, 1},
            {-56, 40, -1}, {-36, 40, -1}, {24, 40, -1}, {44, 40, -1}};

    static Cama cama(int casa, int lado) {
        int[] c = CASAS[casa];
        return new Cama(c[0] + (lado == 0 ? 1 : 7), c[1] + (c[2] > 0 ? 3 : 5), -c[2]);
    }

    public static final Cama RITSUKO = cama(1, 0), MISATO = cama(2, 0), GUARDIA = cama(11, 0),
            ASUKA = new Cama(53, -19, -1), MARI = new Cama(57, -19, -1), AKARI = new Cama(49, -19, -1);

    /** Camas de los aldeanos, una por puesto de tierra. */
    public static final Cama[] ALDEANOS = {
            cama(0, 0), cama(0, 1), cama(4, 0), cama(4, 1), cama(3, 0), cama(3, 1), cama(5, 0), cama(5, 1),
            cama(6, 0), cama(6, 1), cama(7, 0), cama(7, 1), cama(8, 0), cama(8, 1), cama(9, 0), cama(9, 1),
            cama(10, 0), cama(10, 1), cama(11, 1)};

    private Lugares() { }
}
