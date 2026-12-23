package com.tercerimpacto.mueble;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Datos;
import com.tercerimpacto.campo.CampoL;
import com.tercerimpacto.cordura.Cordura;
import com.tercerimpacto.dialogo.Esperas;

/** Un mueble con forma propia y algo que hacer con él. */
public class MuebleBlock extends HorizontalDirectionalBlock {
    private final Mueble mueble;
    private final Map<Direction, VoxelShape> formas = new EnumMap<>(Direction.class);

    public MuebleBlock(Properties propiedades, Mueble mueble) {
        super(propiedades);
        this.mueble = mueble;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        for (Direction d : Direction.Plane.HORIZONTAL) formas.put(d, forma(d));
    }

    private VoxelShape forma(Direction d) {
        VoxelShape total = Shapes.empty();
        for (int[] c : mueble.cajas) {
            VoxelShape s = switch (d) {
                case SOUTH -> Block.box(16 - c[3], c[1], 16 - c[5], 16 - c[0], c[4], 16 - c[2]);
                case EAST -> Block.box(16 - c[5], c[1], c[0], 16 - c[2], c[4], c[3]);
                case WEST -> Block.box(c[2], c[1], 16 - c[3], c[5], c[4], 16 - c[0]);
                default -> Block.box(c[0], c[1], c[2], c[3], c[4], c[5]);
            };
            total = Shapes.or(total, s);
        }
        return total.optimize();
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(p -> new MuebleBlock(p, mueble));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estado) {
        estado.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext contexto) {
        return defaultBlockState().setValue(FACING, contexto.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter nivel, BlockPos pos, CollisionContext contexto) {
        return formas.get(estado.getValue(FACING));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level nivel, BlockPos pos, Player jugadora,
            BlockHitResult golpe) {
        switch (mueble) {
            case SILLA, BUTACA -> Asiento.sentar(nivel, pos, jugadora, 0.45);
            case SOFA -> Asiento.sentar(nivel, pos, jugadora, 0.3);
            default -> {
                if (jugadora instanceof ServerPlayer j) usar((ServerLevel) nivel, pos, j);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void decir(ServerPlayer j, String texto) {
        j.displayClientMessage(Component.literal(texto), true);
    }

    private static void sonar(ServerLevel nivel, BlockPos pos, SoundEvent sonido, float tono) {
        nivel.playSound(null, pos, sonido, SoundSource.BLOCKS, 0.8F, tono);
    }

    private static void humo(ServerLevel nivel, BlockPos pos, ParticleOptions p, int n, double alto) {
        nivel.sendParticles(p, pos.getX() + 0.5, pos.getY() + alto, pos.getZ() + 0.5, n, 0.25, 0.2, 0.25, 0.01);
    }

    private static String al(ServerLevel nivel, List<String> frases) {
        return frases.get(nivel.getRandom().nextInt(frases.size()));
    }

    /** Entrega un objeto si ya pasó la espera. */
    private void dar(ServerLevel nivel, BlockPos pos, ServerPlayer j, Item item, long espera, String si, String no) {
        if (!Esperas.usar(j, "mueble:" + mueble.id, espera)) {
            decir(j, no);
            return;
        }
        j.getInventory().placeItemBackInInventory(new ItemStack(item));
        sonar(nivel, pos, SoundEvents.DISPENSER_DISPENSE, 1.0F);
        decir(j, si);
    }

    /** Descansar: guarda el punto de regreso y calma un poco. */
    private void descansar(ServerLevel nivel, BlockPos pos, ServerPlayer j, int cordura, float vida) {
        j.setRespawnPosition(new ServerPlayer.RespawnConfig(new LevelData.RespawnData(
                GlobalPos.of(nivel.dimension(), pos.above()), 0, 0), true), false);
        if (!Esperas.usar(j, "mueble:descanso", 2400)) {
            decir(j, "Punto de regreso guardado. Todavía no tienes sueño.");
            return;
        }
        Cordura.sumar(j, cordura);
        j.heal(vida);
        j.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false));
        sonar(nivel, pos, SoundEvents.WOOL_PLACE, 0.6F);
        decir(j, "Cierras los ojos un momento. Techo desconocido... otra vez.");
    }

    /** Sube una cubierta, o baja si vas agachada. */
    private static void cambiarCubierta(ServerLevel nivel, ServerPlayer j) {
        int paso = j.isShiftKeyDown() ? -7 : 7;
        BlockPos p = j.blockPosition();
        for (int i = 1; i <= 5; i++) {
            BlockPos d = p.above(paso * i);
            if (!nivel.getBlockState(d).getCollisionShape(nivel, d).isEmpty()
                    || !nivel.getBlockState(d.above()).getCollisionShape(nivel, d.above()).isEmpty()
                    || nivel.getBlockState(d.below()).getCollisionShape(nivel, d.below()).isEmpty()) continue;
            j.teleportTo(d.getX() + 0.5, d.getY(), d.getZ() + 0.5);
            sonar(nivel, d, SoundEvents.BEACON_POWER_SELECT, 1.3F);
            decir(j, paso > 0 ? "Subiendo..." : "Bajando...");
            return;
        }
        decir(j, paso > 0 ? "No hay cubierta arriba. Agáchate para bajar." : "No hay cubierta abajo.");
    }

    private void usar(ServerLevel nivel, BlockPos pos, ServerPlayer j) {
        int cordura = j.getData(Datos.CORDURA);
        int exposicion = j.getData(Datos.EXPOSICION);
        switch (mueble) {
            case CONSOLA -> {
                sonar(nivel, pos, SoundEvents.NOTE_BLOCK_BIT.value(), 1.6F);
                decir(j, "ARCA // altitud " + pos.getY() + " // tu sincronía mental: " + cordura + "% // exposición L: " + exposicion + "%");
            }
            case PANTALLA -> {
                sonar(nivel, pos, SoundEvents.NOTE_BLOCK_BIT.value(), 1.2F);
                decir(j, al(nivel, List.of("Campo L en el Páramo: estable en rojo.", "Aldea: cosecha de arroz al 63%.",
                        "Motores 1 a 4 en régimen. Motor 5 vibrando.", "Sin patrones de onda desconocidos. Por ahora.",
                        "Pilares Anti-L: cobertura suficiente sobre la aldea.")));
            }
            case MONITOR -> {
                sonar(nivel, pos, SoundEvents.NOTE_BLOCK_BASS.value(), 0.5F);
                decir(j, al(nivel, List.of("ALERTA ARCHIVADA: patrón rojo en el sector 7.", "EMERGENCIA NIVEL 2: simulacro.",
                        "SEÑAL PERDIDA. Última lectura: cielo abierto.")));
            }
            case MESA_TACTICA -> {
                humo(nivel, pos, ParticleTypes.ELECTRIC_SPARK, 30, 1.2);
                sonar(nivel, pos, SoundEvents.BEACON_POWER_SELECT, 1.8F);
                var c = com.tercerimpacto.mundo.Sitio.centro(nivel);
                decir(j, c.map(p -> "Holograma: aldea en x " + p.getX() + ", z " + p.getZ() + ".").orElse("Holograma sin señal."));
            }
            case LITERA -> descansar(nivel, pos, j, 15, 4);
            case CAMILLA -> {
                if (!Esperas.usar(j, "mueble:camilla", 3600)) {
                    decir(j, "La camilla se está esterilizando.");
                    return;
                }
                j.heal(20);
                CampoL.sumar(j, -100);
                humo(nivel, pos, ParticleTypes.HAPPY_VILLAGER, 12, 1.0);
                sonar(nivel, pos, SoundEvents.BREWING_STAND_BREW, 1.0F);
                decir(j, "Tratamiento completo. Exposición purgada.");
            }
            case MONITOR_VITAL -> {
                sonar(nivel, pos, SoundEvents.NOTE_BLOCK_PLING.value(), 1.4F);
                decir(j, "Pulso estable. Vida " + Math.round(j.getHealth()) + "/" + Math.round(j.getMaxHealth())
                        + " · cordura " + cordura + "% · contaminación " + exposicion + "%");
            }
            case ANALIZADOR -> {
                humo(nivel, pos, ParticleTypes.WITCH, 8, 1.1);
                sonar(nivel, pos, SoundEvents.BREWING_STAND_BREW, 1.6F);
                ItemStack mano = j.getMainHandItem();
                if (mano.is(Contenido.SAL_ROJA.get().asItem()) && mano.getCount() >= 4) {
                    mano.shrink(4);
                    j.getInventory().placeItemBackInInventory(new ItemStack(Contenido.COMPONENTE.get()));
                    decir(j, "La sal roja deja un residuo útil: un componente.");
                } else {
                    decir(j, "Sin muestra. (Con 4 de sal roja en la mano recupera un componente.)");
                }
            }
            case MICROSCOPIO -> {
                sonar(nivel, pos, SoundEvents.SPYGLASS_USE, 1.0F);
                decir(j, al(nivel, List.of("Células con un núcleo que late solo.", "Cristales rojos creciendo en la muestra.",
                        "Semilla sana. Contra todo pronóstico.", "El patrón se parece demasiado a uno humano.")));
            }
            case TANQUE, BARRIL_LCL -> {
                humo(nivel, pos, ParticleTypes.BUBBLE_POP, 16, 1.1);
                sonar(nivel, pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.8F);
                decir(j, "Líquido ámbar, tibio. Huele a sangre.");
            }
            case CAPSULA -> {
                Asiento.sentar(nivel, pos, j, 0.45);
                if (!Esperas.usar(j, "mueble:capsula", 6000)) {
                    decir(j, "La cápsula todavía se está purgando.");
                    return;
                }
                int sincronia = Math.max(8, cordura - 10 + nivel.getRandom().nextInt(21));
                j.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 2400, 0));
                j.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 2400, 0));
                humo(nivel, pos, ParticleTypes.GLOW, 40, 1.0);
                sonar(nivel, pos, SoundEvents.BEACON_ACTIVATE, 0.6F);
                decir(j, "Conexión iniciada. Índice de sincronización: " + sincronia + "%");
            }
            case RACIONES -> dar(nivel, pos, j, Contenido.RACION.get(), 6000, "Una ración caliente cae en la bandeja.",
                    "Cupo agotado. Vuelve más tarde.");
            case CAFETERA -> dar(nivel, pos, j, Contenido.TE.get(), 12000, "Té medicado, recién hecho.",
                    "La máquina gotea. Aún no hay otro.");
            case NEVERA -> dar(nivel, pos, j, Contenido.CERVEZA.get(), 8000, "Una lata helada. Misato no lo sabrá.",
                    "Solo queda hielo.");
            case TAQUILLA -> dar(nivel, pos, j, al(nivel, List.of("a", "b", "c")).equals("a") ? Contenido.CIGARRILLO.get()
                    : Contenido.COMPONENTE.get(), 12000, "Encuentras algo olvidado al fondo.", "Nada más que polvo y una foto vieja.");
            case CAJA_MILITAR -> dar(nivel, pos, j, Contenido.RACION.get(), 24000, "Suministros de reserva.",
                    "Caja vacía.");
            case DUCHA -> {
                humo(nivel, pos, ParticleTypes.FALLING_WATER, 60, 1.9);
                sonar(nivel, pos, SoundEvents.WEATHER_RAIN, 1.2F);
                if (Esperas.usar(j, "mueble:ducha", 2400)) {
                    CampoL.sumar(j, -40);
                    Cordura.sumar(j, 5);
                    j.clearFire();
                    decir(j, "El agua se lleva el polvo rojo.");
                } else {
                    decir(j, "Agua fría. Ya estás limpia.");
                }
            }
            case LAVABO -> {
                humo(nivel, pos, ParticleTypes.SPLASH, 12, 1.0);
                sonar(nivel, pos, SoundEvents.BUCKET_EMPTY, 1.4F);
                if (Esperas.usar(j, "mueble:lavabo", 1200)) Cordura.sumar(j, 3);
                decir(j, "Te mojas la cara. El reflejo tarda un instante en moverse.");
            }
            case LAVADORA -> {
                sonar(nivel, pos, SoundEvents.MINECART_INSIDE, 1.6F);
                decir(j, "El tambor gira con un traqueteo hipnótico.");
            }
            case SERVIDOR -> {
                sonar(nivel, pos, SoundEvents.BEACON_AMBIENT, 1.8F);
                humo(nivel, pos, ParticleTypes.ENCHANT, 20, 1.3);
                decir(j, al(nivel, List.of("MAGNUS: dos votos a favor, uno en contra.", "MAGNUS: acceso denegado.",
                        "MAGNUS: la pregunta no admite respuesta.")));
            }
            case GENERADOR -> {
                sonar(nivel, pos, SoundEvents.BEACON_POWER_SELECT, 0.5F);
                humo(nivel, pos, ParticleTypes.SMOKE, 12, 1.1);
                decir(j, "Carga auxiliar al " + (70 + nivel.getRandom().nextInt(30)) + "%.");
            }
            case RADIO -> {
                sonar(nivel, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.6F + nivel.getRandom().nextFloat());
                humo(nivel, pos, ParticleTypes.NOTE, 4, 0.9);
                if (Esperas.usar(j, "mueble:radio", 2400)) Cordura.sumar(j, 8);
                decir(j, "Pista 25... otra vez la 26. La cinta vuelve a empezar.");
            }
            case PANEL_ASCENSOR -> cambiarCubierta(nivel, j);
            case EXTINTOR -> {
                j.clearFire();
                humo(nivel, pos, ParticleTypes.CLOUD, 30, 0.8);
                sonar(nivel, pos, SoundEvents.FIRE_EXTINGUISH, 1.0F);
            }
            case MESA -> decir(j, al(nivel, List.of("Tazas frías y un informe sin firmar.", "Alguien dejó un dibujo de la aldea.",
                    "Un mazo de cartas a medio repartir.")));
            default -> { }
        }
    }
}
