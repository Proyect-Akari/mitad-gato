package com.tercerimpacto.mundo;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.tercerimpacto.mueble.Mueble;

/**
 * Coordenadas propias de una sala: i corre hacia proa y k se aleja de la puerta
 * principal; y = 1 es apoyado en el suelo. ancho x fondo son las casillas libres.
 */
record Sala(Obra o, int u, int s, int puerta, int dir, int ancho, int fondo) {
    /** Hacia dónde mira el frente de un mueble. */
    Direction aPuerta() {
        return dir > 0 ? Direction.NORTH : Direction.SOUTH;
    }

    Direction alFondo() {
        return aPuerta().getOpposite();
    }

    int v(int k) {
        return puerta + dir * (1 + k);
    }

    void poner(int i, int y, int k, BlockState e) {
        o.poner(u + i, s + y, v(k), e);
    }

    void poner(int i, int y, int k, Block b) {
        poner(i, y, k, b.defaultBlockState());
    }

    void caja(int i0, int y0, int k0, int i1, int y1, int k1, BlockState e) {
        o.caja(u + i0, s + y0, Math.min(v(k0), v(k1)), u + i1, s + y1, Math.max(v(k0), v(k1)), e);
    }

    void caja(int i0, int y0, int k0, int i1, int y1, int k1, Block b) {
        caja(i0, y0, k0, i1, y1, k1, b.defaultBlockState());
    }

    void m(int i, int y, int k, Mueble mueble, Direction mira) {
        o.mueble(u + i, s + y, v(k), mueble, mira);
    }

    /** Apoyado en la pared del fondo, mirando a la puerta. */
    void mFondo(int i, int y, Mueble mueble) {
        m(i, y, fondo - 1, mueble, aPuerta());
    }

    void cofre(int i, int k, String tabla, Direction mira) {
        o.cofre(u + i, s + 1, v(k), tabla, mira);
        poner(i, 2, k, net.minecraft.world.level.block.Blocks.AIR);
    }
}
