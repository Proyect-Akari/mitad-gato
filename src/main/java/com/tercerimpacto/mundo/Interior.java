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

    /** Qué hay en cada tramo de 30 bloques, de popa a proa. Cubierta 0 = hangar ventral. */
    private static final String[][] BABOR = {
            {"maquinas", "maquinas", "tanques", "carga", "almacen", "reserva", "almacen", "armeria", "tanques", "tanques", "carga", "hangar", "hangar", "reserva", "almacen", "hangar", "hangar", "carga", "armeria", "maquinas", "reserva"},
            {"carga", "almacen", "tanques", "carga", "armeria", "gimnasio", "carga", "tanques", "gimnasio", "carga", "armeria", "almacen", "memorial", "reserva", "gimnasio", "memorial", "armeria", "carga", "hangar", "almacen", "reserva"},
            {"invernadero", "invernadero", "laboratorio", "enfermeria", "farmacia", "celda", "control", "farmacia", "enfermeria", "enfermeria", "sincro", "tanques", "laboratorio", "laboratorio", "sincro", "laboratorio", "invernadero", "enfermeria", "tanques", "control", "sincro"},
            {"dormitorio", "duchas", "comedor", "cocina", "lavanderia", "descanso", "duchas", "dormitorio", "dormitorio", "cocina", "descanso", "oficiales", "misato", "pilotos", "dormitorio", "comedor", "descanso", "pilotos", "oficiales", "duchas", "cocina"},
            {"servidores", "control", "registro", "comunicaciones", "informes", "mapas", "servidores", "control", "registro", "servidores", "mando", "comunicaciones", "mando", "mando", "reunion", "mando", "registro", "mapas", "control", "comandancia", "puente"}};
    private static final String[][] ESTRIBOR = {
            {"maquinas", "tanques", "carga", "almacen", "reserva", "maquinas", "maquinas", "carga", "gimnasio", "almacen", "armeria", "hangar", "hangar", "reserva", "hangar", "hangar", "carga", "armeria", "maquinas", "reserva", "almacen"},
            {"almacen", "tanques", "carga", "armeria", "gimnasio", "carga", "almacen", "carga", "memorial", "tanques", "almacen", "descanso", "almacen", "reserva", "memorial", "armeria", "carga", "hangar", "almacen", "reserva", "gimnasio"},
            {"invernadero", "laboratorio", "enfermeria", "farmacia", "celda", "invernadero", "duchas", "celda", "celda", "sincro", "invernadero", "invernadero", "invernadero", "informes", "laboratorio", "invernadero", "enfermeria", "tanques", "control", "sincro", "sincro"},
            {"duchas", "comedor", "cocina", "lavanderia", "descanso", "dormitorio", "duchas", "dormitorio", "dormitorio", "lavanderia", "comedor", "comedor", "oficiales", "pilotos", "comedor", "descanso", "pilotos", "oficiales", "duchas", "cocina", "dormitorio"},
            {"control", "registro", "comunicaciones", "informes", "mapas", "servidores", "control", "duchas", "comunicaciones", "registro", "informes", "mapas", "mapas", "mando", "mando", "registro", "mapas", "control", "comandancia", "reunion", "puente"}};
    private static final String[][] CENTRAL = {
            {"tanques", "carga", "almacen", "reserva", "maquinas", "maquinas", "maquinas", "carga", "reserva", "carga", "carga", "bahia", "carga", "almacen", "hangar", "carga", "armeria", "maquinas", "reserva", "almacen", "hangar"},
            {"tanques", "carga", "armeria", "gimnasio", "carga", "almacen", "maquinas", "carga", "almacen", "gimnasio", "carga", "memorial", "armeria", "almacen", "armeria", "carga", "hangar", "almacen", "reserva", "gimnasio", "memorial"},
            {"laboratorio", "enfermeria", "farmacia", "celda", "invernadero", "invernadero", "maquinas", "servidores", "enfermeria", "laboratorio", "invernadero", "sincro", "laboratorio", "informes", "invernadero", "enfermeria", "tanques", "control", "sincro", "sincro", "laboratorio"},
            {"comedor", "cocina", "lavanderia", "descanso", "dormitorio", "duchas", "maquinas", "lavanderia", "descanso", "dormitorio", "comedor", "descanso", "oficiales", "memorial", "descanso", "pilotos", "oficiales", "duchas", "cocina", "dormitorio", "comedor"},
            {"registro", "comunicaciones", "informes", "mapas", "servidores", "control", "servidores", "control", "comandancia", "reunion", "reunion", "mapas", "mando", "mando", "registro", "mapas", "control", "comandancia", "reunion", "mando", "puente"}};

    private static BlockState b(DeferredBlock<? extends Block> bloque) {
        return bloque.get().defaultBlockState();
    }

    private static BlockState eje(BlockState e, Direction.Axis a) {
        return e.setValue(RotatedPillarBlock.AXIS, a);
    }

    private static BlockState farol() {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    static void cubiertas(Obra o) {
        for (int p = 0; p < 5; p++) {
            int s = p * C;
            for (int u = -429; u <= FRENTE; u++) {
                int w = Nave.manga(u) - 1;
                o.caja(u, s, -w, u, s, w, b(Contenido.HORMIGON));
            }
            pasillos(o, p, s);
            for (int i = 0; i < TRAMOS; i++) {
                int u0 = CUERPO + i * 30;
                if (!o.toca(u0, u0 + 30)) continue;
                sala(o, u0, s, -15, -1, 23, BABOR[p][i], p);
                sala(o, u0, s, 15, 1, 23, ESTRIBOR[p][i], p);
                sala(o, u0, s, -9, 1, 17, CENTRAL[p][i], p);
            }
        }
        for (int u : new int[] {-301, -181, -121, -1, 45, 165, 255}) escalera(o, u, -12, 1, TECHO + 1);
        for (int u : new int[] {-330, -270, -210, -150, -90, -30, 30, 90, 150, 210}) conducto(o, u);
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
            Direction deDentro = lado > 0 ? SOUTH : NORTH, deFuera = deDentro.getOpposite();
            for (int u = CUERPO; u < FRENTE; u += 6) {
                // Costillas del techo, tuberías y cables.
                o.caja(u, s + 6, Math.min(dentro, fuera), u, s + 6, Math.max(dentro, fuera), b(Contenido.VIGA_OXIDADA));
                o.poner(u + 3, s + 6, lado * 12, b(Contenido.LUZ_NAVE));
            }
            o.caja(CUERPO, s + 5, fuera, FRENTE - 1, s + 5, fuera, eje(b(Contenido.TUBERIA), Direction.Axis.X));
            o.caja(CUERPO, s + 6, lado * 11, FRENTE - 1, s + 6, lado * 11, eje(b(Contenido.CABLE), Direction.Axis.X));
            for (int i = 0; i < TRAMOS; i++) {
                int u0 = CUERPO + i * 30;
                o.mueble(u0 + 4, s + 1, dentro, EXTINTOR, deDentro);
                o.mueble(u0 + 22, s + 3, dentro, i % 3 == 0 ? MONITOR : PANTALLA, deDentro);
                o.mueble(u0 + 9, s + 1, dentro, CAJA_MILITAR, deDentro);
                o.poner(u0 + 27, s + 4, fuera, b(Contenido.BALIZA_NERV));
                if (i % 2 == 1) {
                    o.mueble(u0 + 26, s + 1, dentro, PANEL_ASCENSOR, deDentro);
                    o.cartel(u0 + 27, s + 2, dentro, deDentro, "CUBIERTA " + (5 - p), "< ascensor");
                } else {
                    o.mueble(u0 + 25, s + 1, fuera, SILLA, deFuera);
                    o.mueble(u0 + 26, s + 1, fuera, SILLA, deFuera);
                }
            }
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
            default -> new String[] {tipo, ""};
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

    private static void sala(Obra o, int u0, int s, int puerta, int dir, int fondo, String tipo, int p) {
        int pared = puerta + dir * (fondo + 1);
        // Muros a dos tonos con una franja.
        for (int[] tramo : new int[][] {{u0, u0 + 30, puerta, puerta}, {u0, u0 + 30, pared, pared},
                {u0, u0, puerta, pared}, {u0 + 30, u0 + 30, puerta, pared}}) {
            int va = Math.min(tramo[2], tramo[3]), vb = Math.max(tramo[2], tramo[3]);
            o.caja(tramo[0], s + 1, va, tramo[1], s + 6, vb, b(Contenido.HORMIGON));
            o.caja(tramo[0], s + 1, va, tramo[1], s + 1, vb, b(Contenido.CASCO_NAVE));
            o.caja(tramo[0], s + 4, va, tramo[1], s + 4, vb, b(Contenido.CASCO_NAVE));
        }
        String[] nombre = titulo(tipo);
        Direction entrada = dir > 0 ? SOUTH : NORTH;
        puertas(o, u0 + 14, s, puerta, entrada);
        o.caja(u0 + 13, s, puerta - dir, u0 + 16, s, puerta - dir, Blocks.YELLOW_CONCRETE);
        o.cartel(u0 + 17, s + 2, puerta - dir, dir > 0 ? NORTH : SOUTH, nombre[0], nombre[1]);
        if (fondo == 17) { // Las salas centrales se abren a los dos pasillos.
            puertas(o, u0 + 14, s, pared, entrada.getOpposite());
            o.caja(u0 + 13, s, pared + dir, u0 + 16, s, pared + dir, Blocks.YELLOW_CONCRETE);
            o.cartel(u0 + 17, s + 2, pared + dir, dir > 0 ? SOUTH : NORTH, nombre[0], nombre[1]);
        } else if (p > 0) { // Ventanales en las salas pegadas al casco.
            for (int u = u0 + 1; u < u0 + 30; u++) {
                if (Math.floorMod(u, 10) < 3) o.caja(u, s + 2, pared, u, s + 3, pared, Blocks.AIR);
            }
        }
        Sala sala = new Sala(o, u0 + 1, s, puerta, dir, 29, fondo);
        // Vigas y luces del techo.
        for (int i = 3; i < 29; i += 7) {
            sala.caja(i, 6, 0, i, 6, fondo - 1, b(Contenido.VIGA_OXIDADA));
        }
        for (int i = 6; i < 29; i += 7) {
            for (int k = 3; k < fondo; k += 6) sala.poner(i, 6, k, b(Contenido.LUZ_NAVE));
        }
        sala.caja(0, 5, fondo - 1, 28, 5, fondo - 1, eje(b(Contenido.TUBERIA), Direction.Axis.X));
        ambientar(sala, tipo);
        amueblar(sala, tipo);
    }

    /** Detalle común a todas las salas, en paredes y esquinas; el mobiliario propio va encima. */
    private static void ambientar(Sala r, String tipo) {
        int f = r.fondo();
        boolean habitable = switch (tipo) {
            case "comandancia", "misato", "pilotos", "oficiales", "dormitorio", "comedor", "descanso" -> true;
            default -> false;
        };
        // Luces colgantes.
        for (int i = 3; i <= 25; i += 11) {
            for (int k = 3; k < f - 2; k += 7) {
                r.poner(i, 6, k, Blocks.IRON_CHAIN);
                r.poner(i, 5, k, farol());
            }
        }
        // Paredes laterales: muebles abajo, pantallas y tuberías arriba.
        for (int k = 1; k < f - 1; k++) {
            for (int i : new int[] {0, 28}) {
                Direction mira = i == 0 ? EAST : WEST;
                switch (k % 6) {
                    case 1 -> r.m(i, 1, k, habitable ? TAQUILLA : CAJA_MILITAR, mira);
                    case 2 -> {
                        if (habitable) r.poner(i, 1, k, Blocks.BOOKSHELF);
                        else r.m(i, 1, k, CONSOLA, mira);
                        r.poner(i, 2, k, habitable ? Blocks.POTTED_FERN : Blocks.AIR);
                    }
                    case 4 -> r.poner(i, 1, k, Blocks.BARREL);
                    default -> { }
                }
                if (k % 4 == 0) r.m(i, 3, k, k % 8 == 0 ? MONITOR : PANTALLA, mira);
            }
        }
        // Pared de la puerta, a los lados de la entrada.
        for (int i = 2; i <= 26; i += 4) {
            if (i >= 10 && i <= 17) continue;
            r.m(i, 1, 0, habitable ? SILLA : i % 8 == 2 ? EXTINTOR : CAJA_MILITAR, r.alFondo());
            r.m(i, 3, 0, PANTALLA, r.alFondo());
        }
    }

    /** Alfombra o piso distinto, dejando el paso central. */
    private static void piso(Sala r, Block bloque) {
        r.caja(0, 0, 0, 12, 0, r.fondo() - 1, bloque);
        r.caja(15, 0, 0, 28, 0, r.fondo() - 1, bloque);
    }

    private static void amueblar(Sala r, String tipo) {
        int f = r.fondo();
        Direction puerta = r.aPuerta(), atras = r.alFondo();
        switch (tipo) {
            case "almacen", "carga", "reserva" -> {
                // Pasillos de estanterías con cajas apiladas a distintas alturas.
                for (int i = 1; i <= 26; i += 5) {
                    if (i >= 11 && i <= 15) continue;
                    for (int k = 2; k < f - 2; k++) {
                        if (k % 6 == 5) continue;
                        int alto = 1 + Math.floorMod(i * 7 + k * 3, 4);
                        for (int y = 1; y <= alto; y++) {
                            int t = Math.floorMod(i + k + y, 5);
                            if (t == 0) r.m(i, y, k, CAJA_MILITAR, WEST);
                            else if (t == 1 && tipo.equals("reserva")) r.m(i, y, k, BARRIL_LCL, WEST);
                            else r.poner(i, y, k, Blocks.BARREL);
                            r.poner(i + 1, y, k, t == 2 ? Blocks.SPRUCE_PLANKS : Blocks.BARREL);
                        }
                    }
                    r.caja(i, 5, 2, i + 1, 5, f - 3, Blocks.SPRUCE_SLAB);
                }
                r.cofre(0, 0, "almacen", EAST);
                r.cofre(28, 0, tipo.equals("carga") ? "almacen" : "nave", WEST);
                r.m(10, 1, 1, CONSOLA, puerta);
                r.m(17, 1, 1, EXTINTOR, puerta);
            }
            case "tanques" -> {
                for (int i = 1; i <= 25; i += 6) {
                    if (i >= 9 && i <= 15) continue;
                    for (int k = 2; k <= f - 5; k += 6) {
                        r.caja(i, 1, k, i + 2, 4, k + 2, Blocks.ORANGE_STAINED_GLASS);
                        r.caja(i + 1, 1, k + 1, i + 1, 3, k + 1, Blocks.SHROOMLIGHT);
                        r.caja(i, 5, k, i + 2, 5, k + 2, b(Contenido.CASCO_NAVE));
                        r.m(i + 1, 1, k - 1, PANTALLA, puerta);
                    }
                }
                for (int k = 2; k < f - 1; k += 3) r.m(10, 1, k, BARRIL_LCL, EAST);
                r.mFondo(17, 1, CONSOLA);
                r.mFondo(18, 1, ANALIZADOR);
            }
            case "maquinas" -> {
                piso(r, Blocks.POLISHED_DEEPSLATE);
                for (int i = 1; i <= 21; i += 10) {
                    for (int k = 3; k < f - 3; k += 6) {
                        if (i == 11) continue;
                        r.caja(i, 1, k, i + 6, 3, k + 2, b(Contenido.CASCO_NAVE));
                        r.caja(i + 2, 1, k, i + 3, 4, k + 2, b(Contenido.CASCO_NAVE_FRANJA));
                        r.caja(i + 4, 4, k + 1, i + 4, 5, k + 1, b(Contenido.TUBERIA));
                        r.m(i + 1, 1, k - 1, GENERADOR, puerta);
                        r.m(i + 5, 1, k - 1, MONITOR_VITAL, puerta);
                    }
                }
                r.mFondo(16, 1, CONSOLA);
                r.mFondo(17, 1, PANTALLA);
                r.poner(19, 1, f - 1, Blocks.ANVIL);
                r.poner(20, 1, f - 1, Blocks.BLAST_FURNACE);
                r.poner(21, 1, f - 1, Blocks.CRAFTING_TABLE);
                r.cofre(27, f - 1, "nave", puerta);
            }
            case "hangar" -> {
                piso(r, Blocks.POLISHED_ANDESITE);
                aeronave(r, 6, f / 2);
                aeronave(r, 22, f / 2);
                for (int i : new int[] {1, 11, 17, 27}) {
                    r.m(i, 1, 1, GENERADOR, puerta);
                    r.m(i, 1, f - 1, CAJA_MILITAR, puerta);
                    r.poner(i, 0, f / 2, Blocks.YELLOW_CONCRETE);
                }
                r.mFondo(9, 1, CONSOLA);
                r.mFondo(19, 1, MESA);
                r.cofre(28, 0, "nave", WEST);
            }
            case "bahia" -> {
                r.caja(1, 0, 1, 27, 0, f - 2, b(Contenido.ASFALTO_RAYADO));
                r.caja(3, 0, 3, 25, 0, f - 4, b(Contenido.ASFALTO));
                // Plataforma de embarque en u = -15, v = 0.
                r.o().poner(-15, r.s(), 0, b(Contenido.ASCENSOR));
                for (int i = 2; i <= 26; i += 6) {
                    r.poner(i, 0, 1, b(Contenido.LUZ_NAVE));
                    r.poner(i, 0, f - 2, b(Contenido.LUZ_NAVE));
                }
                for (int k : new int[] {1, f - 2}) {
                    r.m(1, 1, k, GENERADOR, EAST);
                    r.m(27, 1, k, GENERADOR, WEST);
                }
                r.mFondo(8, 1, CONSOLA);
                r.mFondo(9, 1, PANTALLA);
                r.mFondo(20, 1, MONITOR);
            }
            case "armeria" -> {
                piso(r, Blocks.POLISHED_DEEPSLATE);
                for (int i = 0; i <= 28; i++) {
                    if (i >= 12 && i <= 15) continue;
                    r.m(i, 1, f - 1, TAQUILLA, puerta);
                    r.m(i, 2, f - 1, TAQUILLA, puerta);
                }
                for (int i = 2; i <= 26; i += 4) {
                    if (i >= 10 && i <= 16) continue;
                    r.caja(i, 1, 6, i, 3, 14, Blocks.IRON_BARS);
                    r.m(i + 1, 1, 7, CAJA_MILITAR, EAST);
                    r.m(i + 1, 1, 10, CAJA_MILITAR, EAST);
                    r.poner(i + 1, 1, 13, Blocks.GRINDSTONE);
                }
                r.poner(9, 1, 2, Blocks.SMITHING_TABLE);
                r.poner(18, 1, 2, Blocks.ANVIL);
                r.cofre(1, 1, "nave", EAST);
            }
            case "gimnasio" -> {
                piso(r, Blocks.GRAY_WOOL);
                r.caja(2, 0, 5, 10, 0, f - 6, Blocks.BLUE_WOOL);
                for (int i : new int[] {2, 10}) {
                    for (int k : new int[] {5, f - 6}) r.caja(i, 1, k, i, 2, k, Blocks.OAK_FENCE);
                }
                r.caja(3, 2, 5, 9, 2, 5, Blocks.IRON_BARS);
                for (int i = 17; i <= 27; i += 3) {
                    r.poner(i, 1, 4, Blocks.TARGET);
                    r.caja(i, 1, 9, i, 3, 9, Blocks.IRON_CHAIN);
                    r.poner(i, 1, 9, Blocks.HAY_BLOCK);
                    r.m(i, 1, f - 1, TAQUILLA, puerta);
                    r.m(i + 1, 1, f - 1, TAQUILLA, puerta);
                    r.m(i, 1, f - 4, SILLA, puerta);
                }
                r.m(1, 1, f - 1, CAFETERA, puerta);
                r.m(2, 1, f - 1, RADIO, puerta);
                r.m(17, 1, 1, MONITOR_VITAL, puerta);
            }
            case "memorial" -> {
                piso(r, Blocks.BLACK_WOOL);
                // Hileras de estelas sin nombre con velas.
                for (int i = 2; i <= 26; i += 3) {
                    if (i >= 11 && i <= 16) continue;
                    for (int k = 4; k < f - 3; k += 4) {
                        r.poner(i, 1, k, Blocks.POLISHED_BLACKSTONE_WALL);
                        r.poner(i, 2, k, Blocks.POLISHED_BLACKSTONE_SLAB);
                        r.poner(i, 1, k - 1, Blocks.RED_CANDLE.defaultBlockState()
                                .setValue(net.minecraft.world.level.block.CandleBlock.LIT, true));
                    }
                }
                r.caja(9, 1, f - 1, 18, 4, f - 1, Blocks.POLISHED_BLACKSTONE);
                r.caja(13, 2, f - 2, 14, 3, f - 2, Blocks.AIR);
                r.m(6, 1, 1, SILLA, atras);
                r.m(21, 1, 1, SILLA, atras);
                r.o().cartel(r.u() + 13, r.s() + 3, r.v(f - 2), puerta, "NO OLVIDAR", "SEGUIR VIVOS");
            }
            case "control", "mando", "registro", "comunicaciones", "informes" -> {
                // Gradas de operadores mirando a un muro de pantallas.
                for (int i = 1; i <= 27; i++) {
                    r.m(i, 2, f - 1, i % 5 == 0 ? MONITOR : PANTALLA, puerta);
                    r.m(i, 3, f - 1, i % 7 == 0 ? MONITOR : PANTALLA, puerta);
                }
                for (int k = f - 7; k >= 4; k -= 6) {
                    for (int i = 2; i <= 26; i += 2) {
                        if (i >= 12 && i <= 15) continue;
                        r.m(i, 1, k, CONSOLA, puerta);
                        r.m(i, 1, k - 2, SILLA, atras);
                    }
                }
                if (tipo.equals("registro")) {
                    for (int k = 2; k < f - 4; k += 4) {
                        r.caja(1, 1, k, 9, 4, k, Blocks.BOOKSHELF);
                        r.caja(18, 1, k, 26, 4, k, Blocks.BOOKSHELF);
                    }
                }
                if (tipo.equals("comunicaciones")) {
                    for (int i = 1; i <= 27; i += 4) r.m(i, 1, 1, RADIO, puerta);
                }
                r.m(0, 1, 1, CAFETERA, EAST);
                r.cofre(28, 1, "nave", WEST);
            }
            case "servidores" -> {
                piso(r, Blocks.BLACK_CONCRETE);
                for (int i = 2; i <= 26; i += 3) {
                    if (i >= 11 && i <= 16) continue;
                    for (int k = 2; k < f - 2; k++) {
                        if (k % 7 == 0) continue;
                        r.m(i, 1, k, SERVIDOR, WEST);
                        r.m(i, 2, k, SERVIDOR, WEST);
                        r.poner(i, 3, k, b(Contenido.CASCO_NAVE));
                    }
                    r.caja(i, 4, 2, i, 5, 2, b(Contenido.CABLE));
                }
                r.mFondo(12, 1, CONSOLA);
                r.mFondo(15, 1, CONSOLA);
                r.mFondo(13, 1, MESA_TACTICA);
            }
            case "puente" -> {
                piso(r, Blocks.POLISHED_DEEPSLATE);
                // Estrado del mando con la butaca de comandancia.
                int c = f / 2;
                r.caja(4, 1, c - 3, 8, 1, c + 3, b(Contenido.CASCO_NAVE_FRANJA));
                r.m(6, 2, c, BUTACA, EAST);
                r.m(5, 2, c - 2, MONITOR_VITAL, EAST);
                r.m(5, 2, c + 2, PANTALLA, EAST);
                r.caja(3, 1, c - 3, 3, 1, c + 3, Blocks.POLISHED_DEEPSLATE_SLAB);
                r.m(12, 1, c, MESA_TACTICA, puerta);
                r.m(12, 1, c - 1, MESA_TACTICA, puerta);
                r.m(12, 1, c + 1, MESA_TACTICA, puerta);
                for (int k = 2; k < f - 2; k += 3) {
                    r.m(22, 1, k, CONSOLA, WEST);
                    r.m(20, 1, k, SILLA, EAST);
                    r.m(17, 1, k, CONSOLA, WEST);
                    r.m(15, 1, k, SILLA, EAST);
                }
                for (int i = 1; i <= 27; i++) {
                    if (i >= 12 && i <= 15) continue;
                    r.m(i, 3, f - 1, i % 4 == 0 ? MONITOR : PANTALLA, puerta);
                }
                // Ventanal hacia el hangar de proa.
                r.caja(29, 1, 0, 29, 5, f - 1, Blocks.TINTED_GLASS);
                for (int k = 0; k < f; k += 4) r.caja(29, 1, k, 29, 5, k, b(Contenido.VIGA_OXIDADA));
            }
            case "reunion", "mapas" -> {
                piso(r, Blocks.RED_WOOL);
                int c = f / 2;
                for (int i = 4; i <= 24; i++) {
                    if (i >= 12 && i <= 15) continue;
                    for (int k = c - 1; k <= c + 1; k++) r.m(i, 1, k, tipo.equals("mapas") ? MESA_TACTICA : MESA, puerta);
                    if (i % 2 == 0) {
                        r.m(i, 1, c - 3, SILLA, atras);
                        r.m(i, 1, c + 3, SILLA, puerta);
                    }
                }
                r.m(2, 1, c, BUTACA, EAST);
                for (int i = 2; i <= 26; i += 2) r.m(i, 3, f - 1, PANTALLA, puerta);
                r.m(26, 1, 1, CAFETERA, puerta);
                r.cofre(0, 0, "nave", EAST);
                for (int i = 5; i <= 23; i += 6) r.poner(i, 5, c, farol());
            }
            case "comandancia", "misato" -> {
                piso(r, Blocks.GRAY_WOOL);
                boolean desorden = tipo.equals("misato");
                r.m(2, 1, f - 2, LITERA, puerta);
                r.m(3, 1, f - 2, LITERA, puerta);
                r.m(5, 1, f - 1, NEVERA, puerta);
                r.m(6, 1, f - 1, TAQUILLA, puerta);
                r.m(7, 1, f - 1, TAQUILLA, puerta);
                r.m(3, 1, 5, SOFA, atras);
                r.m(4, 1, 5, SOFA, atras);
                r.m(3, 1, 8, MESA, puerta);
                r.m(4, 1, 8, MESA, puerta);
                r.caja(1, 0, 4, 9, 0, 10, Blocks.PURPLE_WOOL);
                r.m(22, 1, f - 3, MESA, puerta);
                r.m(23, 1, f - 3, CONSOLA, puerta);
                r.m(22, 1, f - 2, BUTACA, puerta);
                r.caja(18, 1, f - 1, 20, 3, f - 1, Blocks.BOOKSHELF);
                r.m(25, 1, 3, RADIO, puerta);
                r.m(26, 1, 3, CAFETERA, puerta);
                r.caja(17, 1, 8, 17, 4, f - 4, Blocks.IRON_BARS);
                if (desorden) {
                    // Latas, cajas de raciones y ropa por todas partes.
                    int[][] restos = {{1, 3}, {2, 9}, {7, 4}, {8, 12}, {10, 7}, {19, 4}, {20, 11}, {24, 9}, {27, 13}};
                    for (int[] p : restos) {
                        r.poner(p[0], 1, p[1], Blocks.FLOWER_POT);
                        r.poner(p[0] + 1, 1, p[1] + 1, Blocks.RED_CARPET);
                    }
                    r.m(9, 1, f - 1, NEVERA, puerta);
                    r.m(10, 1, f - 1, CAJA_MILITAR, puerta);
                }
                r.cofre(28, f - 1, "almacen", puerta);
            }
            case "pilotos" -> {
                // Asuka a popa, Mari a proa y Akari al fondo; el centro es el estar común.
                int c = 12;
                piso(r, Blocks.SPRUCE_PLANKS);
                r.caja(0, 0, 0, 10, 0, c - 1, Blocks.RED_WOOL);
                r.caja(18, 0, 0, 28, 0, c - 1, Blocks.PINK_WOOL);
                r.caja(0, 0, c + 1, 10, 0, f - 1, Blocks.GREEN_WOOL);
                for (int i : new int[] {11, 17}) {
                    r.caja(i, 1, 0, i, 5, f - 1, b(Contenido.CASCO_NAVE));
                    for (int k : new int[] {4, c + 4}) r.caja(i, 1, k, i, 3, k + 1, Blocks.AIR);
                }
                r.caja(0, 1, c, 10, 5, c, b(Contenido.CASCO_NAVE));
                r.caja(5, 1, c, 6, 3, c, Blocks.AIR);
                camarote(r, 0, 1, Blocks.RED_CARPET, CONSOLA);
                camarote(r, 18, 1, Blocks.PINK_CARPET, RADIO);
                camarote(r, 0, c + 1, Blocks.GREEN_CARPET, MONITOR);
                // Baño propio junto al pasillo de proa.
                r.caja(18, 1, c, 28, 5, c, b(Contenido.CASCO_NAVE));
                r.caja(22, 1, c, 23, 3, c, Blocks.AIR);
                r.caja(18, 0, c + 1, 28, 0, f - 1, Blocks.LIGHT_BLUE_TERRACOTTA);
                for (int i = 19; i <= 27; i += 2) {
                    r.mFondo(i, 1, DUCHA);
                    r.caja(i + 1, 1, f - 3, i + 1, 3, f - 1, Blocks.QUARTZ_BLOCK);
                }
                for (int i = 19; i <= 23; i += 2) r.m(i, 1, c + 2, LAVABO, r.alFondo());
                r.m(27, 1, c + 3, LAVADORA, WEST);
                r.m(27, 1, c + 4, LAVADORA, WEST);
                // Estar común.
                r.caja(12, 1, 6, 12, 1, 9, Blocks.RED_CARPET);
                r.m(12, 1, 10, SOFA, EAST);
                r.m(12, 1, 11, SOFA, EAST);
                r.m(16, 1, 10, NEVERA, WEST);
                r.m(16, 1, 11, CAFETERA, WEST);
                r.m(16, 1, 13, MESA, WEST);
                r.m(16, 1, 14, RACIONES, WEST);
                r.mFondo(12, 1, TAQUILLA);
                r.mFondo(15, 3, PANTALLA);
                r.poner(12, 1, 1, Blocks.POTTED_AZURE_BLUET);
                r.poner(16, 1, 1, Blocks.POTTED_CACTUS);
                r.cofre(1, f - 1, "cabana", r.aPuerta());
                r.cofre(27, 8, "almacen", WEST);
            }
            case "oficiales", "dormitorio" -> {
                boolean oficial = tipo.equals("oficiales");
                int paso = oficial ? 7 : 4;
                for (int i = 1; i <= 25; i += paso) {
                    if (i >= 10 && i <= 15) continue;
                    for (int k = 2; k < f - 2; k += oficial ? 8 : 5) {
                        r.m(i, 1, k, LITERA, EAST);
                        r.m(i, 1, k + 1, TAQUILLA, EAST);
                        r.poner(i + 1, 0, k, Blocks.BROWN_WOOL);
                        if (oficial) {
                            r.m(i + 3, 1, k, MESA, puerta);
                            r.m(i + 3, 1, k + 1, SILLA, puerta);
                            r.poner(i + 4, 1, k, Blocks.BOOKSHELF);
                            r.caja(i + 5, 1, k - 1, i + 5, 4, k + 3, b(Contenido.LONA));
                        }
                    }
                }
                r.m(17, 1, f - 1, RADIO, puerta);
                r.m(18, 1, f - 1, CAFETERA, puerta);
                r.m(10, 1, f - 1, LAVABO, puerta);
                r.cofre(28, f - 1, "almacen", puerta);
            }
            case "comedor" -> {
                piso(r, Blocks.SPRUCE_PLANKS);
                for (int k = 4; k <= f - 6; k += 5) {
                    for (int i = 2; i <= 26; i++) {
                        if (i >= 11 && i <= 16) continue;
                        r.m(i, 1, k, MESA, puerta);
                        if (i % 2 == 0) {
                            r.m(i, 1, k - 1, SILLA, atras);
                            r.m(i, 1, k + 1, SILLA, puerta);
                        }
                        if (i % 5 == 0) r.poner(i, 2, k, Blocks.FLOWER_POT);
                    }
                }
                for (int i = 2; i <= 8; i += 2) r.mFondo(i, 1, RACIONES);
                r.mFondo(19, 1, CAFETERA);
                r.mFondo(20, 1, CAFETERA);
                r.mFondo(23, 1, NEVERA);
                r.m(17, 3, f - 1, PANTALLA, puerta);
                r.cofre(28, f - 1, "comedor", puerta);
                r.cofre(0, f - 1, "comedor", puerta);
            }
            case "cocina" -> {
                piso(r, Blocks.SMOOTH_STONE);
                for (int i = 1; i <= 27; i++) {
                    if (i >= 12 && i <= 15) continue;
                    Block mesada = switch (i % 5) {
                        case 0 -> Blocks.SMOKER;
                        case 1 -> Blocks.FURNACE;
                        case 2 -> Blocks.CAULDRON;
                        default -> Blocks.SMOOTH_QUARTZ;
                    };
                    r.poner(i, 1, f - 1, mesada);
                    if (i % 3 == 0) r.poner(i, 5, f - 3, farol());
                }
                for (int i : new int[] {4, 6, 20, 22}) {
                    r.caja(i, 1, 6, i, 1, 14, Blocks.SMOOTH_QUARTZ);
                    r.poner(i, 2, 8, Blocks.CAKE);
                    r.poner(i, 2, 12, Blocks.FLOWER_POT);
                }
                r.poner(9, 1, 3, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
                r.m(1, 1, 2, NEVERA, EAST);
                r.m(1, 1, 3, NEVERA, EAST);
                r.m(27, 1, 2, RACIONES, WEST);
                r.m(27, 1, 3, RACIONES, WEST);
                r.cofre(27, 8, "comedor", WEST);
            }
            case "descanso" -> {
                piso(r, Blocks.BROWN_WOOL);
                for (int i : new int[] {3, 19}) {
                    for (int k : new int[] {3, f - 7}) {
                        r.caja(i - 1, 0, k - 1, i + 6, 0, k + 4, Blocks.RED_WOOL);
                        for (int d = 0; d < 4; d++) {
                            r.m(i + d, 1, k, SOFA, atras);
                            r.m(i + d, 1, k + 3, SOFA, puerta);
                        }
                        r.m(i + 1, 1, k + 1, MESA, puerta);
                        r.m(i + 2, 1, k + 1, MESA, puerta);
                    }
                }
                r.mFondo(2, 1, RADIO);
                r.mFondo(5, 1, CAFETERA);
                r.mFondo(6, 1, NEVERA);
                r.caja(17, 1, f - 1, 24, 3, f - 1, Blocks.BOOKSHELF);
                r.mFondo(26, 1, PANTALLA);
                r.poner(27, 1, f - 1, Blocks.JUKEBOX);
                r.poner(0, 1, 0, Blocks.POTTED_FERN);
                r.poner(28, 1, 0, Blocks.POTTED_BAMBOO);
                // Biombos de estanterías con plantas, barra y mesas pequeñas.
                for (int i : new int[] {10, 17}) {
                    for (int k = 2; k < f - 3; k++) {
                        if (k % 5 == 4) continue;
                        r.poner(i, 1, k, Blocks.BOOKSHELF);
                        r.poner(i, 2, k, k % 3 == 0 ? Blocks.POTTED_FERN : k % 3 == 1 ? Blocks.FLOWER_POT : Blocks.AIR);
                    }
                }
                for (int i : new int[] {2, 8, 18, 24}) {
                    for (int k = 9; k < f - 9; k += 4) {
                        r.m(i + 1, 1, k, MESA, puerta);
                        r.m(i, 1, k, SILLA, EAST);
                        r.m(i + 2, 1, k, SILLA, WEST);
                    }
                }
                for (int i = 8; i <= 9; i++) r.m(i, 1, f - 2, MESA, puerta);
                r.mFondo(9, 1, CAFETERA);
                r.mFondo(8, 1, RACIONES);
                r.poner(19, 1, 1, Blocks.NOTE_BLOCK);
                r.poner(20, 1, 1, Blocks.CARTOGRAPHY_TABLE);
                r.poner(8, 1, 1, Blocks.CHISELED_BOOKSHELF);
            }
            case "duchas" -> {
                piso(r, Blocks.LIGHT_BLUE_TERRACOTTA);
                for (int i = 0; i <= 28; i += 3) {
                    if (i >= 11 && i <= 15) continue;
                    r.m(i + 1, 1, f - 1, DUCHA, puerta);
                    r.caja(i, 1, f - 4, i, 3, f - 1, Blocks.QUARTZ_BLOCK);
                }
                for (int i = 2; i <= 26; i += 2) {
                    if (i >= 11 && i <= 16) continue;
                    r.m(i, 1, 7, LAVABO, atras);
                    r.poner(i, 2, 8, Blocks.GLASS_PANE);
                    r.m(i, 1, 1, TAQUILLA, atras);
                    r.m(i, 1, 4, SILLA, puerta);
                }
            }
            case "lavanderia" -> {
                piso(r, Blocks.SMOOTH_STONE);
                for (int i = 1; i <= 27; i++) {
                    if (i >= 12 && i <= 15) continue;
                    r.mFondo(i, 1, LAVADORA);
                    if (i % 2 == 0) r.mFondo(i, 2, LAVADORA);
                }
                for (int i = 3; i <= 25; i += 4) {
                    if (i >= 11 && i <= 15) continue;
                    r.caja(i, 3, 4, i, 3, f - 6, Blocks.IRON_CHAIN);
                    r.poner(i, 1, 5, Blocks.BARREL);
                    r.poner(i + 1, 1, 8, Blocks.WHITE_WOOL);
                }
                r.m(1, 1, 2, MESA, EAST);
                r.cofre(28, 2, "almacen", WEST);
            }
            case "enfermeria" -> {
                piso(r, Blocks.WHITE_CONCRETE);
                for (int i = 1; i <= 26; i += 5) {
                    if (i >= 11 && i <= 14) continue;
                    for (int k : new int[] {1, f - 2}) {
                        r.m(i, 1, k, CAMILLA, k == 1 ? atras : puerta);
                        r.m(i + 1, 1, k, MONITOR_VITAL, k == 1 ? atras : puerta);
                        r.caja(i + 3, 1, k - 1, i + 3, 3, k + 1, b(Contenido.LONA));
                    }
                }
                for (int i = 3; i <= 25; i += 4) {
                    if (i >= 11 && i <= 16) continue;
                    r.m(i, 1, f / 2, MESA, puerta);
                    r.poner(i, 2, f / 2, Blocks.BREWING_STAND);
                }
                r.m(0, 1, f / 2, LAVABO, EAST);
                r.m(0, 1, f / 2 + 2, SINTETIZADOR, EAST);
                r.m(0, 1, f / 2 + 3, DESTILADOR, EAST);
                r.cofre(28, f / 2, "medico", WEST);
            }
            case "farmacia" -> {
                piso(r, Blocks.WHITE_CONCRETE);
                for (int i = 2; i <= 26; i += 4) {
                    if (i >= 10 && i <= 16) continue;
                    for (int k = 4; k < f - 3; k++) {
                        r.poner(i, 1, k, Blocks.SMOOTH_QUARTZ);
                        r.poner(i, 2, k, k % 3 == 0 ? Blocks.BREWING_STAND : Blocks.FLOWER_POT);
                        r.poner(i, 3, k, Blocks.QUARTZ_SLAB);
                    }
                    r.cofre(i + 1, f - 1, "medico", puerta);
                }
                r.mFondo(12, 1, NEVERA);
                r.mFondo(15, 1, CONSOLA);
            }
            case "laboratorio" -> {
                piso(r, Blocks.SMOOTH_STONE);
                for (int i = 1; i <= 27; i++) {
                    if (i >= 12 && i <= 15) continue;
                    r.mFondo(i, 1, i % 3 == 0 ? ANALIZADOR : i % 3 == 1 ? MICROSCOPIO : CONSOLA);
                    if (i % 4 == 0) r.m(i, 3, f - 1, PANTALLA, puerta);
                }
                for (int i : new int[] {3, 7, 19, 23}) {
                    for (int k = 4; k <= f - 8; k++) r.m(i, 1, k, k % 3 == 0 ? MICROSCOPIO : k % 3 == 1 ? ANALIZADOR : MESA, WEST);
                    r.m(i + 1, 1, 6, SILLA, EAST);
                }
                for (int i : new int[] {1, 10, 17, 27}) {
                    r.m(i, 1, 3, TANQUE, puerta);
                    r.m(i, 2, 3, TANQUE, puerta);
                    r.m(i, 1, f - 5, TANQUE, puerta);
                    r.m(i, 2, f - 5, TANQUE, puerta);
                }
                // Banco de química: destilar, centrifugar y sintetizar.
                for (int i : new int[] {10, 17}) {
                    r.m(i, 1, 7, DESTILADOR, puerta);
                    r.m(i, 1, 9, CENTRIFUGA, puerta);
                    r.m(i, 1, 11, SINTETIZADOR, puerta);
                    r.m(i, 1, 12, MESA, puerta);
                    r.poner(i, 2, 12, Blocks.BREWING_STAND);
                }
                r.cofre(28, 0, "medico", WEST);
            }
            case "celda" -> {
                piso(r, Blocks.CRACKED_DEEPSLATE_TILES);
                r.caja(0, 1, 8, 28, 5, 8, Blocks.IRON_BARS);
                r.caja(13, 1, 8, 14, 3, 8, Blocks.AIR);
                for (int i = 0; i <= 28; i += 7) r.caja(i, 1, 9, i, 5, f - 1, Blocks.IRON_BARS);
                for (int i = 3; i <= 25; i += 7) {
                    r.caja(i, 1, 8, i, 2, 8, Blocks.AIR);
                    r.m(i - 2, 1, f - 2, LITERA, puerta);
                    r.m(i + 2, 1, f - 1, LAVABO, puerta);
                    r.poner(i, 5, f - 3, b(Contenido.VIDRIO_ROJO));
                    r.poner(i, 6, f - 3, b(Contenido.BALIZA_NERV));
                    r.m(i, 1, 4, SILLA, atras);
                }
                r.m(2, 3, 0, MONITOR, atras);
                r.m(24, 1, 1, CONSOLA, atras);
                r.m(25, 1, 1, CONSOLA, atras);
            }
            case "sincro" -> {
                piso(r, Blocks.BLACK_CONCRETE);
                int c = f / 2;
                // Piletas de líquido ámbar iluminadas desde abajo, con cápsulas.
                for (int i : new int[] {4, 10, 19, 25}) {
                    r.caja(i - 2, 0, c - 3, i + 2, 0, c + 3, Blocks.SHROOMLIGHT);
                    r.caja(i - 2, 1, c - 3, i + 2, 1, c + 3, Blocks.ORANGE_STAINED_GLASS);
                    r.caja(i - 1, 1, c - 2, i + 1, 1, c + 2, Blocks.AIR);
                    r.caja(i, 1, c - 3, i, 1, c - 3, Blocks.AIR);
                    r.m(i, 1, c, CAPSULA, puerta);
                    r.caja(i, 3, c + 1, i, 5, c + 1, Blocks.IRON_CHAIN);
                    r.m(i, 1, c - 5, CONSOLA, atras);
                    r.m(i + 1, 1, c - 5, MONITOR_VITAL, atras);
                }
                for (int i = 1; i <= 27; i++) r.m(i, 3, f - 1, i % 3 == 0 ? MONITOR : PANTALLA, puerta);
                for (int i = 1; i <= 27; i += 3) r.m(i, 1, f - 1, BARRIL_LCL, puerta);
            }
            case "invernadero" -> {
                for (int k = 2; k <= f - 3; k += 3) {
                    for (int[] t : new int[][] {{1, 11}, {16, 27}}) {
                        r.caja(t[0], 0, k, t[1], 0, k, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                        r.caja(t[0], 0, k + 1, t[1], 0, k + 1, Blocks.WATER);
                        r.caja(t[0], 1, k, t[1], 1, k,
                                b(Contenido.NARANJO).setValue(NaranjoBlock.EDAD, k % 2 == 0 ? 3 : 1));
                        r.caja(t[0], 5, k, t[1], 5, k, b(Contenido.LAMPARA_UV));
                    }
                }
                r.m(0, 1, 0, MESA, puerta);
                r.poner(1, 1, 0, Blocks.COMPOSTER);
                r.m(28, 1, 0, CONSOLA, puerta);
                r.cofre(28, f - 1, "boveda", WEST);
            }
            default -> { }
        }
    }

    /** Un dormitorio de 11 x 11: cama, escritorio, armarios, estantes y cosas tiradas. */
    private static void camarote(Sala r, int i, int k, Block alfombra, com.tercerimpacto.mueble.Mueble aparato) {
        Direction puerta = r.aPuerta(), atras = r.alFondo();
        r.m(i + 1, 1, k + 1, LITERA, EAST);
        r.m(i + 1, 1, k + 2, LITERA, EAST);
        r.m(i + 1, 1, k + 4, TAQUILLA, EAST);
        r.m(i + 1, 1, k + 5, TAQUILLA, EAST);
        r.poner(i + 1, 1, k + 7, Blocks.BOOKSHELF);
        r.poner(i + 1, 2, k + 7, Blocks.BOOKSHELF);
        r.poner(i + 1, 1, k + 8, Blocks.CHISELED_BOOKSHELF);
        r.m(i + 4, 1, k + 9, MESA, puerta);
        r.m(i + 5, 1, k + 9, aparato, puerta);
        r.m(i + 4, 1, k + 8, SILLA, atras);
        r.poner(i + 3, 1, k + 9, Blocks.BARREL);
        r.m(i + 8, 1, k + 7, SOFA, puerta);
        r.m(i + 9, 1, k + 7, SOFA, puerta);
        r.caja(i + 4, 1, k + 3, i + 7, 1, k + 5, alfombra.defaultBlockState());
        r.m(i + 6, 1, k + 4, MESA, puerta);
        r.poner(i + 8, 1, k + 1, Blocks.POTTED_POPPY);
        r.m(i + 9, 1, k + 1, CAJA_MILITAR, puerta);
        r.poner(i + 3, 1, k + 1, Blocks.FLOWER_POT);
        r.poner(i + 5, 4, k + 4, farol());
        r.caja(i + 5, 5, k + 4, i + 5, 6, k + 4, Blocks.IRON_CHAIN);
    }

    private static void aeronave(Sala r, int i, int k) {
        BlockState casco = b(Contenido.CASCO_NAVE), franja = b(Contenido.CASCO_NAVE_FRANJA);
        r.caja(i - 2, 2, k - 6, i + 2, 3, k + 6, casco);
        r.caja(i - 1, 3, k - 8, i + 1, 3, k + 8, casco);
        r.caja(i - 4, 2, k - 8, i + 3, 3, k - 7, franja);
        r.caja(i - 4, 2, k + 7, i + 3, 3, k + 8, franja);
        r.caja(i - 1, 4, k - 5, i + 1, 4, k - 3, Blocks.TINTED_GLASS);
        r.caja(i - 1, 1, k - 4, i - 1, 1, k - 4, Blocks.IRON_BARS);
        r.caja(i + 1, 1, k + 4, i + 1, 1, k + 4, Blocks.IRON_BARS);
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
