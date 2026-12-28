package com.tercerimpacto.social;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.equipo.Equipo;
import com.tercerimpacto.mundo.Nave;
import com.tercerimpacto.mundo.Sitio;
import com.tercerimpacto.mundo.Zonas;
import com.tercerimpacto.mundo.Zonas.Area;
import com.tercerimpacto.npc.Habitante;
import com.tercerimpacto.npc.Oficio;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Registro;
import com.tercerimpacto.npc.Relacion;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.sigilo.RejillaBlock;

/** Tarjeta, permisos, compuertas trabadas, rejillas y guardias que miran. */
public final class Accesos {
    public static final DeferredItem<Item> TARJETA = Contenido.ITEMS.registerSimpleItem("tarjeta_de_acceso");
    public static final DeferredBlock<RejillaBlock> REJILLA = Contenido.BLOQUES.registerBlock("rejilla", RejillaBlock::new,
            () -> BlockBehaviour.Properties.of().strength(3.0F).noOcclusion());

    public static final DeferredBlock<com.tercerimpacto.sigilo.CamaraBlock> CAMARA = Contenido.BLOQUES.registerBlock(
            "camara_de_seguridad", com.tercerimpacto.sigilo.CamaraBlock::new, () -> BlockBehaviour.Properties.of().strength(3.0F));

    static {
        Contenido.ITEMS.registerSimpleBlockItem(CAMARA);
        Contenido.ITEMS.registerSimpleBlockItem(REJILLA);
    }

    /** Compuertas forzadas con ganzúa: quedan abiertas un rato. */
    private static final Map<GlobalPos, Long> FORZADAS = new HashMap<>();
    private static final Map<ServerPlayer, Integer> SOSPECHA = new WeakHashMap<>();

    public static void cargar() { }

    public static boolean permitido(ServerPlayer j, Area a) {
        if (a == null || j.isCreative() || j.isSpectator()) return true;
        if (a == Area.PROPIA) return j.getInventory().contains(s -> s.is(TARJETA.get()));
        int hasta = Progreso.ver(j, "acc_" + a.name());
        return hasta < 0 || hasta > Progreso.segundos(j);
    }

    public static void forzada(ServerPlayer j, BlockPos pos) {
        FORZADAS.put(GlobalPos.of(j.level().dimension(), pos.immutable()), j.level().getGameTime() + 160);
    }

    /** Pedirle permiso a la persona responsable. */
    public static void pedir(ServerPlayer j, Rol rol) {
        if (rol == Rol.MISATO) {
            Entrevista.empezar(j);
            return;
        }
        var registro = Registro.de(((ServerLevel) j.level()).getServer());
        int confianza = registro.ficha(rol).memoria.computeIfAbsent(j.getUUID(), k -> new Relacion()).confianza;
        boolean alguna = false;
        for (Area a : Area.values()) {
            if (!rol.id.equals(a.responsable) || Progreso.ver(j, "acc_" + a.name()) < 0) continue;
            alguna = true;
            if (confianza >= 25) {
                Progreso.poner(j, "acc_" + a.name(), -1);
                Mensajes.recibir(j, rol, "Te habilité " + a.nombre + " en la tarjeta. No me hagas arrepentir.");
            } else if (confianza >= 5 || Honor.nivel(j) >= 3) {
                Progreso.poner(j, "acc_" + a.name(), Progreso.segundos(j) + 600);
                Mensajes.recibir(j, rol, "Diez minutos en " + a.nombre + ". Ni uno más.");
            } else {
                Mensajes.recibir(j, rol, "No. Todavía no te conozco lo suficiente para abrirte " + a.nombre + ".");
            }
        }
        if (!alguna) Mensajes.recibir(j, rol, "No tengo nada más que habilitarte.");
    }

