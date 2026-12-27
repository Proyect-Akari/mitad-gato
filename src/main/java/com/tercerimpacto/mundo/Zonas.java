package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Qué área es cada punto de la nave y de la aldea. Se calcula del plano, así sirve en mundos ya creados. */
public final class Zonas {
    public enum Area {
        PROPIA("tus áreas", null), LABORATORIO("el laboratorio", "ritsuko"), MANDO("el área de mando", "misato"),
        LOGISTICA("los depósitos", "misato"), ARMAS("el hangar y la armería", "asuka"), MAQUINAS("la sala de máquinas", "mari"),
        OFICIALES("los camarotes de oficiales", "mari");

        public final String nombre;
        /** Id de quien puede dar el permiso. */
        public final String responsable;

        Area(String nombre, String responsable) {
            this.nombre = nombre;
            this.responsable = responsable;
        }
    }

    private static Area de(String tipo) {
        return switch (tipo) {
            case "laboratorio", "reactivos", "farmacia", "celdas", "descontaminacion" -> Area.LABORATORIO;
            case "puente", "control", "comandancia", "misato", "reunion", "mapas", "comunicaciones", "informes", "registro",
                    "seguridad", "auxiliar", "distribuidor", "servidores", "vuelo" -> Area.MANDO;
            case "estibas", "almacen", "reserva", "agua" -> Area.LOGISTICA;
            case "armeria", "hangar", "bahia" -> Area.ARMAS;
            case "turbinas", "maquinas", "soporte" -> Area.MAQUINAS;
            case "oficial", "pilotos" -> Area.OFICIALES;
            case "montacargas" -> null;
            default -> Area.PROPIA;
        };
    }

    /** null = pasillo, exterior o lugar sin control. */
    public static Area en(ServerLevel nivel, BlockPos pos) {
        var centro = Sitio.centro(nivel);
        if (centro.isEmpty()) return null;
        int u = pos.getX() - centro.get().getX(), v = pos.getZ() - centro.get().getZ(), h = pos.getY() - Nave.ALTURA;
        if (h >= 0 && h <= 5 * Nave.CUBIERTA) {
            String tipo = Interior.tipoEn(u, Math.floorDiv(h, Nave.CUBIERTA), v);
            return tipo == null ? null : de(tipo);
        }
        if (Math.abs(pos.getY() - centro.get().getY()) > 6) return null;
        // La aldea: almacén, taller y puesto médico.
        if (u > 16 && u < 30 && v > 6 && v < 18) return Area.LOGISTICA;
        if (u > -30 && u < -16 && v > -18 && v < -6) return Area.MAQUINAS;
        if (u > -30 && u < -16 && v > 6 && v < 18) return Area.LABORATORIO;
        return null;
    }

    /** El tipo de sala del arca en ese punto, o null. */
    public static String tipo(ServerLevel nivel, BlockPos pos) {
        var centro = Sitio.centro(nivel);
        int h = pos.getY() - Nave.ALTURA;
        if (centro.isEmpty() || h < 0 || h > 5 * Nave.CUBIERTA) return null;
        return Interior.tipoEn(pos.getX() - centro.get().getX(), Math.floorDiv(h, Nave.CUBIERTA),
                pos.getZ() - centro.get().getZ());
    }

    /** Número de cubierta (como en los carteles) donde hay una sala de ese tipo. */
    public static int cubierta(String tipo) {
        int[] donde = Interior.ubicar(tipo);
        return donde == null ? 0 : 5 - donde[1];
    }

    private Zonas() { }
}
