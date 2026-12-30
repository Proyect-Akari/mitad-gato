package com.tercerimpacto.mundo;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.progreso.TerminalPayload;
import com.tercerimpacto.social.Honor;
import com.tercerimpacto.social.Mensajes;
import com.tercerimpacto.vehiculo.Unidad;

/** Los puestos de la Égida y el Centinela: desgaste, permiso, arranque y reparación. */
public final class Unidades {
    private static final String[] NOMBRES = {"Égida", "Centinela"};
    private static final Map<ServerPlayer, Unidad> ARRANCANDO = new WeakHashMap<>();

    private static int desgaste(ServerPlayer j, int cual) {
        return Progreso.ver(j, "desgaste_" + cual);
    }

    public static void anotar(ServerPlayer j, int cual, int valor) {
        Progreso.poner(j, "desgaste_" + cual, Math.clamp(valor, 0, 100));
    }

    private static void decir(ServerPlayer j, String texto) {
        j.displayClientMessage(Component.literal(texto), false);
    }

    public static void dano(ServerPlayer j, int n) {
        for (int i = 0; i < 2; i++) anotar(j, i, desgaste(j, i) + n);
        decir(j, "§cLas unidades volvieron golpeadas. Mirá /unidades.");
    }

    public static void tick(ServerPlayer j) {
        if (j.tickCount % 100 != 0 || Obras.nivel(j) < 1) return;
        ServerLevel nivel = (ServerLevel) j.level();
        int dia = (int) (nivel.getDayTime() / 24000);
        if (Progreso.ver(j, "unidades_dia") < dia) {
            Progreso.poner(j, "unidades_dia", dia);
            for (int i = 0; i < 2; i++) anotar(j, i, desgaste(j, i) + 8);
        }
        preparar(j, nivel);
    }

    private static BlockPos base(ServerPlayer j, ServerLevel nivel, int cual) {
        var centro = Sitio.centro(nivel);
        if (centro.isEmpty()) return null;
        BlockPos p = centro.get().offset(cual == 0 ? -22 : 22, 0, 72);
        if (!nivel.isLoaded(p)) return null;
        int y = Progreso.ver(j, "unidad_y_" + cual);
        if (y == 0) Progreso.poner(j, "unidad_y_" + cual,
                y = Sitio.suelo(nivel, p.getX(), p.getZ(), centro.get().getY() + 24).getY());
        return p.atY(y);
    }

    private static EntityType<Unidad> tipo(int cual) {
        return cual == 0 ? Contenido.EGIDA.get() : Contenido.CENTINELA.get();
    }

