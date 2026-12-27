package com.tercerimpacto.mundo;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.npc.Oficio;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.sistemas.ComidaItem;

/** La aldea crece con lo que Akari entrega: cinco obras, y gente nueva en cada una. */
public final class Obras {
    private record Obra(String nombre, int madera, int piedra, int hierro, int comida, int u, int v,
            Oficio oficio, String persona, String saludo) { }

    private static final Obra[] OBRAS = {
            new Obra("Torre de vigilancia", 32, 32, 4, 0, 74, -40, Oficio.SOLDADO, "Vigía Ibarra", "Desde arriba se ve hasta el mar rojo."),
            new Obra("Invernadero en tierra firme", 48, 16, 8, 6, 74, -14, Oficio.AGRICULTORA, "Nene Tomi", "¿Eso es un tomate? ¿De verdad se come?"),
            new Obra("Bodega de naranjas", 64, 32, 8, 12, 74, 14, Oficio.ALMACENERO, "Doña Elsa", "Guardo cada naranja como si fuera de oro."),
            new Obra("Hospital", 64, 64, 16, 16, -76, -20, Oficio.MEDICA, "Enfermero Sato", "Si te lastimás, vení antes de hacerte la fuerte."),
            new Obra("Puente al embalse", 96, 96, 24, 24, -76, 20, Oficio.PESCADOR, "Viejo Román", "Catorce años sin cruzar. Mirá ahora.")};

    public static int nivel(ServerPlayer j) {
        return Math.min(OBRAS.length, Progreso.ver(j, "obras"));
    }

    private static int tiene(ServerPlayer j, int que) {
        int n = 0;
        for (int i = 0; i < j.getInventory().getContainerSize(); i++) {
            ItemStack p = j.getInventory().getItem(i);
            if (sirve(p, que)) n += p.getCount();
        }
        return n;
    }

    private static boolean sirve(ItemStack p, int que) {
        return switch (que) {
            case 0 -> p.is(ItemTags.LOGS);
            case 1 -> p.is(Items.COBBLESTONE) || p.is(Items.STONE);
            case 2 -> p.is(Items.IRON_INGOT);
            default -> p.getItem() instanceof ComidaItem c && !c.sucia() || p.is(Contenido.NARANJA.get());
        };
    }

    private static void decir(ServerPlayer j, String texto) {
        j.displayClientMessage(Component.literal(texto), false);
    }

    public static void ver(ServerPlayer j) {
        int n = nivel(j);
        if (n >= OBRAS.length) {
            decir(j, "§aLa aldea está completa. " + OBRAS.length + "/" + OBRAS.length + " obras.");
            return;
        }
        Obra o = OBRAS[n];
        int[] pide = {o.madera(), o.piedra(), o.hierro(), o.comida()};
        String[] nombres = {"troncos", "piedra", "hierro", "comida limpia"};
        StringBuilder b = new StringBuilder("§6Obra " + (n + 1) + "/" + OBRAS.length + ": §f" + o.nombre());
        for (int i = 0; i < 4; i++) {
            if (pide[i] > 0) b.append("\n§7 · ").append(nombres[i]).append(": §f").append(Math.min(tiene(j, i), pide[i])).append("/").append(pide[i]);
        }
        decir(j, b.append("\n§7Entregá con /aldea entregar, o agachada ante el almacenero.").toString());
    }

