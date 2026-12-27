package com.tercerimpacto.mundo;

import static com.tercerimpacto.mueble.Mueble.*;
import static net.minecraft.core.Direction.*;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.registries.DeferredBlock;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.tierra.NaranjoBlock;

/** Todo lo que hay dentro del arca: salas con uso propio, pasillos y accesos. */
final class Interior {
    private static final int C = Nave.CUBIERTA, TECHO = 5 * C, CUERPO = -360, FRENTE = 270, TRAMOS = 21;

    /*
     * Planta de cada cubierta, de popa a proa, según los planos: "tipo:largo" en los carriles
     * centrales y "tipo:largo:retranqueo" junto al casco. Cada carril tiene sus propios largos,
     * así ninguna pared coincide con la de enfrente. Cubierta 0 = hangar ventral.
     */
    private static final String[] BABOR = {
            "turbinas:58:0 maquinas:37:2 agua:26:0 estibas:19:4 reserva:33:0 almacen:24:2 agua:31:0 hangar:52:0 armeria:17:4 estibas:41:2 reserva:22:0 maquinas:29:4 hangar:47:0 agua:23:2 reserva:38:0 estibas:27:4 almacen:35:0 reserva:71:0",
            "estibas:34:2 agua:29:0 almacen:21:4 gimnasio:46:0 armeria:23:2 estibas:37:0 memorial:31:4 agua:18:0 reserva:42:2 almacen:26:0 estibas:33:4 gimnasio:30:0 agua:24:2 memorial:40:0 armeria:19:4 almacen:45:0 reserva:36:2 estibas:53:0",
            "enfermeria:47:0 farmacia:17:4 celdas:39:0 soporte:28:2 agricola:22:0 agua:44:2 laboratorio:41:0 reactivos:14:5 farmacia:20:2 enfermeria:52:0 agricola:19:4 soporte:31:0 agua:38:2 celdas:33:4 enfermeria:36:0 reactivos:16:3 laboratorio:49:0 descontaminacion:18:6 laboratorio:46:0",
            "duchas:34:0 dormitorio:43:0 cocina:31:2 lavanderia:19:5 estar:45:0 dormitorio:29:2 duchas:23:4 dormitorio:51:0 cocina:27:3 comedor:48:0 estar:37:0 oficial:15:4 oficial:13:2 oficial:17:5 pilotos:41:0 oficial:14:3 oficial:16:1 estar:39:0 comedor:42:2 oficial:13:4 oficial:15:2 pilotos:38:0",
            "control:36:2 vuelo:41:0 seguridad:23:4 registro:30:0 comunicaciones:27:2 servidores:44:0 informes:21:5 mapas:35:0 seguridad:18:2 registro:33:0 auxiliar:47:0 servidores:29:4 comunicaciones:24:0 control:38:2 informes:26:0 registro:31:3 seguridad:25:0 auxiliar:52:0 mapas:39:2 auxiliar:46:0"};
    private static final String[] ESTRIBOR = {
            "turbinas:47:0 reserva:28:4 maquinas:39:0 estibas:23:2 agua:35:0 hangar:49:0 almacen:18:5 reserva:42:0 estibas:26:2 armeria:31:0 agua:21:4 hangar:55:0 reserva:33:2 maquinas:45:0 estibas:19:4 almacen:37:0 reserva:29:2 agua:53:0",
            "agua:22:4 estibas:45:0 gimnasio:33:2 almacen:27:0 memorial:17:5 reserva:39:0 estibas:29:2 armeria:41:0 almacen:23:4 agua:36:0 gimnasio:19:2 estibas:48:0 reserva:25:4 almacen:34:0 memorial:44:2 agua:28:0 armeria:32:4 reserva:58:0",
            "descontaminacion:21:4 enfermeria:42:0 reactivos:18:2 celdas:51:0 laboratorio:36:2 agricola:25:0 soporte:34:4 enfermeria:39:0 celdas:27:2 farmacia:30:0 laboratorio:45:0 agua:23:5 descontaminacion:17:3 informes:38:0 reactivos:21:4 agricola:29:2 soporte:33:0 laboratorio:40:2 informes:26:5 laboratorio:43:0",
            "lavanderia:29:2 duchas:26:0 dormitorio:47:0 comedor:55:0 lavanderia:21:4 dormitorio:33:2 cocina:24:0 estar:28:3 duchas:35:0 dormitorio:41:2 oficial:14:5 oficial:17:3 comedor:53:0 oficial:13:1 oficial:15:4 estar:32:2 cocina:30:0 oficial:16:5 oficial:14:2 comedor:57:0 oficial:13:3 oficial:19:0",
            "vuelo:39:0 comunicaciones:32:3 control:27:0 mapas:43:2 informes:22:0 servidores:35:4 auxiliar:49:0 registro:24:2 seguridad:31:0 control:19:5 comunicaciones:36:0 servidores:40:2 informes:28:0 registro:21:4 auxiliar:45:0 seguridad:26:2 control:33:0 mapas:37:0 comunicaciones:23:3 auxiliar:50:0"};
    private static final String[] CENTRAL = {
            "maquinas:43 cruce:9 turbinas:52 estibas:31 agua:24 cruce:7 maquinas:38 estibas:45 almacen:29 montacargas:11 reserva:36 cruce:8 almacen:14 bahia:38 reserva:27 cruce:9 estibas:52 hangar:56 almacen:33 cruce:7 reserva:48 hangar:53",
            "estibas:37 agua:26 cruce:8 gimnasio:44 montacargas:11 almacen:33 memorial:28 cruce:7 estibas:49 armeria:24 agua:35 cruce:10 memorial:39 almacen:27 montacargas:11 gimnasio:36 estibas:42 cruce:8 armeria:31 agua:29 cruce:7 reserva:54",
            "soporte:36 cruce:8 botanico:27 botanico:27 botanico:27 montacargas:11 agricola:23 cruce:7 enfermeria:54 farmacia:18 cruce:9 botanico:29 botanico:29 celdas:41 montacargas:11 agua:33 cruce:8 botanico:26 botanico:26 botanico:26 cruce:7 descontaminacion:15 reactivos:17 laboratorio:58",
            "duchas:28 cruce:9 comedor:49 cocina:26 montacargas:11 lavanderia:22 cruce:7 estar:38 memorial:31 cruce:8 comedor:52 cocina:23 montacargas:11 dormitorio:44 cruce:10 estar:35 duchas:24 montacargas:11 lavanderia:19 cruce:7 comedor:47 cocina:25 estar:41 dormitorio:36",
            "control:29 cruce:8 servidores:41 montacargas:11 distribuidor:22 cruce:7 comunicaciones:27 comandancia:33 cruce:9 reunion:36 mapas:30 montacargas:11 seguridad:21 cruce:8 comandancia:34 misato:31 cruce:7 servidores:38 informes:25 mapas:34 cruce:8 reunion:40 auxiliar:30 puente:64"};

    private static int azar(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7fffffff;
    }

    /** Dónde queda la primera sala de un tipo: u0, cubierta, v de su puerta, sentido y largo. */
    static int[] ubicar(String tipo) {
        for (int p = 4; p >= 0; p--) {
            String[] carriles = {CENTRAL[p], BABOR[p], ESTRIBOR[p]};
            for (int c = 0; c < 3; c++) {
                String[] salas = carriles[c].split(" ");
                int u = CUERPO;
                for (int n = 0; n < salas.length && u < FRENTE; n++) {
                    String[] d = salas[n].split(":");
                    int largo = n == salas.length - 1 || u + Integer.parseInt(d[1]) > FRENTE - 9 ? FRENTE - u : Integer.parseInt(d[1]);
                    if (d[0].equals(tipo)) {
                        int retranqueo = c == 0 ? 0 : Integer.parseInt(d[2]);
                        return new int[] {u, p, c == 0 ? -9 : c == 1 ? -15 - retranqueo : 15 + retranqueo, c == 1 ? -1 : 1, largo};
                    }
                    u += largo;
                }
            }
        }
        return null;
    }

    private static BlockState b(DeferredBlock<? extends Block> bloque) {
        return bloque.get().defaultBlockState();
    }

    private static BlockState eje(BlockState e, Direction.Axis a) {
        return e.setValue(RotatedPillarBlock.AXIS, a);
    }

