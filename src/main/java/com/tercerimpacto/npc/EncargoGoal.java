package com.tercerimpacto.npc;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.mundo.Sitio;

/** Hace los pendientes uno por uno: camina, rompe bloques de verdad, fabrica y entrega. */
public class EncargoGoal extends Goal {
    private final PathfinderMob npc;
    private final Trabajador quien;
    /** Se toma al usarlo: las metas se registran antes de que exista la mochila. */
    private Encargos encargos;

    private Encargo actual;
    private int version;
    private BlockPos bloque;
    private final Set<BlockPos> descartados = new HashSet<>();
    private int ticks;
    private int enBloque;
    private int golpes;
    private int hechos;
    private ItemStack anterior = ItemStack.EMPTY;

    private BlockPos obra;
    private int obraVersion = -1;
    private int paso;

    public <T extends PathfinderMob & Trabajador> EncargoGoal(T npc) {
        this.npc = npc;
        this.quien = npc;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        encargos = quien.encargos();
        return encargos.ocupado() && npc.getTarget() == null && !npc.isSleeping();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        anterior = npc.getItemBySlot(EquipmentSlot.MAINHAND).copy();
        actual = null;
    }

    @Override
    public void stop() {
        limpiarBloque();
        npc.setItemSlot(EquipmentSlot.MAINHAND, anterior);
        npc.getNavigation().stop();
        actual = null;
    }

    @Override
    public void tick() {
        if (!(npc.level() instanceof ServerLevel nivel) || !encargos.ocupado()) return;
        // Si una pelea lo interrumpe, el pendiente sigue en la cola y se retoma desde donde iba.
        if (version != encargos.version) intentos = 0;
        if (actual == null || version != encargos.version) {
            limpiarBloque();
            actual = encargos.cola.peek();
            version = encargos.version;
            descartados.clear();
            ticks = 0;
            hechos = 0;
        }
        ticks++;
        switch (actual.tipo()) {
            case "juntar", "cosechar" -> juntar(nivel);
            case "construir" -> construir(nivel);
            case "fabricar" -> fabricar();
            case "dar" -> dar();
            case "ir" -> ir(nivel);
            case "atacar" -> atacar(nivel);
            case "seguir" -> seguir();
            case "esperar" -> esperar();
            default -> terminar(null);
        }
    }

    /** Va al lugar elegido y coloca el puesto bloque por bloque. */
    private void construir(ServerLevel nivel) {
        if (obra == null || obraVersion != encargos.version) {
            obra = Puestos.quedanPorHacer(nivel) ? Puestos.sitio(nivel, npc) : null;
            obraVersion = encargos.version;
            paso = 0;
            ticks = 0;
            if (obra == null) {
                terminar("No encontré un buen lugar para levantar otro puesto.");
                return;
            }
            avisar("Voy a levantar un puesto cerca de x " + obra.getX() + ", z " + obra.getZ() + ".");
        }
        if (paso == 0 && npc.blockPosition().distSqr(obra) > 36) {
            if (ticks % 20 == 1) npc.getNavigation().moveTo(obra.getX() + 0.5, obra.getY(), obra.getZ() + 3.5, 1.0);
            if (ticks > 2400) {
                obra = null;
                terminar("No pude llegar hasta el lugar de la obra.");
            }
            return;
        }
        npc.getNavigation().stop();
        if (ticks % 6 != 0) return;
        var plano = Puestos.plano(obra);
        var p = plano.get(paso);
        npc.getLookControl().setLookAt(p.pos().getX() + 0.5, p.pos().getY() + 0.5, p.pos().getZ() + 0.5);
        npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        nivel.setBlockAndUpdate(p.pos(), p.estado());
        nivel.playSound(null, p.pos(), p.estado().getSoundType().getPlaceSound(), net.minecraft.sounds.SoundSource.BLOCKS,
                0.8F, 1.0F);
        if (++paso >= plano.size()) {
            com.tercerimpacto.campo.CampoLData.de(nivel).agregar(obra, nivel.getGameTime());
            for (var j : nivel.players()) {
                j.displayClientMessage(net.minecraft.network.chat.Component.literal("§b" + quien.nombreVisible()
                        + " terminó un puesto avanzado en x " + obra.getX() + ", z " + obra.getZ()
                        + ". El pilar empieza a purificar."), false);
            }
            obra = null;
            terminar(null);
        }
    }

    private ServerPlayer solicitante() {
        if (actual.solicitante() == null) return null;
        ServerPlayer j = npc.level().getServer().getPlayerList().getPlayer(actual.solicitante());
        return j != null && j.level() == npc.level() && j.isAlive() ? j : null;
    }