    public static void entregar(ServerPlayer j) {
        int n = nivel(j);
        if (n >= OBRAS.length) {
            ver(j);
            return;
        }
        Obra o = OBRAS[n];
        int[] pide = {o.madera(), o.piedra(), o.hierro(), o.comida()};
        if (!j.isCreative()) {
            for (int i = 0; i < 4; i++) {
                if (tiene(j, i) < pide[i]) {
                    ver(j);
                    return;
                }
            }
        }
        ServerLevel nivel = (ServerLevel) j.level();
        var centro = Sitio.centro(nivel);
        if (centro.isEmpty() || !nivel.isLoaded(centro.get().offset(o.u(), 0, o.v()))) {
            decir(j, "§7Tenés que estar en la aldea para entregar.");
            return;
        }
        if (!j.isCreative()) {
            for (int i = 0; i < 4; i++) {
                int falta = pide[i];
                for (int s = 0; s < j.getInventory().getContainerSize() && falta > 0; s++) {
                    ItemStack p = j.getInventory().getItem(s);
                    if (!sirve(p, i)) continue;
                    int saca = Math.min(falta, p.getCount());
                    p.shrink(saca);
                    falta -= saca;
                }
            }
        }
        BlockPos base = centro.get().offset(o.u(), 0, o.v());
        base = base.atY(nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base.getX(), base.getZ()));
        construir(nivel, base, n);
        var h = Contenido.HABITANTE.get().create(nivel, EntitySpawnReason.EVENT);
        if (h != null) {
            h.snapTo(base.getX() + 0.5, base.getY() + 1, base.getZ() + 0.5, 0, 0);
            h.asignar(o.oficio(), base.above(), -1);
            h.setCustomName(Component.literal(o.persona()));
            nivel.addFreshEntity(h);
        }
        Progreso.poner(j, "obras", n + 1);
        Progreso.premiar(j, 100, 80);
        j.giveExperiencePoints(100);
        com.tercerimpacto.social.Honor.sumar(j, 6, "obra terminada");
        nivel.playSound(null, j.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.0F);
        decir(j, "§aObra terminada: " + o.nombre() + " (" + base.getX() + ", " + base.getY() + ", " + base.getZ() + ").");
        decir(j, o.persona() + ": " + o.saludo());
    }

    private static void poner(ServerLevel n, BlockPos base, int x, int y, int z, BlockState estado) {
        n.setBlock(base.offset(x, y, z), estado, Block.UPDATE_ALL);
    }

    private static void construir(ServerLevel n, BlockPos b, int cual) {
        BlockState muro = switch (cual) {
            case 0 -> Contenido.HORMIGON.get().defaultBlockState();
            case 3 -> Blocks.WHITE_CONCRETE.defaultBlockState();
            default -> Blocks.SPRUCE_PLANKS.defaultBlockState();
        };
        BlockState viga = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), aire = Blocks.AIR.defaultBlockState();
        if (cual == 4) {
            for (int z = 0; z < 32; z++) {
                for (int x = -2; x <= 2; x++) {
                    poner(n, b, x, 0, z, Blocks.SPRUCE_PLANKS.defaultBlockState());
                    for (int y = 1; y <= 3; y++) poner(n, b, x, y, z, aire);
                }
                poner(n, b, -2, 1, z, Blocks.SPRUCE_FENCE.defaultBlockState());
                poner(n, b, 2, 1, z, Blocks.SPRUCE_FENCE.defaultBlockState());
                if (z % 8 == 0) {
                    poner(n, b, -2, 2, z, Blocks.LANTERN.defaultBlockState());
                    for (int y = -1; y > -8; y--) {
                        poner(n, b, -2, y, z, viga);
                        poner(n, b, 2, y, z, viga);
                    }
                }
            }
            return;
        }
        int r = cual == 0 ? 2 : 4, alto = cual == 0 ? 10 : 4;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                // Cimiento hasta tocar suelo firme.
                for (int y = -1; y > -10; y--) {
                    if (!n.getBlockState(b.offset(x, y, z)).canBeReplaced()) break;
                    poner(n, b, x, y, z, Blocks.COBBLESTONE.defaultBlockState());
                }
                poner(n, b, x, 0, z, Blocks.STONE_BRICKS.defaultBlockState());
                boolean borde = Math.abs(x) == r || Math.abs(z) == r, esquina = Math.abs(x) == r && Math.abs(z) == r;
                for (int y = 1; y <= alto; y++) {
                    BlockState e = esquina ? viga : !borde ? aire
                            : cual == 1 && y > 1 ? Blocks.GLASS.defaultBlockState()
                            : y == 2 && (x == 0 || z == 0) ? Blocks.GLASS.defaultBlockState() : muro;
                    poner(n, b, x, y, z, e);
                }
                poner(n, b, x, alto + 1, z, cual == 1 ? Blocks.GLASS.defaultBlockState() : muro);
            }
        }
        for (int y = 1; y <= 2; y++) poner(n, b, 0, y, r, aire);
        poner(n, b, r - 1, 1, -r + 1, Blocks.LANTERN.defaultBlockState());
        switch (cual) {
            case 0 -> {
                for (int y = 1; y <= alto + 1; y++) {
                    poner(n, b, 0, y, -1, Blocks.LADDER.defaultBlockState());
                    poner(n, b, 0, y, -2, muro);
                }
                for (int x = -r; x <= r; x++) {
                    poner(n, b, x, alto + 2, -r, Blocks.SPRUCE_FENCE.defaultBlockState());
                    poner(n, b, x, alto + 2, r, Blocks.SPRUCE_FENCE.defaultBlockState());
                }
                poner(n, b, 0, alto + 2, 1, Contenido.BRASERO.get().defaultBlockState());
            }
            case 1 -> {
                for (int x = -2; x <= 2; x++) {
                    for (int z = -2; z <= 1; z++) {
                        if (x == 0) {
                            poner(n, b, x, 0, z, Blocks.WATER.defaultBlockState());
                        } else {
                            poner(n, b, x, 0, z, Blocks.FARMLAND.defaultBlockState());
                            poner(n, b, x, 1, z, (x < 0 ? Blocks.CARROTS : Blocks.WHEAT).defaultBlockState());
                        }
                    }
                }
            }
            case 2 -> {
                for (int x = -3; x <= 3; x++) {
                    poner(n, b, x, 1, -3, Blocks.BARREL.defaultBlockState());
                    poner(n, b, x, 2, -3, Blocks.BARREL.defaultBlockState());
                }
            }
            default -> {
                for (int x = -3; x <= 3; x += 2) poner(n, b, x, 1, -2, Blocks.WHITE_CARPET.defaultBlockState());
                poner(n, b, -3, 1, 2, Blocks.BREWING_STAND.defaultBlockState());
                poner(n, b, 3, 1, 2, Blocks.CAULDRON.defaultBlockState());
            }
        }
    }

    private Obras() { }
}
