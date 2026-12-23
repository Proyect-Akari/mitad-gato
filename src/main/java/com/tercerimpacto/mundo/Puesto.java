package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

import com.tercerimpacto.Contenido;

/** Puesto de Vigilancia de NERV donde despierta la jugadora. */
public final class Puesto {
    public static void construir(ServerLevel nivel, BlockPos pies) {
        var obra = new Lienzo(nivel, nivel.getChunkSource().getGenerator());
        BlockPos c = pies.immutable();
        for (int cx = (c.getX() - 8) >> 4; cx <= (c.getX() + 8) >> 4; cx++) {
            for (int cz = (c.getZ() - 12) >> 4; cz <= (c.getZ() + 8) >> 4; cz++) {
                dibujar(new Obra(obra, c, cx << 4, cz << 4));
            }
        }
    }

    private static void dibujar(Obra o) {
        o.caja(-5, -4, -4, 5, -2, 4, Contenido.ROCA_PETRIFICADA.get());
        o.caja(-5, -1, -4, 5, -1, 4, Contenido.HORMIGON.get());
        o.caja(-5, 0, -4, 5, 4, 4, Contenido.HORMIGON.get());
        o.caja(-4, 0, -3, 4, 3, 3, Blocks.AIR);
        for (int u : new int[] {-3, -1, 2, 4}) {
            o.poner(u, 0, -4, Contenido.HORMIGON_AGRIETADO.get());
            o.poner(u, 3, 4, Contenido.HORMIGON_AGRIETADO.get());
        }
        o.caja(-2, 1, -4, 2, 2, -4, Blocks.TINTED_GLASS);
        o.caja(5, 1, -1, 5, 2, 1, Blocks.TINTED_GLASS);
        o.caja(0, 0, 4, 0, 1, 4, Blocks.AIR);
        // Filtro de aire improvisado.
        o.poner(4, 0, -3, Contenido.CHATARRA.get());
        o.caja(4, 1, -3, 4, 3, -3, Contenido.TUBERIA.get());
        o.poner(4, 3, -2, Blocks.IRON_BARS);
        // Catre oculto tras un tabique.
        o.caja(-2, 0, -3, -2, 2, 0, Contenido.LONA.get());
        o.caja(-4, 0, -3, -4, 0, -2, Blocks.GRAY_WOOL);
        o.cofre(-4, 0, 0, "puesto", Direction.EAST);
        o.poner(2, 0, -2, Contenido.BRASERO.get());
        o.poner(3, 0, 2, Blocks.CRAFTING_TABLE);
        o.poner(2, 0, 2, Blocks.FURNACE);
        o.poner(0, 3, 0, Contenido.LUZ_NAVE.get());
        // Barrera oxidada con luz ámbar, afuera.
        o.caja(-7, 0, 8, -2, 3, 8, Blocks.AIR);
        o.caja(2, 0, 8, 7, 3, 8, Blocks.AIR);
        for (int u = -7; u <= 7; u++) {
            if (Math.abs(u) < 2) continue;
            o.poner(u, -1, 8, Contenido.HORMIGON.get());
            o.poner(u, 0, 8, u % 3 == 0 ? Contenido.VIGA_OXIDADA.get() : Blocks.IRON_BARS);
        }
        o.poner(-3, 1, 8, Contenido.BALIZA_NERV.get());
        o.poner(3, 1, 8, Contenido.BALIZA_NERV.get());
    }

    private Puesto() { }
}