    /** Levanta el andamio una vez y repone la unidad si no está en su puesto. */
    private static void preparar(ServerPlayer j, ServerLevel nivel) {
        for (int i = 0; i < 2; i++) {
            BlockPos b = base(j, nivel, i);
            if (b == null) continue;
            if (Progreso.ver(j, "hangar3_" + i) == 0) {
                Progreso.poner(j, "hangar3_" + i, 1);
                andamio(nivel, b);
            }
            EntityType<Unidad> t = tipo(i);
            boolean piloteando = j.getVehicle() instanceof Unidad u && u.cual() == i;
            if (!piloteando && nivel.getEntitiesOfClass(Unidad.class, new AABB(b).inflate(400), u -> u.getType() == t).isEmpty()) {
                Unidad u = tipo(i).create(nivel, EntitySpawnReason.EVENT);
                if (u == null) continue;
                u.puesto(b);
                u.snapTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 180, 0);
                u.yBodyRot = u.yHeadRot = 180;
                nivel.addFreshEntity(u);
            }
        }
    }

    private static void andamio(ServerLevel nivel, BlockPos b) {
        for (BlockPos p : BlockPos.betweenClosed(b.offset(-8, 0, -6), b.offset(8, 36, 6))) {
            nivel.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        }
        for (BlockPos p : BlockPos.betweenClosed(b.offset(-8, -1, -6), b.offset(8, -1, 6))) {
            nivel.setBlockAndUpdate(p, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        for (int h = 0; h <= 35; h++) {
            nivel.setBlockAndUpdate(b.offset(-8, h, 5), Blocks.IRON_BLOCK.defaultBlockState());
            nivel.setBlockAndUpdate(b.offset(8, h, 5), Blocks.IRON_BLOCK.defaultBlockState());
            if (h % 7 == 0 && h > 0) {
                for (int x = -7; x <= 7; x++) nivel.setBlockAndUpdate(b.offset(x, h, 6), Blocks.IRON_BARS.defaultBlockState());
                nivel.setBlockAndUpdate(b.offset(-8, h, 4), Blocks.SEA_LANTERN.defaultBlockState());
                nivel.setBlockAndUpdate(b.offset(8, h, 4), Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
    }

    public static void ver(ServerPlayer j) {
        ServerLevel nivel = (ServerLevel) j.level();
        var centro = Sitio.centro(nivel);
        if (Obras.nivel(j) < 1) {
            decir(j, "§7Todavía no hay puestos: entregá una obra con /aldea entregar.");
            return;
        }
        if (centro.isPresent()) {
            for (int i = 0; i < 2; i++) nivel.getChunkAt(centro.get().offset(i == 0 ? -22 : 22, 0, 72));
            preparar(j, nivel);
        }
        for (int i = 0; i < 2; i++) {
            BlockPos b = base(j, nivel, i);
            decir(j, "§6" + NOMBRES[i] + ": §f" + (100 - desgaste(j, i)) + "% operativa"
                    + (b == null ? "" : " §7(X " + b.getX() + ", Y " + b.getY() + ", Z " + b.getZ() + ")"));
        }
        decir(j, "§7/unidades pedir · clic derecho en la unidad para arrancar · /unidades reparar");
    }

    private static int hoy(ServerPlayer j) {
        return (int) (((ServerLevel) j.level()).getDayTime() / 24000) + 1;
    }

    /** Misato decide. Con más honor es más fácil, pero nunca seguro. */
    public static boolean pedir(ServerPlayer j) {
        if (j.isCreative() || Progreso.ver(j, "piloto_dia") == hoy(j)) {
            Progreso.poner(j, "piloto_dia", hoy(j));
            Mensajes.recibir(j, Rol.MISATO, "Autorizada. Andá a tu puesto.");
            return true;
        }
        int falta = Progreso.ver(j, "piloto_hasta") - Progreso.segundos(j);
        if (falta > 0) {
            Mensajes.recibir(j, Rol.MISATO, "Ya te contesté. Volvé a pedirlo en " + (falta / 60 + 1) + " minutos.");
            return false;
        }
        if (j.getRandom().nextInt(100) < Math.clamp(20 + 18 * Honor.nivel(j), 10, 92)) {
            Progreso.poner(j, "piloto_dia", hoy(j));
            Mensajes.recibir(j, Rol.MISATO, "Tenés permiso por hoy. Traela entera.");
            return true;
        }
        Progreso.poner(j, "piloto_hasta", Progreso.segundos(j) + 180);
        Mensajes.recibir(j, Rol.MISATO, "No. Hoy no te veo para eso. Mostrame que puedo confiar.");
        return false;
    }

    /** Clic en la unidad: permiso, blindaje, carga y después los tres pasos de arranque. */
    public static void abordar(ServerPlayer j, Unidad u) {
        if (Progreso.ver(j, "piloto_dia") != hoy(j) && !j.isCreative()) {
            pedir(j);
            return;
        }
        if (desgaste(j, u.cual()) > 70) {
            decir(j, "§cNo arranca: está por debajo del 30%. Usá /unidades reparar.");
            return;
        }
        if (!j.isCreative() && j.getInventory().countItem(Items.REDSTONE) < 4) {
            decir(j, "§eFalta carga para el cable: llevá 4 de redstone.");
            return;
        }
        ARRANCANDO.put(j, u);
        PacketDistributor.sendToPlayer(j, new TerminalPayload("juego_arranque", NOMBRES[u.cual()],
                java.util.List.of(), java.util.List.of(), java.util.List.of()));
    }

    /** Resultado de los tres pasos: la sincronía, o 0 si falló. */
    public static void arranco(ServerPlayer j, int sincro) {
        Unidad u = ARRANCANDO.remove(j);
        if (u == null || !u.isAlive() || u.isVehicle() || u.distanceTo(j) > 48) return;
        if (sincro < 40) {
            decir(j, "§cArranque abortado. Respirá y probá de nuevo.");
            return;
        }
        if (!j.isCreative()) gastar(j, Items.REDSTONE, 4);
        u.aliada(null);
        u.activar(Math.min(100, sincro), 100 - desgaste(j, u.cual()));
        j.stopRiding();
        j.startRiding(u, true, true);
        u.lanzar();
        ((ServerLevel) j.level()).playSound(null, u.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 3.0F, 0.6F);
        Mensajes.recibir(j, Rol.MISATO, "Sincronía " + Math.min(100, sincro) + "%. Es tuya.");
    }

    /** Asuka o Mari salen con la unidad libre. Devuelve quién fue, o null si no hay unidad. */
    public static Rol compania(ServerPlayer j, BlockPos centro, net.minecraft.world.entity.Entity blanco) {
        ServerLevel nivel = (ServerLevel) j.level();
        int libre = j.getVehicle() instanceof Unidad u ? 1 - u.cual() : 0;
        EntityType<Unidad> t = tipo(libre);
        var hay = nivel.getEntitiesOfClass(Unidad.class, new AABB(centro).inflate(300), u -> u.getType() == t && !u.isVehicle());
        Unidad u = hay.isEmpty() ? t.create(nivel, EntitySpawnReason.EVENT) : hay.get(0);
        if (u == null) return null;
        if (hay.isEmpty()) {
            u.snapTo(centro.getX() + (libre == 0 ? -22 : 22), suelo(nivel, centro, libre), centro.getZ() + 40, 180, 0);
            nivel.addFreshEntity(u);
        }
        u.aliada(blanco);
        return libre == 0 ? Rol.ASUKA : Rol.MARI;
    }

    private static int suelo(ServerLevel nivel, BlockPos centro, int cual) {
        return Sitio.suelo(nivel, centro.getX() + (cual == 0 ? -22 : 22), centro.getZ() + 40, centro.getY() + 24).getY();
    }

    public static void orden(ServerPlayer j, String accion) {
        if (!(j.getVehicle() instanceof Unidad u)) return;
        if (accion.equals("atacar")) u.atacar(j);
        else if (accion.equals("barrera")) u.barrera(j);
        else if (accion.equals("cambiar")) u.cambiarArma();
        else if (accion.equals("golpe")) u.golpear(j);
        else if (accion.equals("guardia_si")) u.cubrirse(true);
        else if (accion.equals("guardia_no")) u.cubrirse(false);
        else if (accion.equals("pulso")) u.pulso();
        else if (accion.equals("salto")) u.saltar(j);
        else if (accion.equals("remate")) u.rematar();
        else if (accion.startsWith("carrera")) u.corriendo(Integer.parseInt(accion.substring(7)));
    }

    public static void reparar(ServerPlayer j) {
        ServerLevel nivel = (ServerLevel) j.level();
        int cual = desgaste(j, 0) >= desgaste(j, 1) ? 0 : 1;
        if (desgaste(j, cual) == 0) {
            decir(j, "§7Las dos están al cien.");
            return;
        }
        if (!j.isCreative()) {
            if (!Sitio.dentro(nivel, j.blockPosition()) || j.getInventory().countItem(Items.IRON_INGOT) < 8
                    || j.getInventory().countItem(Items.REDSTONE) < 4) {
                decir(j, "§7Para reparar: 8 hierro y 4 redstone, en la aldea (+25%).");
                return;
            }
            gastar(j, Items.IRON_INGOT, 8);
            gastar(j, Items.REDSTONE, 4);
        }
        anotar(j, cual, desgaste(j, cual) - 25);
        j.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        nivel.playSound(null, j.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.7F, 1.0F);
        j.giveExperiencePoints(25);
        decir(j, "§a" + NOMBRES[cual] + " reparada: " + (100 - desgaste(j, cual)) + "%.");
    }

    private static void gastar(ServerPlayer j, Item que, int n) {
        for (int s = 0; s < j.getInventory().getContainerSize() && n > 0; s++) {
            ItemStack p = j.getInventory().getItem(s);
            if (!p.is(que)) continue;
            int saca = Math.min(n, p.getCount());
            p.shrink(saca);
            n -= saca;
        }
    }

    private Unidades() { }
}
