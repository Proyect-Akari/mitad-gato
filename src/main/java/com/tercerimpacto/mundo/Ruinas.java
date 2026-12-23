package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import com.tercerimpacto.Contenido;

/** Lo que quedó de Tokio-3: coches, edificios, barreras y carreteras. */
final class Ruinas {
    private static BlockState cristal() { return Contenido.CRISTALIZADO.get().defaultBlockState(); }
    private static BlockState hormigon(RandomSource r) {
        return (r.nextInt(3) == 0 ? Contenido.HORMIGON_AGRIETADO : Contenido.HORMIGON).get().defaultBlockState();
    }
    private static BlockState viga() { return Contenido.VIGA_OXIDADA.get().defaultBlockState(); }

    static boolean silueta(Lienzo l, BlockPos o, RandomSource r) {
        int x = o.getX(), z = o.getZ(), y = l.suelo(x, z);
        if (!l.firme(x, y, z)) return false;
        switch (r.nextInt(5)) {
            case 0, 1 -> coche(l, x, y, z, r.nextBoolean());
            case 2, 3 -> edificio(l, x, y, z, r);
            default -> vigas(l, x, y, z, r);
        }
        return true;
    }

    /** Un coche congelado en sal: carrocería, cabina y ruedas. */
    private static void coche(Lienzo l, int x, int y, int z, boolean enX) {
        for (int a = -2; a <= 2; a++) {
            for (int b = -1; b <= 1; b++) {
                int px = x + (enX ? a : b), pz = z + (enX ? b : a);
                boolean rueda = Math.abs(b) == 1 && Math.abs(a) == 1;
                if (rueda) l.poner(px, y, pz, Blocks.BLACKSTONE.defaultBlockState());
                else if (Math.abs(b) == 1) l.poner(px, y, pz, cristal());
                l.poner(px, y + 1, pz, cristal());
                if (a >= -1 && a <= 1) {
                    boolean ventana = a != -1 || b != 0;
                    l.poner(px, y + 2, pz, ventana && a == 1 ? Blocks.TINTED_GLASS.defaultBlockState() : cristal());
                }
            }
        }
    }