    private void avisar(String frase) {
        ServerPlayer j = solicitante();
        if (j != null && frase != null && npc.distanceTo(j) < 96) {
            j.displayClientMessage(Component.literal(quien.nombreVisible() + ": " + frase), false);
        }
    }

    private void terminar(String frase) {
        avisar(frase);
        limpiarBloque();
        encargos.cola.poll();
        actual = null;
    }

    /** Si algo sale mal se cancela lo que venía detrás: no tiene sentido entregar lo que no hay. */
    private void fracasar(String frase) {
        avisar(frase);
        limpiarBloque();
        encargos.cola.clear();
        actual = null;
    }

    // ---- juntar y cosechar ----

    private void juntar(ServerLevel nivel) {
        String que = actual.tipo().equals("cosechar") ? "cultivo" : actual.objetivo();
        if (hechos >= actual.cantidad()) {
            terminar(encargos.cola.size() == 1 ? "Listo. Lo tengo en la mochila: pedímelo cuando quieras." : null);
            return;
        }
        if (bloque == null) {
            if (ticks % 10 != 1) return;
            bloque = buscar(nivel, que);
            enBloque = 0;
            golpes = 0;
            if (bloque == null) {
                // Lo natural no se toca dentro de la aldea: primero sale de ella.
                if (saleDeLaAldea(nivel, que)) return;
                if (hechos > 0) terminar("No hay más por acá. Conseguí algo, por lo menos.");
                else fracasar("Busqué y no encuentro " + (que.equals("cultivo") ? "nada maduro" : que) + " por acá cerca.");
                return;
            }
            npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(que.equals("madera") ? Items.IRON_AXE
                    : que.equals("cultivo") ? Items.IRON_HOE : que.equals("tierra") ? Items.IRON_SHOVEL : Items.IRON_PICKAXE));
        }
        BlockState estado = nivel.getBlockState(bloque);
        if (!sirve(nivel, bloque, estado, que)) {
            limpiarBloque();
            return;
        }
        npc.getLookControl().setLookAt(bloque.getX() + 0.5, bloque.getY() + 0.5, bloque.getZ() + 0.5);
        double dx = bloque.getX() + 0.5 - npc.getX(), dz = bloque.getZ() + 0.5 - npc.getZ(), dy = bloque.getY() - npc.getY();
        if (dx * dx + dz * dz > 9 || dy > 6 || dy < (subterraneo(que) ? -17 : -3)) {
            if (enBloque % 20 == 0) npc.getNavigation().moveTo(bloque.getX() + 0.5, subterraneo(que) ? npc.getY() : bloque.getY(),
                    bloque.getZ() + 0.5, 1, 0.95);
            if (++enBloque > 240) {
                descartados.add(bloque);
                limpiarBloque();
            }
            return;
        }
        npc.getNavigation().stop();
        // Lo enterrado lleva más trabajo: cuanto más hondo, más tarda en sacarlo.
        int hondo = Math.max(0, npc.getBlockY() - 1 - bloque.getY());
        int duracion = que.equals("cultivo") ? 8 : 30 + hondo * 10;
        if (++golpes % 6 == 0) {
            npc.swing(InteractionHand.MAIN_HAND);
            var sonido = estado.getSoundType(nivel, bloque, npc);
            nivel.playSound(null, bloque, sonido.getHitSound(), net.minecraft.sounds.SoundSource.NEUTRAL, 0.5F, sonido.getPitch());
        }
        nivel.destroyBlockProgress(npc.getId(), bloque, golpes * 9 / duracion);
        if (golpes < duracion) return;
        Block.getDrops(estado, nivel, bloque, null, npc, npc.getMainHandItem()).forEach(s -> encargos.meter(npc, s));
        if (estado.getBlock() instanceof CropBlock cultivo) nivel.setBlock(bloque, cultivo.getStateForAge(0), 3);
        else nivel.destroyBlock(bloque, false, npc);
        hechos++;
        ticks = 0;
        limpiarBloque();
    }

    private static boolean subterraneo(String que) {
        return que.equals("piedra") || que.equals("hierro") || que.equals("carbon") || que.equals("cobre");
    }

    private void limpiarBloque() {
        if (bloque != null && npc.level() instanceof ServerLevel nivel) nivel.destroyBlockProgress(npc.getId(), bloque, -1);
        bloque = null;
    }

    private boolean sirve(ServerLevel nivel, BlockPos p, BlockState estado, String que) {
        if (que.equals("cultivo")) {
            // Por iniciativa propia solo cosechan lo de la aldea, nunca tus campos.
            return estado.getBlock() instanceof CropBlock c && c.isMaxAge(estado)
                    && (actual.solicitante() != null || Sitio.dentro(nivel, p));
        }
        if (que.equals("madera")) return estado.is(BlockTags.LOGS) && arbol(nivel, p, estado);
        // Lo demás nunca de la aldea ni de la nave, ni bajo los propios pies.
        if (Sitio.dentro(nivel, p) || p.equals(npc.blockPosition().below()) || !subterraneo(que) && !expuesto(nivel, p)) return false;
        return switch (que) {
            case "piedra" -> estado.is(BlockTags.BASE_STONE_OVERWORLD) || estado.is(Contenido.ROCA_PETRIFICADA.get());
            case "tierra" -> estado.is(BlockTags.DIRT) || estado.is(Contenido.TIERRA_ROJA.get())
                    || estado.is(Contenido.ARENA_CARMESI.get());
            case "hierro" -> estado.is(BlockTags.IRON_ORES);
            case "carbon" -> estado.is(BlockTags.COAL_ORES);
            case "cobre" -> estado.is(BlockTags.COPPER_ORES);
            case "chatarra" -> estado.is(Contenido.CHATARRA.get()) || estado.is(Contenido.VIGA_OXIDADA.get());
            default -> false;
        };
    }

    /** Un tronco es de árbol si tiene hojas vivas cerca; así no desarman casas. */
    private static boolean arbol(ServerLevel nivel, BlockPos p, BlockState estado) {
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(estado.getBlock()).getPath().startsWith("stripped")) return false;
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-2, 0, -2), p.offset(2, 6, 2))) {
            BlockState e = nivel.getBlockState(q);
            if (e.getBlock() instanceof LeavesBlock && !e.getValue(LeavesBlock.PERSISTENT)) return true;
        }
        return false;
    }

    private static boolean expuesto(ServerLevel nivel, BlockPos p) {
        for (Direction d : Direction.values()) {
            if (d != Direction.DOWN && nivel.getBlockState(p.relative(d)).isAir()) return true;
        }
        return false;
    }

    private BlockPos buscar(ServerLevel nivel, String que) {
        BlockPos centro = npc.blockPosition();
        BlockPos mejor = null;
        double distancia = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(centro.offset(-32, subterraneo(que) ? -16 : -6, -32), centro.offset(32, 8, 32))) {
            // Se prefiere lo que está a la altura de la mano.
            double d = centro.distSqr(p) + Math.abs(p.getY() - centro.getY()) * 40;
            if (d >= distancia || !nivel.isLoaded(p) || nivel.getBlockState(p).isAir() || descartados.contains(p)) continue;
            if (!sirve(nivel, p, nivel.getBlockState(p), que)) continue;
            mejor = p.immutable();
            distancia = d;
        }
        return mejor;
    }

    private boolean saleDeLaAldea(ServerLevel nivel, String que) {
        if (que.equals("cultivo") || que.equals("madera")) return false;
        var centro = Sitio.centro(nivel).orElse(null);
        if (centro == null || !Sitio.dentro(nivel, npc.blockPosition()) || ticks > 900) return false;
        int u = npc.getBlockX() - centro.getX(), v = npc.getBlockZ() - centro.getZ();
        // Sale por el borde más cercano.
        boolean porLosLados = Sitio.MEDIO_U - Math.abs(u) < Sitio.MEDIO_V - Math.abs(v);
        int x = porLosLados ? centro.getX() + (u < 0 ? -1 : 1) * (Sitio.MEDIO_U + 20) : npc.getBlockX();
        int z = porLosLados ? npc.getBlockZ() : centro.getZ() + (v < 0 ? -1 : 1) * (Sitio.MEDIO_V + 20);
        if (npc.getNavigation().isDone()) npc.getNavigation().moveTo(x + 0.5, npc.getY(), z + 0.5, 1.0);
        return true;
    }

    // ---- fabricar, entregar y moverse ----

    private void fabricar() {
        String que = actual.objetivo();
        if (!Fabricacion.conoce(que)) {
            fracasar("Eso no sé fabricarlo.");
            return;
        }
        if (ticks == 1) npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
        if (ticks % 8 == 0) {
            npc.swing(InteractionHand.MAIN_HAND);
            npc.playSound(net.minecraft.sounds.SoundEvents.VILLAGER_WORK_TOOLSMITH, 0.6F, 1.0F);
        }
        if (ticks < 40) return;
        String falta = Fabricacion.fabricar(encargos.mochila, que, actual.cantidad());
        if (falta == null) {
            intentos = 0;
            terminar(encargos.cola.size() == 1 ? "Ya está hecho. Lo tengo yo." : null);
            return;
        }
        // Sale a buscar lo que falta una sola vez y después reintenta.
        if ((falta.equals("madera") || falta.equals("piedra")) && intentos++ < 1) {
            encargos.cola.addFirst(new Encargo("juntar", falta, falta.equals("madera") ? 3 : 8, actual.solicitante()));
            actual = null;
            return;
        }
        intentos = 0;
        fracasar("No me alcanza el material: falta " + falta + ".");
    }

    private int intentos;

    private void dar() {
        ServerPlayer j = solicitante();
        if (j == null) {
            fracasar(null);
            return;
        }
        var filtro = Fabricacion.filtro(actual.objetivo());
        if (Fabricacion.contar(encargos.mochila, filtro) == 0) {
            terminar("No tengo nada de eso encima.");
            return;
        }
        npc.getLookControl().setLookAt(j);
        if (npc.distanceTo(j) > 3) {
            if (ticks % 10 == 1) npc.getNavigation().moveTo(j, 1.1);
            if (ticks > 1200) fracasar("No llego hasta vos. Lo guardo; vení a buscarlo.");
            return;
        }
        npc.getNavigation().stop();
        boolean todo = actual.objetivo().equals("todo") || actual.objetivo().isEmpty();
        int quedan = todo ? Integer.MAX_VALUE : actual.cantidad();
        // Si pidió "uno" sin decir cuántos, le da todo lo que juntó de eso.
        if (!todo && actual.cantidad() == 1 && !Fabricacion.conoce(actual.objetivo())) quedan = Integer.MAX_VALUE;
        for (int i = 0; i < encargos.mochila.getContainerSize() && quedan > 0; i++) {
            ItemStack s = encargos.mochila.getItem(i);
            if (s.isEmpty() || !filtro.test(s)) continue;
            ItemStack sacado = s.split(quedan);
            quedan -= sacado.getCount();
            j.getInventory().placeItemBackInInventory(sacado);
        }
        npc.swing(InteractionHand.MAIN_HAND);
        terminar("Tomá.");
    }

    private void ir(ServerLevel nivel) {
        BlockPos destino = lugar(nivel, actual.objetivo());
        if (destino == null) {
            fracasar("No sé cómo llegar ahí desde acá.");
            return;
        }
        if (npc.blockPosition().distSqr(destino) <= 9) {
            terminar("Ya llegué.");
            return;
        }
        if (ticks % 20 == 1) npc.getNavigation().moveTo(destino.getX() + 0.5, destino.getY(), destino.getZ() + 0.5, 1.0);
        if (ticks > 2400) fracasar("No encuentro el camino.");
    }

    private BlockPos lugar(ServerLevel nivel, String cual) {
        if (cual.equals("yo") || cual.equals("akari")) {
            ServerPlayer j = solicitante();
            return j == null ? null : j.blockPosition();
        }
        int[] p = switch (cual) {
            case "cabana", "cabaña" -> new int[] {45, -14};
            case "comedor" -> new int[] {22, -12};
            case "taller" -> new int[] {-23, -11};
            case "enfermeria" -> new int[] {-23, 11};
            case "maderera" -> new int[] {-46, -15};
            case "campos" -> new int[] {-46, 20};
            case "plaza" -> new int[] {0, 3};
            default -> null;
        };
        var centro = Sitio.centro(nivel).orElse(null);
        if (p == null || centro == null || !centro.closerThan(npc.blockPosition(), 200)) return null;
        return centro.offset(p[0], 0, p[1]);
    }

    private void atacar(ServerLevel nivel) {
        Monster cerca = nivel.getEntitiesOfClass(Monster.class, npc.getBoundingBox().inflate(24, 8, 24), Monster::isAlive)
                .stream().min(Comparator.comparingDouble(npc::distanceToSqr)).orElse(null);
        if (cerca == null) {
            terminar(hechos > 0 ? "Zona despejada." : "No veo ninguna amenaza.");
            return;
        }
        hechos++;
        npc.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        anterior = npc.getMainHandItem().copy();
        npc.setTarget(cerca);
    }

    private void seguir() {
        ServerPlayer j = solicitante();
        if (j == null) {
            terminar(null);
            return;
        }
        if (npc instanceof Personaje p) {
            p.ordenar(j, Registro.Modo.SEGUIR);
            terminar(null);
            return;
        }
        npc.getLookControl().setLookAt(j);
        if (npc.distanceTo(j) > 48) terminar("Te me perdiste. Vuelvo a lo mío.");
        else if (npc.distanceTo(j) <= 3.5) npc.getNavigation().stop();
        else if (ticks % 10 == 1) npc.getNavigation().moveTo(j, j.isSprinting() ? 1.45 : 1.15);
    }

    private void esperar() {
        if (npc instanceof Personaje p && solicitante() != null) {
            p.ordenar(solicitante(), Registro.Modo.QUIETO);
            terminar(null);
            return;
        }
        npc.getNavigation().stop();
        // Nadie se queda plantado para siempre: a los diez minutos vuelve a lo suyo.
        if (ticks > 12000) terminar(null);
    }
}