    /** En persona: agachada, con la tarjeta en la mano, frente a quien manda. */
    public static void hablar(PlayerInteractEvent.EntityInteract e) {
        if (e.getHand() == InteractionHand.MAIN_HAND && e.getEntity() instanceof ServerPlayer j && j.isShiftKeyDown()
                && j.getMainHandItem().is(TARJETA.get()) && e.getTarget() instanceof Personaje p && p.rol() != Rol.GUARDIA) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            pedir(j, p.rol());
        }
    }

    /** El área que protege una compuerta: la sala que tiene a un lado. */
    private static Area detras(ServerLevel nivel, BlockPos puerta) {
        Area a = Zonas.en(nivel, puerta);
        return a != null ? a : Zonas.en(nivel, puerta.north());
    }

    public static void puerta(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer j) || j.isShiftKeyDown() && e.getItemStack().is(Equipo.CORTADOR.get())) return;
        ServerLevel nivel = (ServerLevel) e.getLevel();
        BlockState estado = nivel.getBlockState(e.getPos());
        if (!estado.is(Contenido.COMPUERTA.get())) return;
        BlockPos abajo = estado.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? e.getPos() : e.getPos().below();
        Area a = detras(nivel, abajo);
        // Desde adentro siempre se puede salir.
        if (permitido(j, a) || Zonas.en(nivel, j.blockPosition()) == a) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        nivel.playSound(null, abajo, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0F, 0.7F);
        String quien = a == Area.PROPIA ? "Necesitás tu tarjeta." : "Pedile permiso a " + a.responsable + ", o forzala.";
        j.displayClientMessage(Component.literal("§cAcceso denegado: " + a.nombre + ". §7" + quien), true);
    }

    public static void tick(ServerPlayer j) {
        if (j.isSpectator()) return;
        ServerLevel nivel = (ServerLevel) j.level();
        if (!Sitio.dentro(nivel, j.blockPosition())) return;
        boolean aBordo = j.getY() >= Nave.ALTURA - 2;
        if (aBordo && Progreso.ver(j, "tarjeta_dada") == 0) {
            Progreso.poner(j, "tarjeta_dada", 1);
            j.getInventory().placeItemBackInInventory(new ItemStack(TARJETA.get()));
            Mensajes.recibir(j, Rol.MISATO, "Tu tarjeta: comedor, dormitorios, huerto y enfermería. Para el resto, pedí «permiso».");
        }
        if (aBordo) compuertas(j, nivel);
        vigilancia(j, nivel);
    }

    private static void compuertas(ServerPlayer j, ServerLevel nivel) {
        long ahora = nivel.getGameTime();
        for (BlockPos p : BlockPos.betweenClosed(j.blockPosition().offset(-6, 0, -6), j.blockPosition().offset(6, 0, 6))) {
            BlockState estado = nivel.getBlockState(p);
            if (!estado.is(Contenido.COMPUERTA.get()) || estado.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) continue;
            Area a = detras(nivel, p);
            if (a == null) continue;
            if (a != Area.PROPIA) {
                rejilla(nivel, p.immutable());
                techo(nivel, p.immutable());
                camara(nivel, p.immutable(), a);
            }
            if (estado.getValue(DoorBlock.OPEN) && !permitido(j, a) && Zonas.en(nivel, j.blockPosition()) != a
                    && FORZADAS.getOrDefault(GlobalPos.of(nivel.dimension(), p.immutable()), 0L) < ahora) {
                ((DoorBlock) estado.getBlock()).setOpen(null, nivel, estado, p.immutable(), false);
            }
        }
    }

    /** Junto a cada compuerta restringida se destapa un conducto a ras del piso. */
    private static void rejilla(ServerLevel nivel, BlockPos puerta) {
        for (int d = -7; d <= 7; d++) {
            if (nivel.getBlockState(puerta.east(d)).is(REJILLA.get())) return;
        }
        for (int d : new int[] {-2, 3, -3, 4, -4, 5, -5, 6}) {
            BlockPos p = puerta.east(d);
            BlockState e = nivel.getBlockState(p);
            if (e.isCollisionShapeFullBlock(nivel, p) && nivel.getBlockEntity(p) == null
                    && nivel.getBlockState(p.north()).getCollisionShape(nivel, p.north()).isEmpty()
                    && nivel.getBlockState(p.south()).getCollisionShape(nivel, p.south()).isEmpty()) {
                nivel.setBlockAndUpdate(p, REJILLA.get().defaultBlockState());
                return;
            }
        }
    }

    private static final int LIMITE = 5;

    /** El ojo: cuánto falta para que te atrapen. Solo en zonas sin permiso. */
    private static void medidor(ServerPlayer j, int s, boolean miran) {
        String color = s >= 4 ? "§c" : s >= 2 ? "§6" : s >= 1 ? "§e" : "§a";
        j.displayClientMessage(Component.literal(color + (miran ? "👁 te ven " : "◡ oculta ")
                + "▮".repeat(s) + "§8" + "▯".repeat(LIMITE - s)), true);
    }

    /**
     * Conducto por el techo que cruza la pared: se sube por una corriente de aire a cada lado
     * y se pasa por una rejilla. Solo cabe Akari en cuatro patas.
     */
    private static void techo(ServerLevel nivel, BlockPos puerta) {
        for (int d = -8; d <= 8; d++) {
            if (nivel.getBlockState(puerta.offset(d, 4, 0)).is(REJILLA.get())) return;
        }
        BlockState casco = Contenido.CASCO_NAVE.get().defaultBlockState();
        for (int d : new int[] {-4, 5, -5, 6, -6, 4, -3, 7, -7}) {
            BlockPos base = puerta.offset(d, 0, 0);
            if (!libre(nivel, base)) continue;
            for (int z = -2; z <= 2; z++) {
                nivel.setBlockAndUpdate(base.offset(0, 3, z), casco);
                nivel.setBlockAndUpdate(base.offset(0, 4, z), z == 0 ? REJILLA.get().defaultBlockState()
                        : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                if (nivel.getBlockState(base.offset(0, 5, z)).isAir()) nivel.setBlockAndUpdate(base.offset(0, 5, z), casco);
                for (int x : new int[] {-1, 1}) {
                    if (nivel.getBlockState(base.offset(x, 4, z)).isAir()) nivel.setBlockAndUpdate(base.offset(x, 4, z), casco);
                }
            }
            for (int z : new int[] {-3, 3}) {
                for (int y = 0; y <= 4; y++) nivel.setBlockAndUpdate(base.offset(0, y, z), Contenido.CONDUCTO.get().defaultBlockState());
                if (nivel.getBlockState(base.offset(0, 5, z)).isAir()) nivel.setBlockAndUpdate(base.offset(0, 5, z), casco);
            }
            return;
        }
    }

    /** Hay pared donde cruzar y aire a los dos lados: no se pisa ningún mueble. */
    private static boolean libre(ServerLevel nivel, BlockPos base) {
        for (int y = 3; y <= 5; y++) {
            BlockPos p = base.above(y);
            if (!nivel.getBlockState(p).isCollisionShapeFullBlock(nivel, p) || nivel.getBlockEntity(p) != null) return false;
        }
        for (int z = -3; z <= 3; z++) {
            if (z == 0) continue;
            for (int y = Math.abs(z) == 3 ? 0 : 3; y <= 4; y++) {
                if (!nivel.getBlockState(base.offset(0, y, z)).isAir()) return false;
            }
        }
        return true;
    }

    /** Una cámara del lado de adentro, sobre la compuerta. */
    private static void camara(ServerLevel nivel, BlockPos puerta, Area a) {
        BlockPos adentro = Zonas.en(nivel, puerta.south()) == a ? puerta.south() : puerta.north();
        for (int x = -3; x <= 4; x++) {
            if (nivel.getBlockState(adentro.offset(x, 3, 0)).is(CAMARA.get())) return;
        }
        for (int x : new int[] {-1, 2, -2, 3}) {
            BlockPos p = adentro.offset(x, 3, 0);
            if (nivel.getBlockState(p).isAir()) {
                nivel.setBlockAndUpdate(p, CAMARA.get().defaultBlockState());
                return;
            }
        }
    }

    private static boolean enCamara(ServerPlayer j, ServerLevel nivel) {
        for (BlockPos p : BlockPos.betweenClosed(j.blockPosition().offset(-5, 0, -5), j.blockPosition().offset(5, 4, 5))) {
            BlockState e = nivel.getBlockState(p);
            if (e.is(CAMARA.get()) && e.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)) {
                return true;
            }
        }
        return false;
    }

    /** Gorra con bufanda (tapa las orejas) y suéter civil: de lejos pasa por tripulante. */
    public static boolean disfrazada(ServerPlayer j) {
        return j.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(com.tercerimpacto.Ropa.GORRA.get())
                && j.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(com.tercerimpacto.Ropa.SUETER.get());
    }

    private static void vigilancia(ServerPlayer j, ServerLevel nivel) {
        Area a = Zonas.en(nivel, j.blockPosition());
        if (a == null || a == Area.PROPIA || permitido(j, a)) {
            SOSPECHA.remove(j);
            return;
        }
        boolean visto = !j.isInvisible() && !nivel.getEntitiesOfClass(Mob.class, j.getBoundingBox().inflate(12, 4, 12),
                m -> (m instanceof Habitante h && h.oficio() == Oficio.SOLDADO || m instanceof Personaje p && p.rol() == Rol.GUARDIA)
                        && !m.isNoAi() && !m.isSleeping() && m.hasLineOfSight(j)
                        && m.distanceTo(j) < (disfrazada(j) ? 4 : j.isShiftKeyDown() ? 6 : 12)).isEmpty()
                || !j.isInvisible() && !disfrazada(j) && !j.isShiftKeyDown() && enCamara(j, nivel);
        if (!visto) {
            SOSPECHA.computeIfPresent(j, (k, v) -> v > 1 ? v - 1 : null);
            medidor(j, SOSPECHA.getOrDefault(j, 0), false);
            return;
        }
        int s = SOSPECHA.merge(j, 1, Integer::sum);
        if (s == 1) j.displayClientMessage(Component.literal("§eGuardia: ¿Quién anda ahí? §7Escondete."), false);
        medidor(j, Math.min(s, LIMITE), true);
        if (s < LIMITE) return;
        SOSPECHA.remove(j);
        var c = Sitio.centro(nivel).orElseThrow();
        for (Area x : Area.values()) {
            if (Progreso.ver(j, "acc_" + x.name()) > 0) Progreso.poner(j, "acc_" + x.name(), 0);
        }
        Progreso.sumar(j, "brechas", 1);
        nivel.playSound(null, j.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2.0F, 0.6F);
        com.tercerimpacto.equipo.Ruido.emitir(nivel, j, 24);
        Honor.sumar(j, -5, "te atraparon en una zona restringida");
        if (j.getY() >= Nave.ALTURA - 2) j.teleportTo(c.getX() - 14.5, Nave.ALTURA + 1, c.getZ() + 0.5);
        else j.teleportTo(c.getX() + 0.5, c.getY(), c.getZ() + 3.5);
        j.displayClientMessage(Component.literal("§cTe atraparon. El guardia te escolta afuera."), false);
    }

    private Accesos() { }
}