    /** Esqueleto de un edificio con la parte de arriba arrancada. */
    private static void edificio(Lienzo l, int x, int y, int z, RandomSource r) {
        boolean sal = r.nextBoolean();
        int alto = 9 + r.nextInt(10);
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                boolean borde = Math.abs(a) == 3 || Math.abs(b) == 3;
                boolean pilar = borde && (a + 3) % 3 == 0 && (b + 3) % 3 == 0;
                int tope = alto - (a + 3) / 2 - r.nextInt(4);
                for (int h = -2; h <= tope; h++) {
                    boolean losa = h >= 0 && h % 4 == 3 && r.nextInt(5) > 0;
                    boolean antepecho = borde && h >= 0 && h % 4 == 0 && r.nextInt(4) > 0;
                    if (pilar || losa || antepecho || h < 0 && borde) {
                        l.poner(x + a, y + h, z + b, sal ? cristal() : hormigon(r));
                    }
                }
                if (pilar && r.nextBoolean()) l.poner(x + a, y + tope + 1, z + b, viga());
            }
        }
    }

    /** Vigas oxidadas clavadas en ángulo. */
    private static void vigas(Lienzo l, int x, int y, int z, RandomSource r) {
        for (int n = 0; n < 3; n++) {
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            int bx = x + r.nextInt(5) - 2, bz = z + r.nextInt(5) - 2;
            int largo = 5 + r.nextInt(5);
            for (int h = -1; h < largo; h++) {
                int paso = Math.max(0, h) / 2;
                l.poner(bx + d.getStepX() * paso, y + h, bz + d.getStepZ() * paso, viga());
                l.poner(bx + d.getStepX() * paso, y + h + 1, bz + d.getStepZ() * paso, viga());
            }
        }
    }

    /** Vieja barrera de NERV con balizas ámbar. */
    static boolean barrera(Lienzo l, BlockPos o, RandomSource r) {
        boolean enX = r.nextBoolean();
        int largo = 7 + r.nextInt(4);
        boolean algo = false;
        for (int a = 0; a < largo; a++) {
            int x = o.getX() + (enX ? a - largo / 2 : 0), z = o.getZ() + (enX ? 0 : a - largo / 2);
            int y = l.suelo(x, z);
            if (!l.firme(x, y, z) || a == largo / 2 + 1) continue;
            boolean poste = a % 3 == 0 || a == largo - 1;
            l.poner(x, y, z, hormigon(r));
            l.poner(x, y + 1, z, poste ? viga() : Blocks.IRON_BARS.defaultBlockState()
                    .setValue(enX ? net.minecraft.world.level.block.IronBarsBlock.EAST : net.minecraft.world.level.block.IronBarsBlock.NORTH, true)
                    .setValue(enX ? net.minecraft.world.level.block.IronBarsBlock.WEST : net.minecraft.world.level.block.IronBarsBlock.SOUTH, true));
            if (poste) l.poner(x, y + 2, z, Contenido.BALIZA_NERV.get().defaultBlockState());
            algo = true;
        }
        return algo;
    }

    /** Bloques colapsados, losas inclinadas, tuberías y chatarra. */
    static boolean escombros(Lienzo l, BlockPos o, RandomSource r) {
        int cx = o.getX(), cz = o.getZ();
        if (!l.firme(cx, l.suelo(cx, cz), cz)) return false;
        int radio = 2 + r.nextInt(3);
        boolean inclinada = r.nextInt(3) == 0;
        for (int a = -radio; a <= radio; a++) {
            for (int b = -radio; b <= radio; b++) {
                if (a * a + b * b > radio * radio) continue;
                int x = cx + a, z = cz + b, y = l.suelo(x, z);
                if (!l.firme(x, y, z)) continue;
                if (inclinada) {
                    int h = (a + radio) / 2;
                    if (Math.abs(b) < radio) l.poner(x, y + h, z, hormigon(r));
                    continue;
                }
                int suerte = r.nextInt(12);
                if (suerte < 4) {
                    l.poner(x, y, z, hormigon(r));
                    if (suerte == 0) l.poner(x, y + 1, z, hormigon(r));
                } else if (suerte == 4) {
                    l.poner(x, y, z, Contenido.CHATARRA.get().defaultBlockState());
                } else if (suerte == 5 && r.nextBoolean()) {
                    l.poner(x, y, z, Contenido.TUBERIA.get().defaultBlockState()
                            .setValue(RotatedPillarBlock.AXIS, r.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z));
                }
            }
        }
        return true;
    }

    /** Calles cada 72 bloques, partidas y con tramos hundidos. */
    static boolean carreteras(Lienzo l, BlockPos o, RandomSource r) {
        var ruinas = Lienzo.bioma("ruinas_tokio3");
        for (int x = o.getX(); x < o.getX() + 16; x++) {
            for (int z = o.getZ(); z < o.getZ() + 16; z++) {
                int enX = Math.floorMod(z, 72), enZ = Math.floorMod(x, 72);
                if (enX > 6 && enZ > 6 || !l.es(x, z, ruinas)) continue;
                int y = l.suelo(x, z) - 1;
                if (!l.firme(x, y + 1, z)) continue;
                boolean centro = enX == 3 && Math.floorMod(x, 5) < 3 && enZ > 6
                        || enZ == 3 && Math.floorMod(z, 5) < 3 && enX > 6;
                double rotura = l.azar(Math.floorDiv(x + z / 3, 4), Math.floorDiv(z - x / 4, 3), 11);
                if (rotura < 0.12) continue;
                BlockState piso = (centro ? Contenido.ASFALTO_RAYADO : Contenido.ASFALTO).get().defaultBlockState();
                if (rotura < 0.2) {
                    l.poner(x, y, z, Blocks.AIR.defaultBlockState());
                    l.poner(x, y - 1, z, piso);
                } else {
                    l.poner(x, y, z, piso);
                }
            }
        }
        return true;
    }

    /** Crestas de cristal rojo cortante del núcleo. */
    static boolean crestas(Lienzo l, BlockPos o, RandomSource r) {
        double angulo = r.nextDouble() * Math.PI;
        for (int a = -6; a <= 6; a++) {
            int x = o.getX() + (int) Math.round(Math.cos(angulo) * a);
            int z = o.getZ() + (int) Math.round(Math.sin(angulo) * a);
            int y = l.suelo(x, z);
            if (!l.firme(x, y, z)) continue;
            int alto = Math.max(1, 8 - Math.abs(a) + r.nextInt(4) - 2);
            for (int h = -1; h < alto; h++) {
                l.poner(x, y + h, z, h > alto - 3 || r.nextInt(5) == 0
                        ? Contenido.VIDRIO_ROJO.get().defaultBlockState()
                        : Contenido.ROCA_PETRIFICADA.get().defaultBlockState());
            }
            l.poner(x, y + alto, z, Contenido.CRISTAL_L.get().defaultBlockState());
        }
        return true;
    }

    private Ruinas() { }
}