    private static BlockState farol() {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    /** Tipo de sala en (u, cubierta, v), o null si es pasillo o está fuera. */
    static String tipoEn(int u, int p, int v) {
        if (p < 0 || p > 4 || u < CUERPO || u > FRENTE) return null;
        int lado = Math.abs(v) <= 9 ? 0 : v < 0 ? -1 : 1;
        String[] salas = (lado == 0 ? CENTRAL : lado < 0 ? BABOR : ESTRIBOR)[p].split(" ");
        int desde = CUERPO;
        for (int n = 0; n < salas.length && desde < FRENTE; n++) {
            String[] d = salas[n].split(":");
            int largo = n == salas.length - 1 || desde + Integer.parseInt(d[1]) > FRENTE - 9 ? FRENTE - desde : Integer.parseInt(d[1]);
            if (u <= desde + largo) {
                if (lado != 0 && (Math.abs(v) < 15 + Integer.parseInt(d[2]) || Math.abs(v) > 39)) return null;
                return d[0].equals("cruce") ? null : d[0];
            }
            desde += largo;
        }
        return null;
    }

    static void cubiertas(Obra o) {
        for (int p = 0; p < 5; p++) {
            int s = p * C;
            for (int u = -429; u <= FRENTE; u++) {
                int w = Nave.manga(u) - 1;
                o.caja(u, s, -w, u, s, w, b(Contenido.HORMIGON));
            }
            pasillos(o, p, s);
            carril(o, p, s, BABOR[p], -1);
            carril(o, p, s, ESTRIBOR[p], 1);
            carril(o, p, s, CENTRAL[p], 0);
        }
        for (int u : new int[] {-301, -181, -121, -1, 45, 165, 255}) escalera(o, u, -12, 1, TECHO + 1);
        for (int u : new int[] {-330, -270, -210, -150, -90, -30, 30, 90, 150, 210}) conducto(o, u);
    }

    /** Reparte las salas de un carril de popa a proa; la última se estira hasta el mamparo. */
    private static void carril(Obra o, int p, int s, String plan, int lado) {
        String[] salas = plan.split(" ");
        int u = CUERPO;
        for (int n = 0; n < salas.length && u < FRENTE; n++) {
            String[] d = salas[n].split(":");
            int largo = n == salas.length - 1 || u + Integer.parseInt(d[1]) > FRENTE - 9 ? FRENTE - u : Integer.parseInt(d[1]);
            if (o.toca(u - 1, u + largo + 1)) {
                if (lado == 0) central(o, p, s, u, largo, d[0]);
                else lateral(o, p, s, u, largo, lado, Integer.parseInt(d[2]), d[0]);
            }
            u += largo;
        }
    }

    /** Conducto de ventilación a estribor: une las cinco cubiertas con una corriente de aire. */
    private static void conducto(Obra o, int u) {
        o.caja(u - 1, 1, 13, u + 1, TECHO - 1, 14, b(Contenido.CASCO_NAVE));
        o.caja(u, 1, 13, u, TECHO - 1, 13, b(Contenido.CONDUCTO));
        for (int p = 0; p < 5; p++) {
            int s = p * C;
            o.poner(u, s, 12, b(Contenido.LUZ_NAVE));
            o.poner(u - 1, s + 3, 13, b(Contenido.CASCO_NAVE_FRANJA));
            o.poner(u, s + 3, 13, b(Contenido.CONDUCTO));
            o.cartel(u - 1, s + 3, 12, NORTH, "CONDUCTO " + (5 - p), "arriba / abajo");
        }
    }

    private static void escalera(Obra o, int u, int v, int desde, int hasta) {
        o.caja(u, desde, v - 1, u, hasta - 1, v - 1, b(Contenido.CASCO_NAVE));
        o.caja(u, desde, v, u, hasta, v, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, SOUTH));
    }

    private static void pasillos(Obra o, int p, int s) {
        for (int lado : new int[] {-1, 1}) {
            int dentro = lado * 10, fuera = lado * 14;
            o.caja(-400, s, Math.min(dentro, fuera), FRENTE - 1, s, Math.max(dentro, fuera), b(Contenido.ASFALTO));
            o.caja(CUERPO, s, lado * 12, FRENTE - 1, s, lado * 12, b(Contenido.ASFALTO_RAYADO));
            for (int u = CUERPO + 40 + (lado + 1) * 20; u < FRENTE - 20; u += 90) {
                o.poner(u, s + 4, lado * 13, com.tercerimpacto.sistemas.Sistemas.CAMARA.get().defaultBlockState()
                        .setValue(com.tercerimpacto.sistemas.CamaraBlock.MIRA, Direction.WEST));
            }
            for (int u = CUERPO, n = 0; u < FRENTE; u += 5 + azar(n, p + lado) % 4, n++) {
                // Costillas del techo a distancias desparejas.
                o.caja(u, s + 6, Math.min(dentro, fuera), u, s + 6, Math.max(dentro, fuera), b(Contenido.VIGA_OXIDADA));
                if (n % 2 == 0) o.poner(u + 2, s + 6, lado * 12, b(Contenido.LUZ_NAVE));
            }
            // Un lado lleva tuberías y el otro el mazo de cables.
            if (lado < 0) o.caja(CUERPO, s + 5, fuera, FRENTE - 1, s + 5, fuera, eje(b(Contenido.TUBERIA), Direction.Axis.X));
            else o.caja(CUERPO, s + 6, lado * 11, FRENTE - 1, s + 6, lado * 11, eje(b(Contenido.CABLE), Direction.Axis.X));
        }
    }

    private static String[] titulo(String tipo) {
        return switch (tipo) {
            case "almacen" -> new String[] {"ALMACEN", "general"};
            case "carga" -> new String[] {"BODEGA", "de carga"};
            case "reserva" -> new String[] {"RESERVA", "sellada"};
            case "tanques" -> new String[] {"AGUA Y LCL", "tanques"};
            case "maquinas" -> new String[] {"SALA DE", "MAQUINAS"};
            case "hangar" -> new String[] {"HANGAR", "aeronaves"};
            case "bahia" -> new String[] {"BAHIA DE", "LANZAMIENTO"};
            case "armeria" -> new String[] {"ARMERIA", "solo personal"};
            case "gimnasio" -> new String[] {"ENTRENAMIENTO", "pilotos"};
            case "memorial" -> new String[] {"MEMORIAL", "14 anos"};
            case "control" -> new String[] {"CONTROL", "de sistemas"};
            case "servidores" -> new String[] {"MAGNUS", "nucleo"};
            case "mando" -> new String[] {"MANDO", "auxiliar"};
            case "registro" -> new String[] {"REGISTRO", "archivo"};
            case "comunicaciones" -> new String[] {"COMUNICA-", "CIONES"};
            case "puente" -> new String[] {"PUENTE", "DE MANDO"};
            case "reunion" -> new String[] {"SALA DE", "REUNIONES"};
            case "mapas" -> new String[] {"MAPAS", "navegacion"};
            case "informes" -> new String[] {"INFORMES", "y analisis"};
            case "comandancia" -> new String[] {"COMANDANCIA", "camarote"};
            case "misato" -> new String[] {"KATSURAGI", "no entrar"};
            case "pilotos" -> new String[] {"PILOTOS", "camarote"};
            case "oficiales" -> new String[] {"OFICIALES", "camarotes"};
            case "dormitorio" -> new String[] {"DORMITORIO", "tripulacion"};
            case "comedor" -> new String[] {"COMEDOR", "principal"};
            case "cocina" -> new String[] {"COCINA", "raciones"};
            case "descanso" -> new String[] {"DESCANSO", "y estar"};
            case "duchas" -> new String[] {"DUCHAS", "vestuario"};
            case "lavanderia" -> new String[] {"LAVANDERIA", ""};
            case "enfermeria" -> new String[] {"ENFERMERIA", "aislamiento"};
            case "farmacia" -> new String[] {"FARMACIA", "deposito"};
            case "laboratorio" -> new String[] {"LABORATORIO", "modulo 4"};
            case "celda" -> new String[] {"CELDA", "DE AISLAMIENTO"};
            case "invernadero" -> new String[] {"MODULO", "BOTANICO"};
            case "sincro" -> new String[] {"SINCRONIZACION", "acceso nivel 3"};
            case "turbinas" -> new String[] {"NUCLEO DE", "PROPULSION"};
            case "agua" -> new String[] {"ESTIBAS", "agua y LCL"};
            case "estibas" -> new String[] {"ESTIBAS", "carga y raciones"};
            case "reactivos" -> new String[] {"ALMACEN", "de reactivos"};
            case "descontaminacion" -> new String[] {"DESCONTA-", "MINACION"};
            case "botanico" -> new String[] {"MODULO", "BOTANICO"};
            case "agricola" -> new String[] {"CONTROL", "AGRICOLA"};
            case "soporte" -> new String[] {"SOPORTE VITAL", "y filtracion"};
            case "celdas" -> new String[] {"CELDAS", "de aislamiento"};
            case "estar" -> new String[] {"DESCANSO", "y estar"};
            case "oficial" -> new String[] {"CAMAROTE", "de oficial"};
            case "vuelo" -> new String[] {"CONTROL DE VUELO", "y operaciones"};
            case "seguridad" -> new String[] {"CONTROL DE", "SEGURIDAD"};
            case "auxiliar" -> new String[] {"MANDO", "auxiliar"};
            case "montacargas" -> new String[] {"ASCENSOR", "central"};
            case "distribuidor" -> new String[] {"DISTRIBUIDOR", "trasero"};
            default -> new String[] {tipo.toUpperCase(java.util.Locale.ROOT), ""};
        };
    }

    /** Puerta doble, abierta, con dintel. */
    private static void puertas(Obra o, int u, int s, int v, Direction mira) {
        o.caja(u, s + 1, v, u + 1, s + 2, v, Blocks.AIR);
        o.caja(u - 1, s + 3, v, u + 2, s + 3, v, b(Contenido.CASCO_NAVE_FRANJA));
        for (int k = 0; k < 2; k++) {
            BlockState hoja = b(Contenido.COMPUERTA).setValue(DoorBlock.FACING, mira).setValue(DoorBlock.OPEN, true)
                    .setValue(DoorBlock.HINGE, (k == 0) == (mira == SOUTH) ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
            o.poner(u + k, s + 1, v, hoja);
            o.poner(u + k, s + 2, v, hoja.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
    }

    /** Sala pegada al casco: la puerta queda retranqueada y a distinta altura del largo. */
    private static void lateral(Obra o, int p, int s, int u0, int largo, int lado, int retranqueo, String tipo) {
        int pared = lado * (15 + retranqueo), casco = lado * 39;
        muro(o, u0, u0 + largo, s, pared, pared);
        muro(o, u0, u0 + largo, s, casco, casco);
        muro(o, u0, u0, s, pared, casco);
        muro(o, u0 + largo, u0 + largo, s, pared, casco);
        Sala r = new Sala(o, u0 + 1, s, pared, lado, largo - 1, 23 - retranqueo);
        int puerta = 2 + azar(u0, p * 7 + lado) % Math.max(1, largo - 7);
        if (p > 0) {
            for (int u = u0 + 3; u < u0 + largo - 3; u++) {
                if (Math.floorMod(u, 10) < 3) o.caja(u, s + 2, casco, u, s + 3, casco, Blocks.AIR);
            }
        }
        vestir(r, tipo, azar(u0, p + lado));
        abrir(r, o, puerta, tipo);
        // El hueco que deja el retranqueo se usa en el pasillo.
        if (retranqueo >= 2) nicho(o, s, u0 + 1, u0 + largo - 1, lado, retranqueo, puerta + u0 + 1, azar(u0, 31 + p));
    }

    /** Sala del cuerpo central, entre los dos pasillos. */
    private static void central(Obra o, int p, int s, int u0, int largo, String tipo) {
        if (tipo.equals("cruce")) {
            // Paso transversal entre los dos pasillos.
            o.caja(u0 + 1, s, -9, u0 + largo - 1, s, 9, b(Contenido.ASFALTO));
            o.caja(u0 + largo / 2, s + 6, -9, u0 + largo / 2, s + 6, 9, b(Contenido.VIGA_OXIDADA));
            o.poner(u0 + largo / 2, s + 5, 0, farol());
            o.mueble(u0 + 1, s + 1, -3 + azar(u0, p) % 6, azar(u0, p) % 2 == 0 ? CAJA_MILITAR : BARRIL_LCL, EAST);
            o.cartel(u0 + 1, s + 3, azar(u0, 3) % 5 - 2, EAST, "CUBIERTA " + (5 - p), "< babor | estribor >");
            return;
        }
        muro(o, u0, u0 + largo, s, -9, -9);
        muro(o, u0, u0 + largo, s, 9, 9);
        muro(o, u0, u0, s, -9, 9);
        muro(o, u0 + largo, u0 + largo, s, -9, 9);
        int dir = azar(u0, p) % 2 == 0 ? 1 : -1;
        Sala r = new Sala(o, u0 + 1, s, -9 * dir, dir, largo - 1, 17);
        int puerta = 1 + azar(u0, p * 11) % Math.max(1, largo - 5);
        vestir(r, tipo, azar(u0, p + 5));
        abrir(r, o, puerta, tipo);
        // Algunas salas tienen una segunda salida al otro pasillo, en otro punto.
        if (largo >= 26 || tipo.equals("montacargas") || tipo.equals("distribuidor")) {
            Sala atras = new Sala(o, u0 + 1, s, 9 * dir, -dir, largo - 1, 17);
            abrir(atras, o, 2 + azar(u0, p * 13 + 1) % Math.max(1, largo - 7), tipo);
        }
    }

    /** Muro a dos tonos con una franja. */
    private static void muro(Obra o, int ua, int ub, int s, int v0, int v1) {
        int va = Math.min(v0, v1), vb = Math.max(v0, v1);
        o.caja(ua, s + 1, va, ub, s + 6, vb, b(Contenido.HORMIGON));
        o.caja(ua, s + 1, va, ub, s + 1, vb, b(Contenido.CASCO_NAVE));
        o.caja(ua, s + 4, va, ub, s + 4, vb, b(Contenido.CASCO_NAVE));
    }

    /** Puerta en la columna pedida, con el paso despejado, su cartel y algo colgado afuera. */
    private static void abrir(Sala r, Obra o, int i, String tipo) {
        int s = r.s(), pared = r.puerta(), dir = r.dir(), u = r.u() + i;
        r.caja(i - 1, 1, 0, i + 2, 3, 2, Blocks.AIR);
        puertas(o, u, s, pared, dir > 0 ? SOUTH : NORTH);
        o.caja(u - 1, s, pared - dir, u + 2, s, pared - dir, Blocks.YELLOW_CONCRETE);
        String[] nombre = titulo(tipo);
        Direction afuera = dir > 0 ? NORTH : SOUTH;
        o.cartel(u + 3, s + 2, pared - dir, afuera, nombre[0], nombre[1]);
        int libre = r.ancho() - i;
        if (libre > 8) o.mueble(u + 6, s + 3, pared - dir, azar(u, s) % 3 == 0 ? MONITOR : PANTALLA, afuera);
        if (i > 6) o.mueble(u - 4, s + 1, pared - dir, azar(u, s + 1) % 2 == 0 ? EXTINTOR : CAJA_MILITAR, afuera);
        o.poner(u - 1, s + 4, pared - dir, b(Contenido.BALIZA_NERV));
    }

    private static void nicho(Obra o, int s, int ua, int ub, int lado, int hondo, int puerta, int h) {
        int fondo = lado * (14 + hondo);
        for (int u = ua + 1; u < ub; u++) {
            if (u >= puerta - 2 && u <= puerta + 4) continue;
            switch (Math.floorMod(u * 7 + h, 11)) {
                case 0 -> o.mueble(u, s + 1, fondo, SILLA, lado > 0 ? NORTH : SOUTH);
                case 1 -> o.mueble(u, s + 1, fondo, SILLA, lado > 0 ? NORTH : SOUTH);
                case 4 -> o.poner(u, s + 1, fondo, Blocks.BARREL);
                case 7 -> o.poner(u, s + 1, fondo, Blocks.POTTED_FERN);
                default -> { }
            }
        }
    }

    /** Techo, mobiliario según el uso y esquinas recortadas. */
    private static void vestir(Sala r, String tipo, int h) {
        int w = r.ancho(), f = r.fondo();
        for (int i = 2 + h % 3; i < w - 1; i += 6 + h % 3) r.caja(i, 6, 0, i, 6, f - 1, b(Contenido.VIGA_OXIDADA));
        for (int i = 3 + h % 4; i < w - 2; i += 8) {
            for (int k = 3 + h % 3; k < f - 2; k += 7) {
                r.poner(i, 6, k, Blocks.IRON_CHAIN);
                r.poner(i, 5, k, farol());
            }
        }
        if (h % 2 == 0) r.caja(0, 5, f - 1, w - 1, 5, f - 1, eje(b(Contenido.TUBERIA), Direction.Axis.X));
        // Esquinas en chaflán, distintas en cada sala, para que no sean cajas.
        if (w >= 12 && !tipo.equals("puente") && !tipo.equals("bahia")) {
            chaflan(r, 0, 1, 2 + h % 3);
            chaflan(r, w - 1, -1, 1 + (h / 3) % 4);
        }
        amueblar(r, tipo, h);
    }

    private static void chaflan(Sala r, int borde, int paso, int lado) {
        for (int n = 0; n < lado; n++) {
            for (int k = 0; k < lado - n; k++) r.caja(borde + paso * n, 1, r.fondo() - 1 - k, borde + paso * n, 6, r.fondo() - 1 - k, b(Contenido.CASCO_NAVE));
        }
    }

    private static void piso(Sala r, Block bloque) {
        r.caja(0, 0, 0, r.ancho() - 1, 0, r.fondo() - 1, bloque);
    }

    /** Silla a un lado de una mesa, mirando hacia ella. */
    private static void silla(Sala r, int i, int k, Direction mira) {
        r.m(i, 1, k, SILLA, mira);
    }

    private static void mesa(Sala r, int i0, int k0, int i1, int k1, com.tercerimpacto.mueble.Mueble tabla, boolean sillas) {
        for (int i = i0; i <= i1; i++) {
            for (int k = k0; k <= k1; k++) r.m(i, 1, k, tabla, r.aPuerta());
            if (sillas && (i - i0) % 2 == 0) {
                silla(r, i, k0 - 1, r.alFondo());
                silla(r, i, k1 + 1, r.aPuerta());
            }
        }
    }

    /** Catre con armario y algo personal al lado. */
    private static void litera(Sala r, int i, int k, Direction mira) {
        r.m(i, 1, k, LITERA, mira);
        r.m(i, 1, k + 1, LITERA, mira);
        r.m(i, 1, k + 2, TAQUILLA, mira);
    }

    private static void amueblar(Sala r, String tipo, int h) {
        int w = r.ancho(), f = r.fondo(), cm = f / 2, cw = w / 2;
        Direction puerta = r.aPuerta(), atras = r.alFondo();
        switch (tipo) {
            case "puente" -> {
                piso(r, Blocks.POLISHED_DEEPSLATE);
                // Dos arcos de consolas que miran a proa, el estrado y el ventanal.
                for (int k = 0; k < f; k++) {
                    double t = (k - (f - 1) / 2.0) / ((f - 1) / 2.0);
                    int i = w - 4 - (int) Math.round(t * t * 9);
                    r.m(i, 1, k, CONSOLA, WEST);
                    if (k % 2 == 0) silla(r, i - 1, k, EAST);
                    r.m(w - 2 - (int) Math.round(t * t * 6), 3, k, k % 4 == 0 ? MONITOR : PANTALLA, WEST);
                    if (k >= 4 && k < f - 4) {
                        int j = w - 20 - (int) Math.round(t * t * 8);
                        r.m(j, 1, k, k % 3 == 0 ? MONITOR_VITAL : CONSOLA, WEST);
                        if (k % 3 == 1) silla(r, j - 1, k, EAST);
                    }
                }
                // Puestos de operadores a ambos costados, con la alfombra de mando al medio.
                r.caja(3, 0, cm - 1, w - 6, 0, cm + 1, Blocks.RED_WOOL);
                for (int i = 4; i < w - 14; i += 2) {
                    r.m(i, 1, 1, i % 8 == 0 ? MONITOR_VITAL : CONSOLA, atras);
                    r.mFondo(i, 1, i % 6 == 0 ? SERVIDOR : CONSOLA);
                    if (i % 4 == 0) {
                        silla(r, i, 2, puerta);
                        silla(r, i, f - 2, atras);
                        r.m(i, 3, f - 1, PANTALLA, puerta);
                        r.m(i, 3, 0, MONITOR, atras);
                    }
                }
                for (int i = 20; i < w - 22; i += 9) {
                    mesa(r, i, 3, i + 3, 3, CONSOLA, true);
                    mesa(r, i, f - 5, i + 3, f - 5, CONSOLA, true);
                }
                for (int i = 6; i < w - 4; i += 6) r.poner(i, 0, 3, b(Contenido.LUZ_NAVE));
                for (int i = 6; i < w - 4; i += 6) r.poner(i, 0, f - 4, b(Contenido.LUZ_NAVE));
                r.caja(10, 1, cm - 3, 16, 1, cm + 3, b(Contenido.CASCO_NAVE_FRANJA));
                r.m(14, 2, cm, BUTACA, EAST);
                r.m(13, 2, cm - 2, MONITOR_VITAL, EAST);
                r.caja(9, 1, cm - 2, 9, 1, cm + 2, Blocks.POLISHED_DEEPSLATE_SLAB);
                mesa(r, 27, cm - 2, 31, cm + 1, MESA_TACTICA, false);
                r.caja(w - 1, 1, 0, w - 1, 5, f - 1, Blocks.TINTED_GLASS);
                for (int k = 0; k < f; k += 4) r.caja(w - 1, 1, k, w - 1, 5, k, b(Contenido.VIGA_OXIDADA));
                r.cofre(1, f - 2, "nave", EAST);
            }
            case "auxiliar", "control", "vuelo", "seguridad", "informes" -> {
                // Banco de consolas contra la pared del fondo y una mesa de trabajo aparte.
                for (int i = 1; i < w - 1; i++) {
                    r.m(i, 1, f - 1, i % 6 == 3 ? MONITOR_VITAL : CONSOLA, puerta);
                    if (tipo.equals("seguridad") || tipo.equals("vuelo") || i % 2 == 0) r.m(i, 3, f - 1, i % 5 == 0 ? MONITOR : PANTALLA, puerta);
                    if (i % 3 == 1) silla(r, i, f - 2, atras);
                }
                if (tipo.equals("informes")) mesa(r, 3, 6, Math.min(w - 4, 9), 8, MESA_TACTICA, true);
                else mesa(r, Math.max(2, w - 9), 5, w - 4, 6, MESA, true);
                r.caja(0, 1, 4, 0, 3, Math.min(f - 5, 10), Blocks.BOOKSHELF);
                r.m(w - 1, 1, 2, CAFETERA, WEST);
                r.m(w - 1, 1, 4, RADIO, WEST);
                r.cofre(w - 1, 8, "nave", WEST);
            }
            case "registro" -> {
                piso(r, Blocks.SPRUCE_PLANKS);
                r.caja(0, 1, 2, 0, 4, f - 3, Blocks.BOOKSHELF);
                r.caja(w - 1, 1, 2, w - 1, 4, f - 3, Blocks.CHISELED_BOOKSHELF);
                r.caja(3, 1, f - 1, w - 4, 4, f - 1, Blocks.BOOKSHELF);
                // Escritorio en L.
                for (int i = cw - 3; i <= cw + 2; i++) r.m(i, 1, cm, MESA, puerta);
                for (int k = cm - 3; k < cm; k++) r.m(cw - 3, 1, k, MESA, EAST);
                silla(r, cw, cm + 1, puerta);
                silla(r, cw - 2, cm - 2, WEST);
                r.m(cw + 2, 2, cm, MONITOR, puerta);
                r.cofre(cw + 4, cm, "nave", puerta);
            }
            case "comunicaciones" -> {
                for (int k = 3; k < f - 2; k += 2) {
                    r.m(0, 1, k, RADIO, EAST);
                    r.m(w - 1, 1, k, k % 4 == 1 ? SERVIDOR : RADIO, WEST);
                    if (k % 4 == 3) silla(r, 1, k, WEST);
                }
                for (int i = 2; i < w - 2; i++) r.m(i, 1, f - 1, i % 3 == 0 ? RADIO : CONSOLA, puerta);
                silla(r, cw, f - 2, atras);
                mesa(r, cw - 2, cm - 1, cw + 1, cm, MESA, true);
                r.caja(cw, 4, cm, cw, 6, cm, b(Contenido.CABLE));
            }
            case "mapas", "reunion" -> {
                piso(r, tipo.equals("mapas") ? Blocks.BLUE_TERRACOTTA : Blocks.RED_WOOL);
                int ancho = Math.min(w - 9, 18);
                if (tipo.equals("mapas")) mesa(r, cw - ancho / 2, cm - 2, cw + ancho / 2, cm + 2, MESA_TACTICA, false);
                else mesa(r, cw - ancho / 2, cm - 1, cw + ancho / 2, cm, MESA, true);
                silla(r, cw - ancho / 2 - 2, cm, EAST);
                r.m(cw + ancho / 2 + 2, 1, cm, BUTACA, WEST);
                for (int i = 2; i < w - 2; i += 2) r.m(i, 3, f - 1, PANTALLA, puerta);
                r.m(1, 1, f - 1, CAFETERA, puerta);
                r.m(w - 2, 1, 1, RADIO, WEST);
                r.cofre(w - 1, cm, "nave", WEST);
            }
            case "comandancia", "misato" -> {
                piso(r, Blocks.GRAY_WOOL);
                litera(r, 1, f - 7, EAST);
                r.m(2, 1, f - 7, LITERA, EAST);
                // Baño propio en la esquina.
                r.caja(w - 8, 1, f - 7, w - 8, 5, f - 1, b(Contenido.CASCO_NAVE));
                r.caja(w - 8, 1, f - 7, w - 1, 5, f - 7, b(Contenido.CASCO_NAVE));
                r.caja(w - 5, 1, f - 7, w - 4, 2, f - 7, Blocks.AIR);
                r.caja(w - 7, 0, f - 6, w - 1, 0, f - 1, Blocks.LIGHT_BLUE_TERRACOTTA);
                r.mFondo(w - 2, 1, DUCHA);
                r.mFondo(w - 5, 1, LAVABO);
                r.m(6, 1, f - 1, NEVERA, puerta);
                r.m(7, 1, f - 1, TAQUILLA, puerta);
                r.m(3, 1, 5, SOFA, atras);
                r.m(4, 1, 5, SOFA, atras);
                r.m(5, 1, 5, SOFA, atras);
                r.m(4, 1, 7, MESA, puerta);
                r.caja(2, 0, 4, 8, 0, 8, Blocks.PURPLE_WOOL);
                r.m(w - 5, 1, 4, MESA, puerta);
                r.m(w - 4, 1, 4, CONSOLA, puerta);
                r.m(w - 5, 1, 5, BUTACA, puerta);
                r.caja(9, 1, f - 1, w - 10, 3, f - 1, Blocks.BOOKSHELF);
                if (tipo.equals("misato")) {
                    for (int n = 0; n < 14; n++) {
                        int i = 2 + azar(h, n) % (w - 12), k = 2 + azar(n, h) % (f - 6);
                        r.poner(i, 1, k, n % 3 == 0 ? Blocks.RED_CARPET : n % 3 == 1 ? Blocks.FLOWER_POT : Blocks.WHITE_CARPET);
                    }
                    r.m(10, 1, 9, CAJA_MILITAR, WEST);
                    r.m(8, 1, f - 1, NEVERA, puerta);
                }
                r.cofre(w - 1, 2, "almacen", WEST);
            }
            case "oficial" -> {
                piso(r, h % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.BROWN_WOOL);
                boolean izquierda = h % 3 != 0;
                int lado = izquierda ? 0 : w - 1, otro = izquierda ? w - 1 : 0;
                litera(r, lado, f - 3 - h % 4, izquierda ? EAST : WEST);
                r.m(otro, 1, f - 5, MESA, izquierda ? WEST : EAST);
                r.m(otro, 1, f - 4, MESA, izquierda ? WEST : EAST);
                silla(r, izquierda ? w - 2 : 1, f - 5, izquierda ? EAST : WEST);
                r.m(otro, 2, f - 4, h % 2 == 0 ? RADIO : MONITOR, izquierda ? WEST : EAST);
                r.caja(otro, 1, 4, otro, 3, 5 + h % 3, Blocks.BOOKSHELF);
                r.caja(2, 0, 4, w - 3, 0, 8, h % 2 == 0 ? Blocks.RED_WOOL : Blocks.GRAY_WOOL);
                r.poner(lado, 1, 3, Blocks.POTTED_FERN);
                r.cofre(cw, f - 1, "almacen", puerta);
            }
            case "pilotos" -> {
                piso(r, Blocks.SPRUCE_PLANKS);
                // Tres rincones de distinto tamaño separados por medias paredes.
                r.caja(10, 1, f - 11, 10, 3, f - 1, b(Contenido.LONA));
                r.caja(w - 14, 1, f - 8, w - 14, 3, f - 1, b(Contenido.LONA));
                r.caja(0, 0, f - 10, 9, 0, f - 1, Blocks.RED_WOOL);
                r.caja(11, 0, f - 8, w - 15, 0, f - 1, Blocks.PINK_WOOL);
                r.caja(w - 13, 0, f - 11, w - 1, 0, f - 1, Blocks.GREEN_WOOL);
                litera(r, 0, f - 8, EAST);
                litera(r, 11, f - 5, EAST);
                litera(r, w - 1, f - 9, WEST);
                r.mFondo(4, 1, CONSOLA);
                silla(r, 4, f - 2, atras);
                r.mFondo(w - 17, 1, RADIO);
                r.mFondo(w - 7, 1, MONITOR);
                silla(r, w - 7, f - 2, atras);
                r.poner(w - 4, 1, f - 1, Blocks.POTTED_AZURE_BLUET);
                r.caja(cw - 4, 0, 3, cw + 3, 0, 7, Blocks.BROWN_WOOL);
                for (int i = cw - 3; i <= cw + 1; i++) r.m(i, 1, 7, SOFA, puerta);
                r.m(cw - 3, 1, 6, SOFA, EAST);
                r.m(cw, 1, 4, MESA, puerta);
                r.m(w - 1, 1, 2, NEVERA, WEST);
                r.m(w - 1, 1, 3, CAFETERA, WEST);
                r.m(w - 1, 1, 4, RACIONES, WEST);
                r.cofre(2, f - 1, "cabana", puerta);
            }
            case "dormitorio" -> {
                for (int k = 2; k < f - 4; k += 4) litera(r, 0, k, EAST);
                for (int k = 4; k < f - 4; k += 5) litera(r, w - 1, k, WEST);
                for (int i = 5; i < w - 5; i += 4 + h % 3) {
                    r.m(i, 1, f - 2, LITERA, puerta);
                    r.m(i, 1, f - 1, LITERA, puerta);
                    r.m(i + 1, 1, f - 1, TAQUILLA, puerta);
                }
                if (w >= 26) {
                    r.caja(cw, 1, 5, cw, 3, f - 7, Blocks.BOOKSHELF);
                    mesa(r, cw + 4, 7, cw + 6, 7, MESA, true);
                }
                r.m(3, 1, 0, RADIO, atras);
                r.cofre(w - 1, 1, "almacen", WEST);
            }
            case "comedor" -> {
                piso(r, Blocks.SPRUCE_PLANKS);
                // Mesas largas de banco corrido en un extremo y barra con taburetes en el otro.
                for (int i = 3; i < w - 14; i += 6) {
                    for (int k = 4; k <= f - 4; k++) {
                        r.m(i, 1, k, MESA, EAST);
                        if (k % 2 == 0) {
                            silla(r, i - 1, k, EAST);
                            silla(r, i + 1, k, WEST);
                        }
                    }
                    r.poner(i, 2, 5 + azar(i, h) % 6, Blocks.FLOWER_POT);
                }
                for (int k = 3; k < f - 3; k++) {
                    r.m(w - 5, 1, k, MESA, WEST);
                    if (k % 2 == 1) silla(r, w - 6, k, EAST);
                }
                for (int k = 2; k < f - 2; k += 2) r.m(w - 1, 1, k, k % 4 == 0 ? CAFETERA : RACIONES, WEST);
                r.m(w - 1, 1, f - 2, NEVERA, WEST);
                for (int i = 2; i < w - 10; i += 7) r.m(i, 3, f - 1, PANTALLA, puerta);
                r.cofre(w - 3, f - 1, "comedor", puerta);
            }
            case "cocina" -> {
                piso(r, Blocks.SMOOTH_STONE);
                for (int i = 1; i < w - 1; i++) {
                    r.poner(i, 1, f - 1, switch (i % 5) {
                        case 0 -> Blocks.SMOKER;
                        case 1 -> Blocks.FURNACE;
                        case 2 -> Blocks.CAULDRON;
                        default -> Blocks.SMOOTH_QUARTZ;
                    });
                }
                for (int k = 3; k < f - 1; k++) r.poner(w - 1, 1, k, k % 3 == 0 ? Blocks.CRAFTING_TABLE : Blocks.SMOOTH_QUARTZ);
                r.caja(4, 1, cm - 1, Math.max(5, w - 6), 1, cm, Blocks.SMOOTH_QUARTZ);
                r.poner(5, 2, cm, Blocks.CAKE);
                r.poner(Math.max(5, w - 7), 2, cm - 1, Blocks.FLOWER_POT);
                r.m(0, 1, 4, NEVERA, EAST);
                r.m(0, 1, 5, NEVERA, EAST);
                r.m(0, 1, 8, RACIONES, EAST);
                r.poner(0, 1, 9, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
                r.cofre(0, 11, "comedor", EAST);
            }
            case "estar" -> {
                piso(r, Blocks.BROWN_WOOL);
                // Sofá en L, butacones, plantas y una barra al fondo.
                r.caja(2, 0, f - 11, 12, 0, f - 2, Blocks.RED_WOOL);
                for (int i = 2; i <= 9; i++) r.m(i, 1, f - 2, SOFA, puerta);
                for (int k = f - 8; k < f - 2; k++) r.m(2, 1, k, SOFA, EAST);
                r.m(6, 1, f - 5, MESA, puerta);
                r.m(7, 1, f - 5, MESA, puerta);
                r.m(11, 1, f - 6, BUTACA, WEST);
                r.m(11, 1, f - 4, BUTACA, WEST);
                r.m(7, 1, f - 9, SOFA, atras);
                r.m(8, 1, f - 9, SOFA, atras);
                for (int k = 3; k < f - 4; k++) {
                    r.m(w - 4, 1, k, MESA, WEST);
                    if (k % 2 == 0) silla(r, w - 5, k, EAST);
                }
                r.m(w - 1, 1, 4, CAFETERA, WEST);
                r.m(w - 1, 1, 6, NEVERA, WEST);
                r.m(w - 1, 1, 8, RADIO, WEST);
                r.poner(w - 1, 1, 10, Blocks.JUKEBOX);
                r.poner(1, 1, f - 1, Blocks.POTTED_BAMBOO);
                r.poner(13, 1, f - 1, Blocks.POTTED_FERN);
                r.caja(15, 1, f - 1, Math.max(15, w - 7), 3, f - 1, Blocks.BOOKSHELF);
                if (w >= 30) mesa(r, 17, 7, 19, 8, MESA, true);
            }
            case "duchas" -> {
                piso(r, Blocks.LIGHT_BLUE_TERRACOTTA);
                for (int i = 1; i < w - 1; i += 3) {
                    r.mFondo(i, 1, DUCHA);
                    r.caja(i + 1, 1, f - 4, i + 1, 3, f - 1, Blocks.QUARTZ_BLOCK);
                }
                for (int k = 3; k < f - 6; k += 2) {
                    r.m(0, 1, k, LAVABO, EAST);
                    r.poner(0, 2, k, Blocks.GLASS_PANE);
                    r.m(w - 1, 1, k, TAQUILLA, WEST);
                }
                for (int i = 4; i < w - 4; i++) r.poner(i, 1, cm - 1, Blocks.SPRUCE_SLAB);
            }
            case "lavanderia" -> {
                piso(r, Blocks.SMOOTH_STONE);
                for (int i = 1; i < w - 1; i++) {
                    r.mFondo(i, 1, LAVADORA);
                    if (i % 3 == 0) r.mFondo(i, 2, LAVADORA);
                }
                for (int i = 3; i < w - 2; i += 5) {
                    r.caja(i, 3, 4, i, 3, f - 5, Blocks.IRON_CHAIN);
                    r.poner(i, 1, 5, Blocks.BARREL);
                    r.poner(i + 1, 1, 9, Blocks.WHITE_WOOL);
                }
                mesa(r, 2, cm, 4, cm, MESA, false);
                r.cofre(w - 1, 2, "almacen", WEST);
            }
            case "laboratorio" -> {
                piso(r, Blocks.SMOOTH_STONE);
                for (int i = 1; i < w - 1; i++) {
                    r.mFondo(i, 1, i % 4 == 0 ? ANALIZADOR : i % 4 == 1 ? MICROSCOPIO : i % 4 == 2 ? CONSOLA : MESA);
                    if (i % 4 == 0) r.m(i, 3, f - 1, PANTALLA, puerta);
                }
                // Islas de trabajo repartidas a lo largo, desparejas, con mamparas de vidrio entre ellas.
                for (int c = 7, n = 0; c < w - 6; c += 8 + azar(c, h) % 3, n++) {
                    int desde = 3 + azar(c, n) % 3, hasta = f - 4 - azar(n, c) % 3;
                    for (int k = desde; k <= hasta; k++) {
                        r.m(c, 1, k, k % 3 == 0 ? MICROSCOPIO : MESA, WEST);
                        r.m(c + 1, 1, k, k % 3 == 1 ? ANALIZADOR : MESA, EAST);
                        if (k % 3 == 0) {
                            silla(r, c - 1, k, EAST);
                            silla(r, c + 2, k, WEST);
                        }
                    }
                    r.poner(c, 2, desde, Blocks.BREWING_STAND);
                    r.poner(c + 1, 2, hasta, Blocks.FLOWER_POT);
                    if (n % 2 == 1 && c + 5 < w - 2) {
                        r.caja(c + 4, 1, f - 7, c + 4, 3, f - 2, Blocks.LIGHT_BLUE_STAINED_GLASS);
                        r.m(c + 4, 1, 2, TANQUE, puerta);
                        r.m(c + 4, 2, 2, TANQUE, puerta);
                    }
                }
                for (int i = 2; i < w - 2; i += 7) r.poner(i, 0, cm, b(Contenido.LUZ_NAVE));
                // Banco de química contra una pared.
                r.m(0, 1, 4, DESTILADOR, EAST);
                r.m(0, 1, 6, CENTRIFUGA, EAST);
                r.m(0, 1, 8, SINTETIZADOR, EAST);
                r.m(0, 1, 9, MESA, EAST);
                r.poner(0, 2, 9, Blocks.BREWING_STAND);
                for (int k = 3; k < f - 3; k += 3) {
                    r.m(w - 1, 1, k, TANQUE, WEST);
                    r.m(w - 1, 2, k, TANQUE, WEST);
                }
                r.cofre(w - 1, 1, "medico", WEST);
            }
            case "reactivos", "farmacia" -> {
                piso(r, Blocks.WHITE_CONCRETE);
                for (int i = 2; i < w - 2; i += 4) {
                    for (int k = 4; k < f - 2; k++) {
                        r.poner(i, 1, k, Blocks.SMOOTH_QUARTZ);
                        r.poner(i, 2, k, azar(i, k) % 3 == 0 ? Blocks.BREWING_STAND : Blocks.FLOWER_POT);
                        r.poner(i, 3, k, Blocks.QUARTZ_SLAB);
                    }
                }
                r.mFondo(1, 1, NEVERA);
                r.mFondo(w - 2, 1, CONSOLA);
                r.cofre(cw, f - 1, "medico", puerta);
                r.cofre(0, 2, "medico", EAST);
            }
            case "enfermeria" -> {
                piso(r, Blocks.WHITE_CONCRETE);
                for (int i = 2; i < w - 6; i += 5) {
                    r.m(i, 1, f - 2, CAMILLA, puerta);
                    r.m(i + 1, 1, f - 1, MONITOR_VITAL, puerta);
                    r.caja(i + 3, 1, f - 4, i + 3, 3, f - 1, Blocks.WHITE_WOOL);
                }
                for (int i = 3; i < w - 12; i += 8) {
                    r.m(i, 1, 4, CAMILLA, atras);
                    r.m(i + 1, 1, 4, MONITOR_VITAL, atras);
                }
                // Mostrador curvo del médico.
                int[][] curva = {{-9, 6}, {-8, 7}, {-7, 8}, {-6, 8}, {-5, 7}};
                for (int[] c : curva) r.m(w + c[0], 1, c[1], MESA, puerta);
                silla(r, w - 7, 9, puerta);
                r.m(w - 1, 1, 3, LAVABO, WEST);
                r.m(w - 1, 1, 5, SINTETIZADOR, WEST);
                r.m(w - 1, 1, 6, DESTILADOR, WEST);
                r.cofre(w - 1, 9, "medico", WEST);
            }
            case "celdas" -> {
                piso(r, Blocks.CRACKED_DEEPSLATE_TILES);
                r.caja(0, 1, cm, w - 1, 5, cm, Blocks.IRON_BARS);
                for (int i = 0; i + 6 < w; i += 7) {
                    r.caja(i, 1, cm, i, 5, f - 1, b(Contenido.HORMIGON));
                    r.caja(i + 3, 1, cm, i + 4, 2, cm, Blocks.AIR);
                    r.m(i + 1, 1, f - 2, LITERA, puerta);
                    r.m(i + 5, 1, f - 1, LAVABO, puerta);
                    r.poner(i + 3, 6, f - 3, b(Contenido.BALIZA_NERV));
                    silla(r, i + 3, cm - 3, atras);
                }
                r.m(1, 1, 1, CONSOLA, atras);
                r.m(2, 1, 1, MONITOR, atras);
            }
            case "descontaminacion" -> {
                piso(r, Blocks.LIGHT_GRAY_CONCRETE);
                r.caja(0, 1, cm, w - 1, 5, cm, Blocks.GLASS);
                r.caja(cw - 1, 1, cm, cw, 2, cm, Blocks.AIR);
                for (int i = 1; i < w - 1; i += 3) {
                    r.m(i, 1, cm - 2, DUCHA, atras);
                    r.mFondo(i, 1, TAQUILLA);
                    r.poner(i, 0, cm, b(Contenido.LUZ_NAVE));
                }
                r.m(w - 1, 1, 2, MONITOR_VITAL, WEST);
            }
            case "botanico" -> {
                piso(r, Blocks.PURPLE_TERRACOTTA);
                BlockState tierra = Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
                // Canteros en bloques con el paso al medio.
                for (int k0 : new int[] {2, cm + 2}) {
                    for (int i0 = 2; i0 + 3 < w - 1; i0 += 6) {
                        r.caja(i0, 0, k0, i0 + 3, 0, k0 + 4, tierra);
                        r.caja(i0 + 1, 0, k0 + 2, i0 + 2, 0, k0 + 2, Blocks.WATER);
                        for (int k = k0; k <= k0 + 4; k++) {
                            if (k == k0 + 2) continue;
                            r.caja(i0, 1, k, i0 + 3, 1, k, b(Contenido.NARANJO).setValue(NaranjoBlock.EDAD, azar(i0 + h, k0) % 4));
                        }
                        r.caja(i0, 5, k0 + 2, i0 + 3, 5, k0 + 2, b(Contenido.LAMPARA_UV));
                    }
                }
                r.poner(0, 1, f - 1, Blocks.FLOWERING_AZALEA);
                r.poner(w - 1, 1, f - 1, Blocks.AZALEA);
                r.m(0, 1, cm, LAVABO, EAST);
                r.poner(w - 1, 1, cm, Blocks.COMPOSTER);
                r.cofre(w - 1, 2, "boveda", WEST);
            }
            case "agricola" -> {
                for (int i = 1; i < w - 3; i++) r.mFondo(i, 1, i % 3 == 0 ? MONITOR : CONSOLA);
                for (int k = f - 6; k < f - 1; k++) r.m(w - 1, 1, k, MESA, WEST);
                silla(r, cw, f - 2, atras);
                silla(r, w - 2, f - 4, EAST);
                r.caja(0, 1, 3, 0, 3, f - 6, Blocks.BOOKSHELF);
                r.poner(2, 1, 3, Blocks.COMPOSTER);
                r.cofre(0, 1, "boveda", EAST);
            }
            case "agua" -> {
                // Cilindros de distinto tamaño unidos por tuberías.
                int i = 1;
                while (i + 4 < w) {
                    int radio = 1 + azar(i, h) % 2, k = f - 3 - radio - azar(h, i) % 3;
                    for (int[] c : new int[][] {{i + radio, k}, {i + radio, 5 + radio}}) {
                        r.caja(c[0] - radio, 1, c[1] - radio + 1, c[0] + radio, 4, c[1] + radio - 1, Blocks.CYAN_STAINED_GLASS);
                        r.caja(c[0] - radio + 1, 1, c[1] - radio, c[0] + radio - 1, 4, c[1] + radio, Blocks.CYAN_STAINED_GLASS);
                        r.caja(c[0], 1, c[1], c[0], 3, c[1], Blocks.SEA_LANTERN);
                        r.caja(c[0], 5, c[1], c[0], 5, c[1], b(Contenido.CASCO_NAVE));
                    }
                    r.caja(i + radio, 6, 5 + radio, i + radio, 6, k, b(Contenido.TUBERIA));
                    i += 2 * radio + 3;
                }
                r.m(w - 1, 1, 2, CONSOLA, WEST);
                r.m(w - 1, 1, 3, ANALIZADOR, WEST);
            }
            case "soporte", "maquinas" -> {
                piso(r, Blocks.POLISHED_DEEPSLATE);
                for (int i = 2; i + 4 < w; i += 8 + h % 3) {
                    int k = 4 + azar(i, h) % 4, alto = 2 + azar(h, i) % 3;
                    r.caja(i, 1, k, i + 4, alto, k + 3, b(Contenido.CASCO_NAVE));
                    r.caja(i + 1, 1, k, i + 2, alto + 1, k + 3, b(Contenido.CASCO_NAVE_FRANJA));
                    r.caja(i + 3, alto, k + 1, i + 3, 5, k + 1, b(Contenido.TUBERIA));
                    r.m(i + 1, 1, k - 1, GENERADOR, puerta);
                    r.m(i + 4, 1, k - 1, MONITOR_VITAL, puerta);
                }
                for (int i = 2; i < w - 2; i += 4) r.mFondo(i, 1, tipo.equals("soporte") ? TANQUE : GENERADOR);
                r.poner(0, 1, f - 3, Blocks.ANVIL);
                r.poner(0, 1, f - 4, Blocks.CRAFTING_TABLE);
                r.cofre(w - 1, 3, "nave", WEST);
            }
            case "turbinas" -> {
                piso(r, Blocks.POLISHED_DEEPSLATE);
                // Dos turbinas acostadas con sus anillos.
                for (int k : new int[] {5, f - 6}) {
                    r.caja(4, 1, k - 1, w - 5, 3, k + 1, b(Contenido.CASCO_NAVE));
                    for (int i = 6; i < w - 6; i += 7) r.caja(i, 1, k - 2, i + 1, 4, k + 2, b(Contenido.CASCO_NAVE_FRANJA));
                    r.caja(1, 2, k, 3, 2, k, eje(b(Contenido.TUBERIA), Direction.Axis.X));
                    r.caja(w - 4, 2, k, w - 2, 2, k, eje(b(Contenido.TUBERIA), Direction.Axis.X));
                    r.m(3, 1, k, GENERADOR, WEST);
                }
                for (int i = 4; i < w - 4; i += 5) r.m(i, 1, cm, i % 2 == 0 ? MONITOR_VITAL : CONSOLA, puerta);
            }
            case "estibas", "almacen", "carga" -> {
                // Palés en grupos, con alturas distintas y pasillos irregulares.
                for (int i = 1; i + 2 < w - 1; i += 4 + azar(i, h) % 2) {
                    for (int k = 4; k + 2 < f; k += 5) {
                        int alto = azar(i + h, k) % 4;
                        if (alto == 0) continue;
                        Block caja = azar(k, i) % 3 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.BARREL;
                        r.caja(i, 1, k, i + 1, alto, k + 2, caja);
                        r.m(i + 2, 1, k + azar(i, k) % 3, CAJA_MILITAR, WEST);
                    }
                }
                r.cofre(0, 2, "almacen", EAST);
                r.cofre(w - 1, f - 3, "nave", WEST);
            }
            case "reserva" -> {
                // Escondite: cajas apiladas al azar y un conducto bajo por donde solo pasa la gata.
                for (int i = 0; i < w; i++) {
                    for (int k = 4; k < f; k++) {
                        int n = azar(i * 31 + h, k) % 9;
                        if (n < 3) r.caja(i, 1, k, i, 1 + n, k, n == 1 ? Blocks.SPRUCE_PLANKS : Blocks.BARREL);
                    }
                }
                r.caja(1, 2, f - 3, w - 2, 2, f - 3, b(Contenido.CASCO_NAVE));
                r.caja(1, 1, f - 3, w - 2, 1, f - 3, Blocks.AIR);
                r.caja(1, 1, f - 4, w - 2, 1, f - 4, b(Contenido.CASCO_NAVE));
                r.caja(1, 1, f - 2, w - 2, 1, f - 2, b(Contenido.CASCO_NAVE));
                r.cofre(w - 2, f - 1, "almacen", puerta);
                r.poner(2, 4, cm, b(Contenido.BALIZA_NERV));
            }
            case "hangar" -> {
                piso(r, Blocks.POLISHED_ANDESITE);
                aeronave(r, cw, cm);
                for (int i : new int[] {1, w - 2}) {
                    r.m(i, 1, 3, GENERADOR, puerta);
                    r.m(i, 1, f - 2, CAJA_MILITAR, puerta);
                }
                r.caja(2, 6, 2, w - 3, 6, 2, b(Contenido.VIGA_OXIDADA));
                r.caja(2, 0, 2, w - 3, 0, 2, Blocks.YELLOW_CONCRETE);
                for (int i = 4; i < 10; i++) r.mFondo(i, 1, CONSOLA);
                for (int i = w - 10; i < w - 4; i += 2) r.m(i, 1, 1, BARRIL_LCL, atras);
                r.cofre(w - 1, cm, "nave", WEST);
            }
            case "bahia" -> {
                r.caja(1, 0, 1, w - 2, 0, f - 2, b(Contenido.ASFALTO_RAYADO));
                r.caja(3, 0, 3, w - 4, 0, f - 4, b(Contenido.ASFALTO));
                // Plataforma de embarque en u = -15, v = 0.
                r.o().poner(-15, r.s(), 0, b(Contenido.ASCENSOR));
                for (int i = 2; i < w - 1; i += 6) {
                    r.poner(i, 0, 1, b(Contenido.LUZ_NAVE));
                    r.poner(i, 0, f - 2, b(Contenido.LUZ_NAVE));
                }
                for (int k : new int[] {2, f - 3}) {
                    r.m(1, 1, k, GENERADOR, EAST);
                    r.m(w - 2, 1, k, GENERADOR, WEST);
                }
                r.mFondo(4, 1, CONSOLA);
                r.mFondo(5, 1, PANTALLA);
            }
            case "montacargas" -> {
                // Caja del ascensor en el medio, con paneles a ambos lados.
                r.caja(cw - 1, 1, cm - 2, cw + 1, 6, cm + 2, b(Contenido.CASCO_NAVE));
                r.caja(cw - 1, 4, cm - 2, cw + 1, 4, cm + 2, b(Contenido.CASCO_NAVE_FRANJA));
                r.m(cw - 2, 1, cm, PANEL_ASCENSOR, WEST);
                r.m(cw + 2, 1, cm, PANEL_ASCENSOR, EAST);
                r.m(0, 1, 2, EXTINTOR, EAST);
                r.m(0, 1, f - 2, CAJA_MILITAR, EAST);
            }
            case "distribuidor" -> {
                piso(r, Blocks.POLISHED_ANDESITE);
                for (int k = 3; k < f - 2; k += 2) r.m(0, 1, k, k % 4 == 1 ? MONITOR_VITAL : CONSOLA, EAST);
                r.caja(cw, 1, cm - 1, cw + 2, 2, cm + 1, b(Contenido.CASCO_NAVE));
                r.caja(cw + 1, 3, cm, cw + 1, 6, cm, b(Contenido.TUBERIA));
                r.m(w - 1, 1, f - 3, TAQUILLA, WEST);
            }
            case "armeria" -> {
                piso(r, Blocks.POLISHED_DEEPSLATE);
                for (int i = 0; i < w; i++) {
                    r.mFondo(i, 1, TAQUILLA);
                    if (i % 4 != 0) r.mFondo(i, 2, TAQUILLA);
                }
                for (int i = 4; i < w - 4; i += 7) {
                    r.caja(i, 1, 6, i, 3, f - 6, Blocks.IRON_BARS);
                    r.m(i + 1, 1, 7, CAJA_MILITAR, EAST);
                    r.m(i + 1, 1, 10, CAJA_MILITAR, EAST);
                }
                r.poner(1, 1, 3, Blocks.SMITHING_TABLE);
                r.poner(2, 1, 3, Blocks.GRINDSTONE);
                r.cofre(w - 2, 3, "nave", WEST);
            }
            case "gimnasio" -> {
                piso(r, Blocks.GRAY_WOOL);
                int ring = Math.min(11, w / 2);
                r.caja(2, 0, 5, ring, 0, f - 4, Blocks.BLUE_WOOL);
                for (int i : new int[] {2, ring}) {
                    for (int k : new int[] {5, f - 4}) r.caja(i, 1, k, i, 2, k, Blocks.OAK_FENCE);
                }
                for (int i = ring + 3; i < w - 2; i += 3) {
                    r.caja(i, 2, 8, i, 6, 8, Blocks.IRON_CHAIN);
                    r.poner(i, 1, 8, Blocks.HAY_BLOCK);
                    r.mFondo(i, 1, TAQUILLA);
                    silla(r, i, f - 4, atras);
                }
                r.m(w - 1, 1, 3, CAFETERA, WEST);
                r.m(w - 1, 1, 5, MONITOR_VITAL, WEST);
            }
            case "memorial" -> {
                piso(r, Blocks.BLACK_WOOL);
                for (int i = 2; i < w - 2; i += 3) {
                    for (int k = 4 + i % 2; k < f - 3; k += 4) {
                        r.poner(i, 1, k, Blocks.POLISHED_BLACKSTONE_WALL);
                        r.poner(i, 2, k, Blocks.POLISHED_BLACKSTONE_SLAB);
                        r.poner(i, 1, k - 1, Blocks.RED_CANDLE.defaultBlockState()
                                .setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
                    }
                }
                r.caja(cw - 4, 1, f - 1, cw + 4, 4, f - 1, Blocks.POLISHED_BLACKSTONE);
                r.o().cartel(r.u() + cw, r.s() + 3, r.v(f - 2), puerta, "NO OLVIDAR", "SEGUIR VIVOS");
                silla(r, 3, 1, atras);
                silla(r, w - 4, 1, atras);
            }
            case "servidores" -> {
                piso(r, Blocks.BLACK_CONCRETE);
                for (int i = 2; i < w - 2; i += 3) {
                    int largo = 4 + azar(i, h) % Math.max(1, f - 9);
                    for (int k = f - 2 - largo; k < f - 2; k++) {
                        r.m(i, 1, k, SERVIDOR, WEST);
                        r.m(i, 2, k, SERVIDOR, WEST);
                        r.poner(i, 3, k, b(Contenido.CASCO_NAVE));
                    }
                    r.caja(i, 4, f - 3, i, 5, f - 3, b(Contenido.CABLE));
                }
                r.m(1, 1, 1, CONSOLA, atras);
                r.m(2, 1, 1, MESA_TACTICA, atras);
            }
            case "sincro" -> {
                piso(r, Blocks.BLACK_CONCRETE);
                for (int i = 4; i < w - 3; i += 7) {
                    r.caja(i - 2, 0, cm - 3, i + 2, 0, cm + 3, Blocks.SHROOMLIGHT);
                    r.caja(i - 2, 1, cm - 3, i + 2, 1, cm + 3, Blocks.ORANGE_STAINED_GLASS);
                    r.caja(i - 1, 1, cm - 2, i + 1, 1, cm + 2, Blocks.AIR);
                    r.m(i, 1, cm, CAPSULA, puerta);
                    r.m(i, 1, cm - 5, CONSOLA, atras);
                }
            }
            default -> { }
        }
    }

    private static void aeronave(Sala r, int i, int k) {
        BlockState casco = b(Contenido.CASCO_NAVE), franja = b(Contenido.CASCO_NAVE_FRANJA);
        r.caja(i - 2, 2, k - 4, i + 2, 3, k + 4, casco);
        r.caja(i - 1, 3, k - 6, i + 1, 3, k + 6, casco);
        r.caja(i - 4, 2, k - 6, i + 3, 3, k - 5, franja);
        r.caja(i - 4, 2, k + 5, i + 3, 3, k + 6, franja);
        r.caja(i - 1, 4, k - 3, i + 1, 4, k - 1, Blocks.TINTED_GLASS);
        r.caja(i - 1, 1, k - 2, i - 1, 1, k - 2, Blocks.IRON_BARS);
        r.caja(i + 1, 1, k + 2, i + 1, 1, k + 2, Blocks.IRON_BARS);
    }

    /** Salas de turbinas de popa, en todas las cubiertas. */
    static void popa(Obra o) {
        for (int p = 0; p < 5; p++) {
            int s = p * C;
            for (int lado : new int[] {-1, 1}) {
                for (int u = -240; u <= -200; u += 20) {
                    int v = lado * 4;
                    o.caja(u, s + 1, v - 2, u + 14, s + 4, v + 2, b(Contenido.CASCO_NAVE));
                    for (int k = 2; k <= 12; k += 5) o.caja(u + k, s + 1, v - 3, u + k + 1, s + 5, v + 3, b(Contenido.CASCO_NAVE_FRANJA));
                    o.caja(u + 15, s + 3, v, u + 18, s + 3, v, eje(b(Contenido.TUBERIA), Direction.Axis.X));
                    o.mueble(u + 4, s + 1, lado * 8, GENERADOR, lado > 0 ? SOUTH : NORTH);
                    o.mueble(u + 9, s + 1, lado * 8, MONITOR_VITAL, lado > 0 ? SOUTH : NORTH);
                    o.mueble(u + 8, s + 1, lado * 18, BARRIL_LCL, NORTH);
                    o.mueble(u + 11, s + 1, lado * 18, CAJA_MILITAR, NORTH);
                    o.poner(u + 3, s + 6, lado * 16, b(Contenido.LUZ_NAVE));
                    o.poner(u + 13, s + 6, lado * 7, b(Contenido.BALIZA_NERV));
                    o.caja(u + 2, s + 1, lado * 16, u + 6, s + 3, lado * 16, Blocks.IRON_BARS);
                }
            }
            o.mueble(-183, s + 1, 6, CONSOLA, WEST);
            o.mueble(-183, s + 1, -6, PANTALLA, WEST);
            o.mueble(-185, s + 1, 0, PANEL_ASCENSOR, EAST);
            o.cartel(-181, s + 3, 0, WEST, "PROPULSION", "usar proteccion");
            o.caja(-180, s + 1, -2, -180, s + 6, 2, b(Contenido.CASCO_NAVE));
        }
    }

    /** Cinco pisos de la ciudadela, unidos por una escalera. */
    static void ciudadela(Obra o) {
        int h0 = TECHO + 1;
        String[][] nombres = {{"VESTIBULO", "de vuelo"}, {"RADAR", ""}, {"OBSERVATORIO", ""}, {"DESPACHO", "comandancia"}, {"MIRADOR", ""}};
        for (int i = 0; i < 5; i++) {
            int h = h0 + i * 7;
            o.cartel(-41, h + 2, -5, EAST, nombres[i][0], nombres[i][1]);
            for (int u = -46; u <= -10; u += 3) {
                if (i == 0 || i == 1) {
                    o.mueble(u, h, i == 0 ? 8 : 9, i == 0 ? TAQUILLA : SERVIDOR, NORTH);
                    o.mueble(u, h, -8, CONSOLA, SOUTH);
                    o.mueble(u, h, -6, SILLA, NORTH);
                } else if (i == 2) {
                    o.mueble(u, h, 8, PANTALLA, NORTH);
                    o.mueble(u, h, 4, SOFA, SOUTH);
                } else if (i == 3 && u % 2 == 0) {
                    o.poner(u, h, 9, Blocks.BOOKSHELF);
                    o.poner(u, h + 1, 9, Blocks.BOOKSHELF);
                }
            }
            if (i == 3) {
                o.mueble(-20, h, 0, BUTACA, WEST);
                o.mueble(-22, h, 0, MESA, WEST);
                o.mueble(-22, h, 1, CONSOLA, EAST);
                o.mueble(-28, h, 0, SILLA, EAST);
                o.caja(-32, h - 1, -6, -14, h - 1, 6, Blocks.RED_WOOL);
            }
            if (i == 4) {
                o.mueble(-12, h, 0, BUTACA, EAST);
                o.mueble(-12, h, 2, RADIO, WEST);
                o.mueble(-12, h, -2, CAFETERA, WEST);
            }
            o.mueble(-30, h, 0, MESA_TACTICA, NORTH);
        }
        escalera(o, -40, -5, h0, h0 + 4 * 7 + 1);
    }

    /** Hangar abierto de proa: jaula de contención sobre una pileta, muelles y suministros. */
    static void hangarDeProa(Obra o) {
        int s = C;
        // Pileta de LCL con pórtico de sujeción y cadenas.
        o.caja(105, s - 1, -9, 145, s - 1, 9, Blocks.SHROOMLIGHT);
        o.caja(105, s, -9, 145, s, 9, Blocks.ORANGE_STAINED_GLASS);
        for (int u = 105; u <= 145; u += 10) {
            for (int lado : new int[] {-1, 1}) {
                o.caja(u, s + 1, lado * 11, u + 1, s + 14, lado * 11, Blocks.RED_CONCRETE);
                o.caja(u, s + 1, lado * 10, u + 1, s + 1, lado * 10, Blocks.YELLOW_CONCRETE);
                o.caja(u, s + 6, lado * 7, u, s + 13, lado * 7, Blocks.IRON_CHAIN);
                o.poner(u, s + 15, lado * 11, b(Contenido.BALIZA_NERV));
            }
            o.caja(u, s + 14, -11, u + 1, s + 14, 11, b(Contenido.VIGA_OXIDADA));
        }
        for (int lado : new int[] {-1, 1}) {
            // Pasarela de inspección alrededor.
            o.caja(100, s, lado * 12, 150, s, lado * 14, b(Contenido.ASFALTO_RAYADO));
            for (int u = 102; u <= 148; u += 6) o.mueble(u, s + 1, lado * 14, CONSOLA, lado > 0 ? NORTH : SOUTH);
        }
        for (int u = 66; u <= 96; u += 6) {
            for (int lado : new int[] {-1, 1}) {
                o.mueble(u, s + 1, lado * 20, CAJA_MILITAR, WEST);
                o.mueble(u, s + 1, lado * 22, BARRIL_LCL, WEST);
                o.mueble(u + 2, s + 1, lado * 20, GENERADOR, WEST);
                o.poner(u, s + 1, lado * 24, Blocks.BARREL);
                o.poner(u, s + 2, lado * 24, Blocks.BARREL);
            }
        }
        for (int v = -6; v <= 6; v += 3) {
            o.mueble(62, s + 1, v, v == 0 ? MESA_TACTICA : CONSOLA, EAST);
            o.mueble(64, s + 1, v, SILLA, WEST);
        }
        o.cartel(61, s + 5, 5, EAST, "JAULA 2", "no acercarse");
        o.cartel(61, s + 5, -5, EAST, "HANGAR", "DE PROA");
    }

    /** Puertas desde la cubierta de mando a las pasarelas de las alas. */
    static void alas(Obra o) {
        int s = 4 * C;
        for (int lado : new int[] {-1, 1}) {
            o.caja(-72, s + 1, lado * 38, -68, s + 3, lado * 40, Blocks.AIR);
            o.caja(-72, s, lado * 39, -68, s, lado * 40, b(Contenido.ASFALTO));
            o.cartel(-73, s + 2, lado * 38, lado > 0 ? NORTH : SOUTH, "PASARELA", "exterior");
        }
    }

    /** Corredor de la quilla y contenedores huecos, con escaleras. */
    static void quilla(Obra o) {
        o.caja(-98, -13, -6, 28, -11, 6, Blocks.AIR);
        for (int u = -94; u <= 24; u += 8) {
            o.poner(u, -14, 0, b(Contenido.LUZ_NAVE));
            o.mueble(u + 3, -13, 6, u % 3 == 0 ? CAJA_MILITAR : BARRIL_LCL, NORTH);
        }
        int i = 0;
        for (int u = -92; u <= 10; u += 17, i++) {
            for (int lado : new int[] {-1, 1}) {
                o.caja(u + 1, -21, lado * 10, u + 12, -14, lado * 17, Blocks.AIR);
                o.caja(u + 6, -13, lado * 7, u + 7, -12, lado * 10, Blocks.AIR);
                o.poner(u + 10, -14, lado * 14, farol());
                for (int k = 2; k <= 11; k += 3) o.poner(u + k, -21, lado * 16, Blocks.BARREL);
                o.mueble(u + 3, -21, lado * 16, CAJA_MILITAR, lado > 0 ? NORTH : SOUTH);
                if (i % 2 == 0) o.cofre(u + 9, -21, lado * 16, "almacen", lado > 0 ? NORTH : SOUTH);
                Direction mira = lado > 0 ? SOUTH : NORTH;
                o.caja(u + 6, -21, lado * 10, u + 6, -13, lado * 10,
                        Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, mira));
            }
        }
        // Escalera desde el hangar ventral.
        o.caja(-60, -13, 4, -60, 0, 4, b(Contenido.CASCO_NAVE));
        o.caja(-60, -13, 5, -60, 1, 5, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, SOUTH));
    }

    private Interior() { }
}
