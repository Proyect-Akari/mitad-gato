package com.tercerimpacto;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import com.tercerimpacto.dialogo.Conversaciones;
import com.tercerimpacto.npc.Personaje;
import com.tercerimpacto.npc.Rol;

/** Escenario para la prueba automática (solo con la variable de entorno TI_PRUEBA). */
final class Prueba {
    private static final Logger LOG = LogUtils.getLogger();
    private static int ticks;
    private static Personaje ritsuko;

    static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer j)) return;
        ServerLevel nivel = (ServerLevel) j.level();
        ticks++;
        j.setData(Datos.EXPOSICION, 0);
        if (ticks == 20) {
            BlockPos base = new BlockPos(j.getBlockX(), 150, j.getBlockZ());
            for (BlockPos p : BlockPos.betweenClosed(base.offset(-9, -1, -9), base.offset(9, 6, 9))) {
                nivel.setBlockAndUpdate(p, p.getY() < base.getY()
                        ? Contenido.ROCA_PETRIFICADA.get().defaultBlockState() : Blocks.AIR.defaultBlockState());
            }
            plataforma = base;
            j.teleportTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
            j.setYRot(0);
            j.getAbilities().invulnerable = true;
            nivel.setDayTime(6000);
            int x = -4;
            for (Rol rol : Rol.values()) {
                Personaje p = Contenido.PERSONAJES.get(rol).get()
                        .spawn(nivel, base.offset(x, 0, -3), EntitySpawnReason.COMMAND);
                if (p != null) {
                    p.setNoAi(true);
                    p.setYRot(0);
                    p.setYHeadRot(0);
                    p.setYBodyRot(0);
                }
                if (rol == Rol.RITSUKO) ritsuko = p;
                x += 2;
            }
            nivel.setBlockAndUpdate(base.offset(3, 0, 1), Contenido.BRASERO.get().defaultBlockState());
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                    new ItemStack(Contenido.CIGARRILLO.get(), 16));
        }
        if (ticks > 20 && ticks < 300) j.setData(Datos.CORDURA, 8);
        if (ticks == 40) {
            BlockPos silla = plataforma.offset(-3, 0, 1);
            nivel.setBlockAndUpdate(silla, com.tercerimpacto.mueble.Muebles.BLOQUES.get(com.tercerimpacto.mueble.Mueble.SILLA)
                    .get().defaultBlockState());
            com.tercerimpacto.mueble.Asiento.sentar(nivel, silla, j, 0.35);
        }
        if (ticks == 90) {
            LOG.info("CHEQUEO silla sentada={}", j.isPassenger());
            j.stopRiding();
            j.teleportTo(plataforma.getX() + 0.5, plataforma.getY(), plataforma.getZ() + 0.5);
        }
        if (ticks == 700 && ritsuko != null) com.tercerimpacto.ia.Charla.hablar(j, ritsuko, "hola, me seguís?");
        if (ticks == 820 && ritsuko != null) {
            LOG.info("CHEQUEO ia modo={}", com.tercerimpacto.npc.Registro.de(nivel.getServer()).ficha(Rol.RITSUKO).modo);
        }
        if (ticks == 620 && ritsuko != null) Conversaciones.abrir(j, ritsuko);
        // Encargo completo: un leñador tala un árbol, fabrica una mesa y la entrega.
        if (ticks == 780) encargar(j, nivel);
        if (ticks == 1480) {
            LOG.info("CHEQUEO encargo mesas={} pendiente={} mochila={}",
                    j.getInventory().countItem(net.minecraft.world.item.Items.CRAFTING_TABLE),
                    lenador.encargos().describirPendiente(), lenador.encargos().describirMochila());
        }
        if (ticks == 1490) {
            var hierro = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 2);
            boolean trato = com.tercerimpacto.npc.Trueque.cambiar(j, lenador, hierro);
            LOG.info("CHEQUEO trueque={} quedan={}", trato, hierro.getCount());
        }
        if (ticks == 1492) armas(j, nivel);
        if (ticks == 1494) cultivos(j, nivel);
        if (ticks == 1495) {
            LOG.info("CHEQUEO ordenes {}", com.tercerimpacto.ia.Charla.probarOrdenes());
        }
        if (ticks == 1499) {
            com.tercerimpacto.sistemas.Escenas.llegada(j);
            com.tercerimpacto.sistemas.Escenas.interceptar(nivel, j);
            LOG.info("CHEQUEO escenas llegada={} huida={}", com.tercerimpacto.progreso.Progreso.ver(j, "llegada"),
                    com.tercerimpacto.progreso.Progreso.ver(j, "huida"));
        }
        if (ticks == 1498) {
            BlockPos p = j.blockPosition().offset(2, 0, 0);
            var puerta = com.tercerimpacto.sistemas.Sistemas.PUERTA.get();
            nivel.setBlock(p, puerta.defaultBlockState(), 2);
            nivel.setBlock(p.above(), puerta.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                    net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 2);
            String donde = Long.toString(p.asLong());
            com.tercerimpacto.sistemas.PuertaBlindadaBlock.marcar(j, donde, 123456);
            com.tercerimpacto.sistemas.VidaDiaria.fiesta(nivel, j);
            LOG.info("CHEQUEO puerta abierta={} fiesta=ok", nivel.getBlockState(p)
                    .getOptionalValue(net.minecraft.world.level.block.DoorBlock.OPEN).orElse(false));
        }
        if (ticks == 1497) {
            boolean salio = com.tercerimpacto.sistemas.Eventos.empezar(j, com.tercerimpacto.sistemas.Eventos.Tipo.SUMINISTROS);
            var mesa = com.tercerimpacto.sistemas.Sistemas.MESA_DE_EMPALMES.get();
            LOG.info("CHEQUEO eventos suministros={} mesa={}", salio, mesa.getDescriptionId());
        }
        if (ticks == 1496) {
            com.tercerimpacto.sistemas.Asedios.empezar(j,
                    new com.tercerimpacto.campo.CampoLData.Pilar(plataforma, nivel.getGameTime()));
            LOG.info("CHEQUEO asedio atacantes={}", com.tercerimpacto.sistemas.Asedios.cancelar(j));
        }
        if (ticks == 1493) {
            for (int i = 0; i < com.tercerimpacto.sistemas.Momentos.CUANTOS; i++) com.tercerimpacto.sistemas.Momentos.ocurrir(j, i);
            for (var t : com.tercerimpacto.rol.RolItem.Tipo.values()) com.tercerimpacto.rol.Rolplay.usar(j, t);
            com.tercerimpacto.progreso.Diario.tick(j);
            LOG.info("CHEQUEO rol momentos=ok cultivos={} mate={} dia={}", com.tercerimpacto.sistemas.Sistemas.VARIEDADES.size(),
                    j.getInventory().countItem(com.tercerimpacto.rol.Rolplay.MATE.get()),
                    com.tercerimpacto.progreso.Progreso.ver(j, "diario_dia"));
        }
        if (ticks == 1491) {
            com.tercerimpacto.social.Mensajes.orden(j, new com.tercerimpacto.social.ChatPayload(1, "", 1));
            com.tercerimpacto.social.Mensajes.orden(j, new com.tercerimpacto.social.ChatPayload(2, "hola, ¿cómo estás?", 0));
            j.getInventory().placeItemBackInInventory(new ItemStack(net.minecraft.world.item.Items.WHEAT, 6));
            com.tercerimpacto.social.Mensajes.orden(j, new com.tercerimpacto.social.ChatPayload(1, "", 1));
            int antes = com.tercerimpacto.social.Honor.ver(j);
            com.tercerimpacto.social.Honor.sumar(j, -5, "prueba");
            com.tercerimpacto.npc.Trueque.abrir(j, lenador);
            com.tercerimpacto.npc.Trueque.trato(j, new com.tercerimpacto.npc.TratoPayload(lenador.getId(), 0));
            LOG.info("CHEQUEO social mate={} honor={}->{} celular={}",
                    j.getInventory().countItem(com.tercerimpacto.rol.Rolplay.MATE.get()), antes,
                    com.tercerimpacto.social.Honor.ver(j),
                    j.getInventory().countItem(Contenido.CELULAR.get()));
        }
        if (ticks == 1488) {
            com.tercerimpacto.social.Alertas.empezar(j, 0);
            com.tercerimpacto.progreso.Diario.evento(j, "cosechar", 6);
            int armadas = 0;
            for (int i = 0; i < com.tercerimpacto.social.Alertas.cuantas(); i++) {
                if (com.tercerimpacto.social.Alertas.empezar(j, i)) armadas++;
            }
            LOG.info("CHEQUEO alertas armadas={} caldo={}", armadas,
                    j.getInventory().countItem(com.tercerimpacto.sistemas.Sistemas.CALDO.get()));
        }
        if (ticks == 1487) {
            var cuerpo = com.tercerimpacto.supervivencia.Cuerpo.Herida.CORTE;
            com.tercerimpacto.progreso.Progreso.poner(j, cuerpo.clave(), 1);
            boolean curo = com.tercerimpacto.supervivencia.Cuerpo.curar(j, cuerpo);
            com.tercerimpacto.supervivencia.Clima.forzar(nivel, com.tercerimpacto.supervivencia.Clima.Tipo.TORMENTA);
            com.tercerimpacto.supervivencia.Clima.tick(j);
            com.tercerimpacto.supervivencia.Cuerpo.tick(j);
            com.tercerimpacto.supervivencia.Sueno.pesadilla(j);
            BlockPos p = j.blockPosition().offset(1, 0, 0);
            var antes = nivel.getBlockState(p);
            nivel.setBlockAndUpdate(p, Contenido.CHATARRA.get().defaultBlockState());
            com.tercerimpacto.supervivencia.Reciclaje.empezar(j, p);
            com.tercerimpacto.supervivencia.Reciclaje.resolver(j, true);
            boolean desarmado = nivel.getBlockState(p).isAir();
            nivel.setBlockAndUpdate(p, antes);
            nivel.getServer().getCommands().performPrefixedCommand(j.createCommandSourceStack(), "ark set_trust asuka 30");
            nivel.getServer().getCommands().performPrefixedCommand(j.createCommandSourceStack(), "ark debug_ai");
            com.tercerimpacto.supervivencia.Clima.forzar(nivel, com.tercerimpacto.supervivencia.Clima.Tipo.DESPEJADO);
            j.removeAllEffects();
            LOG.info("CHEQUEO cuerpo curo={} desarmado={} clima=ok", curo, desarmado);
        }
        if (ticks == 1486) {
            com.tercerimpacto.social.Contratos.empezar(j, 0);
            com.tercerimpacto.social.Contratos.evento(j, "cosechar", 50);
            for (int i = 1; i < com.tercerimpacto.social.Contratos.cuantos(); i++) com.tercerimpacto.social.Contratos.empezar(j, i);
            com.tercerimpacto.social.Contratos.tick(j);
            LOG.info("CHEQUEO contratos total={} lineas={}", com.tercerimpacto.progreso.Progreso.ver(j, "con_total"),
                    com.tercerimpacto.social.Contratos.lineas(j));
            com.tercerimpacto.social.Contratos.abandonar(j);
        }
        if (ticks == 1485) {
            com.tercerimpacto.mundo.Obras.ver(j);
            var modo = j.gameMode.getGameModeForPlayer();
            j.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            var sitio = com.tercerimpacto.mundo.Sitio.centro(nivel);
            LOG.info("CHEQUEO sitio {}", sitio);
            sitio.ifPresent(c -> {
                for (int u = -88; u <= 88; u += 8) {
                    for (int v = -56; v <= 56; v += 8) nivel.getChunk(c.offset(u, 0, v));
                }
            });
            for (int i = 0; i < 5; i++) com.tercerimpacto.mundo.Obras.entregar(j);
            j.setGameMode(modo);
            BlockPos g = j.blockPosition().offset(0, 8, 0);
            nivel.setBlockAndUpdate(g, com.tercerimpacto.energia.Energia.GENERADOR.get().defaultBlockState());
            nivel.setBlockAndUpdate(g.east(), Contenido.CABLE.get().defaultBlockState());
            nivel.setBlockAndUpdate(g.east(2), com.tercerimpacto.energia.Energia.FOCO.get().defaultBlockState());
            int focos = com.tercerimpacto.energia.Red.repartir(nivel, g, true);
            boolean luz = nivel.getBlockState(g.east(2)).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT);
            for (BlockPos p : new BlockPos[] {g, g.east(), g.east(2)}) nivel.removeBlock(p, false);
            LOG.info("CHEQUEO aldea obras={} focos={} luz={}", com.tercerimpacto.mundo.Obras.nivel(j), focos, luz);
            com.tercerimpacto.progreso.Progreso.poner(j, "obras", 0);
        }
        if (ticks == 1484) {
            var guardia = Contenido.HABITANTE.get().create(nivel, net.minecraft.world.entity.EntitySpawnReason.EVENT);
            guardia.snapTo(j.getX() + 1, j.getY(), j.getZ(), 0, 0);
            guardia.asignar(com.tercerimpacto.npc.Oficio.SOLDADO, j.blockPosition(), -1);
            nivel.addFreshEntity(guardia);
            com.tercerimpacto.sigilo.Sigilo.noquear(j, guardia);
            boolean ko = guardia.isNoAi();
            guardia.discard();
            com.tercerimpacto.social.Radio.sintonizar(j);
            com.tercerimpacto.social.Archivo.foto(j);
            com.tercerimpacto.social.Archivo.expedientes(j);
            com.tercerimpacto.social.Archivo.respaldar(j, 9);
            LOG.info("CHEQUEO sigilo ko={} album={}", ko, com.tercerimpacto.progreso.Progreso.ver(j, "alb_total"));
        }
        if (ticks == 1483) {
            var c = com.tercerimpacto.mundo.Sitio.centro(nivel).orElseThrow();
            int y = com.tercerimpacto.mundo.Nave.ALTURA + 1;
            int puertas = 0, rejillas = 0, cerradas = 0, techos = 0;
            var antes = j.position();
            var modo = j.gameMode.getGameModeForPlayer();
            j.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            for (int u = -300; u <= 200 && puertas < 6; u++) {
                BlockPos p = new BlockPos(c.getX() + u, y, c.getZ() + 9);
                nivel.getChunk(p.getX() >> 4, p.getZ() >> 4);
                var estado = nivel.getBlockState(p);
                if (!estado.is(Contenido.COMPUERTA.get())) continue;
                var area = com.tercerimpacto.mundo.Zonas.en(nivel, p);
                if (area == null || area == com.tercerimpacto.mundo.Zonas.Area.PROPIA) continue;
                puertas++;
                j.teleportTo(p.getX() + 0.5, y, p.getZ() + 2.5);
                j.tickCount = 0;
                com.tercerimpacto.social.Accesos.tick(j);
                if (!nivel.getBlockState(p).getValue(net.minecraft.world.level.block.DoorBlock.OPEN)) cerradas++;
                for (int d = -7; d <= 7; d++) {
                    if (nivel.getBlockState(p.east(d)).is(com.tercerimpacto.social.Accesos.REJILLA.get())) {
                        rejillas++;
                        break;
                    }
                }
                for (int d = -8; d <= 8; d++) {
                    if (nivel.getBlockState(p.offset(d, 4, 0)).is(com.tercerimpacto.social.Accesos.REJILLA.get())) {
                        techos++;
                        break;
                    }
                }
                u += 8;
            }
            com.tercerimpacto.social.Accesos.pedir(j, com.tercerimpacto.npc.Rol.RITSUKO);
            com.tercerimpacto.ia.Charla.porCelular(j, com.tercerimpacto.npc.Rol.MARI, "hola");
            j.setGameMode(modo);
            j.teleportTo(antes.x, antes.y, antes.z);
            LOG.info("CHEQUEO accesos puertas={} cerradas={} rejillas={}", puertas, cerradas, rejillas);
            com.tercerimpacto.social.Entrevista.empezar(j);
            for (int i = 0; i < 3; i++) com.tercerimpacto.social.Entrevista.responder(j, 0);
            com.tercerimpacto.social.Reacciones.tick(j);
            LOG.info("CHEQUEO nuevo techos={} entrevista=ok", techos);
            for (int i = 6; i < com.tercerimpacto.social.Contratos.cuantos(); i++) com.tercerimpacto.social.Contratos.empezar(j, i);
            com.tercerimpacto.social.Contratos.tick(j);
            com.tercerimpacto.social.Contratos.abandonar(j);
            com.tercerimpacto.social.Historia.tick(j);
            com.tercerimpacto.social.Rutinas.tick(j);
            int camaras = 0;
            for (int u = -300; u <= 200; u++) {
                for (int v : new int[] {8, 10}) {
                    if (nivel.getBlockState(new BlockPos(c.getX() + u, y + 3, c.getZ() + v))
                            .is(com.tercerimpacto.social.Accesos.CAMARA.get())) camaras++;
                }
            }
            LOG.info("CHEQUEO segunda camaras={} contratos={}", camaras, com.tercerimpacto.social.Contratos.cuantos());
            StringBuilder salas = new StringBuilder();
            for (String sala : new String[] {"registro", "farmacia", "laboratorio", "misato", "pilotos", "comunicaciones", "puente"}) {
                salas.append(sala).append('=').append(com.tercerimpacto.mundo.Zonas.cubierta(sala)).append(' ');
            }
            com.tercerimpacto.progreso.Progreso.poner(j, "tarjeta_dada", 1);
            for (int i = 0; i < 7; i++) com.tercerimpacto.social.Secreto.hallar(j);
            LOG.info("CHEQUEO secreto paso={} {}", com.tercerimpacto.progreso.Progreso.ver(j, "secreto"), salas);
            com.tercerimpacto.progreso.Progreso.poner(j, "secreto", 0);
        }
        if (ticks == 1482) {
            BlockPos g = j.blockPosition().offset(0, 10, 0);
            var energia = com.tercerimpacto.energia.Energia.class;
            nivel.setBlockAndUpdate(g, com.tercerimpacto.energia.Energia.GENERADOR.get().defaultBlockState()
                    .setValue(com.tercerimpacto.energia.GeneradorBlock.CARGA, 2));
            nivel.setBlockAndUpdate(g.east(), com.tercerimpacto.energia.Energia.BATERIA.get().defaultBlockState());
            nivel.setBlockAndUpdate(g.east(2), com.tercerimpacto.energia.Energia.UV.get().defaultBlockState());
            nivel.getBlockState(g).tick(nivel, g, nivel.getRandom());
            int guardada = nivel.getBlockState(g.east()).getValue(com.tercerimpacto.energia.BateriaBlock.CARGA);
            nivel.getBlockState(g).tick(nivel, g, nivel.getRandom());
            boolean luz = nivel.getBlockState(g.east(2)).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT);
            for (BlockPos p : new BlockPos[] {g, g.east(), g.east(2)}) nivel.removeBlock(p, false);
            com.tercerimpacto.mundo.Unidades.dano(j, 40);
            com.tercerimpacto.mundo.Unidades.ver(j);
            LOG.info("CHEQUEO maquinas bateria={} luzConReserva={}", guardada, luz);
        }
        if (ticks == 1481) {
            int antes = com.tercerimpacto.progreso.Progreso.ver(j, "obras");
            com.tercerimpacto.progreso.Progreso.poner(j, "obras", Math.max(1, antes));
            com.tercerimpacto.mundo.Unidades.ver(j);
            var u = com.tercerimpacto.Contenido.EGIDA.get().create(nivel, net.minecraft.world.entity.EntitySpawnReason.EVENT);
            u.snapTo(j.getX(), j.getY(), j.getZ(), 0, 0);
            nivel.addFreshEntity(u);
            u.activar(90, 100);
            boolean sube = j.startRiding(u, true, true);
            com.tercerimpacto.mundo.Unidades.orden(j, "atacar");
            com.tercerimpacto.mundo.Unidades.orden(j, "barrera");
            com.tercerimpacto.mundo.Unidades.orden(j, "cambiar");
            LOG.info("CHEQUEO unidades campo={} arma2={}", u.barreraActiva(), u.empunada());
            LOG.info("CHEQUEO unidades sube={} arma={} barrera={} energia={}", sube, u.esperaArma(), u.esperaEscudo(), u.energia());
            j.stopRiding();
            u.discard();
            com.tercerimpacto.progreso.Progreso.poner(j, "obras", antes);
        }
        if (ticks == 1480) {
            for (var tipo : java.util.List.of(com.tercerimpacto.enemigo.Enemigos.BEHEMOT.get(),
                    com.tercerimpacto.enemigo.Enemigos.NEFILIM.get(), com.tercerimpacto.enemigo.Enemigos.OFANIM.get())) {
                var m = tipo.create(nivel, net.minecraft.world.entity.EntitySpawnReason.EVENT);
                m.snapTo(j.getX(), j.getY() + 80, j.getZ() + 60, 0, 0);
                nivel.addFreshEntity(m);
                var blanco = com.tercerimpacto.enemigo.Enemigos.DRON.get().create(nivel, net.minecraft.world.entity.EntitySpawnReason.EVENT);
                blanco.snapTo(j.getX(), j.getY() + 80, j.getZ() + 90, 0, 0);
                m.probar(nivel, blanco);
                LOG.info("CHEQUEO jefe {} alto={} campo={}", m.getName().getString(), (int) m.getBbHeight(), (int) m.campo());
                m.discard();
            }
        }
        if (ticks >= 1500) recorrido(j, ticks - 1500);
    }

    private static com.tercerimpacto.npc.Habitante lenador;

    private static void encargar(ServerPlayer j, ServerLevel nivel) {
        BlockPos arbol = plataforma.offset(6, 0, 5);
        for (BlockPos p : BlockPos.betweenClosed(arbol.offset(-1, 3, -1), arbol.offset(1, 3, 1))) {
            nivel.setBlockAndUpdate(p, Blocks.OAK_LEAVES.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LeavesBlock.DISTANCE, 1));
        }
        for (int y = 0; y < 3; y++) nivel.setBlockAndUpdate(arbol.above(y), Blocks.OAK_LOG.defaultBlockState());
        lenador = Contenido.HABITANTE.get().spawn(nivel, j.blockPosition().offset(1, 0, 1), EntitySpawnReason.COMMAND);
        lenador.asignar(com.tercerimpacto.npc.Oficio.LENADOR, plataforma, -1);
        com.tercerimpacto.ia.Charla.hablar(j, lenador, "traeme una mesa de madera");
    }

    private static void armas(ServerPlayer j, ServerLevel nivel) {
        var recetas = nivel.getServer().getRecipeManager().getRecipes().stream()
                .filter(r -> r.id().identifier().getNamespace().equals(TercerImpacto.MOD_ID)).count();
        var antes = j.getMainHandItem().copy();
        var angel = com.tercerimpacto.enemigo.Enemigos.OCTAEDRO.get().spawn(nivel, plataforma.above(12), EntitySpawnReason.COMMAND);
        float campo = angel.campo(), vida = angel.getHealth();
        j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.item.ItemStack(com.tercerimpacto.equipo.Equipo.LANZA.get()));
        angel.hurtServer(nivel, nivel.damageSources().playerAttack(j), 9);
        var pistola = new net.minecraft.world.item.ItemStack(com.tercerimpacto.equipo.Equipo.PISTOLA.get());
        pistola.set(com.tercerimpacto.equipo.Equipo.CARGA.get(), 8);
        j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pistola);
        pistola.getItem().use(nivel, j, net.minecraft.world.InteractionHand.MAIN_HAND);
        LOG.info("CHEQUEO armas recetas={} campo={}->{} vida={}->{} balas={}", recetas, campo, angel.campo(), vida,
                angel.getHealth(), pistola.getOrDefault(com.tercerimpacto.equipo.Equipo.CARGA.get(), -1));
        angel.discard();
        j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, antes);
    }

    private static void cultivos(ServerPlayer j, ServerLevel nivel) {
        BlockPos b = plataforma.above(6);
        nivel.setBlockAndUpdate(b, com.tercerimpacto.sistemas.Sistemas.BANDEJA.get().defaultBlockState());
        nivel.setBlockAndUpdate(b.above(), com.tercerimpacto.sistemas.Sistemas.CULTIVO_TOMATE.get().defaultBlockState());
        var receta = com.tercerimpacto.sistemas.Lavado.de(nivel.getServer(), com.tercerimpacto.sistemas.Sistemas.TOMATE_SUCIO.get());
        com.tercerimpacto.sistemas.Portatil.abrir(j, 0);
        LOG.info("CHEQUEO invernadero planta={} lavado={}", nivel.getBlockState(b.above()).getBlock().getDescriptionId(),
                receta == null ? "falta" : receta.segundos() + "s");
    }

    private static final String[] PARADAS = {"desfile", "terminal", "aldea", "cabana", "jardin", "puente", "hallazgo", "enemigos"};
    private static final int ESPERA = 500;
    private static BlockPos meta;
    private static BlockPos plataforma;

    /** Visita cada bioma nuevo y marca cuándo sacar la captura. */
    private static void recorrido(ServerPlayer j, int t) {
        int parada = Math.min(t / ESPERA, PARADAS.length - 1);
        int fin = (PARADAS.length + 2) * ESPERA;
        if (t > fin + 22 && t < fin + 200 && j.getVehicle() != null) {
            double y = j.getVehicle().getY();
            if (alturaInicial == 0) alturaInicial = y;
            alturaMaxima = Math.max(alturaMaxima, y);
        }
        if (t == fin + 200) LOG.info("CABINA QUIETA");
        if (t == fin + 326) LOG.info("CABINA LISTA");
        if (j.getVehicle() instanceof com.tercerimpacto.vehiculo.Unidad u) {
            carreraMaxima = Math.max(carreraMaxima, u.carrera());
            if (t == fin + 200) LOG.info("CHEQUEO carrera max={} y={}", (int) (carreraMaxima * 100), (int) u.getY());
            var angel = com.tercerimpacto.sistemas.Operacion.jefe();
            if (t == fin + 290) u.golpear(j);
            if (t == fin + 291) LOG.info("CHEQUEO golpe accion={}", u.accion());
            if (t == fin + 305 && angel != null) LOG.info("CHEQUEO duelo inicio={}", u.intentarDuelo(angel, true));
            if (t > fin + 305 && t < fin + 338 && t % 4 == 0) u.pulso();
            if (t == fin + 337) LOG.info("CHEQUEO duelo barra={} t={}", u.duelo(), u.tiempoDuelo());
        }
        // Primero se llega al lugar y se deja cargar; recién después se sube a la unidad.
        if (t == fin + 1) {
            var nivelLejos = (ServerLevel) j.level();
            var centro = com.tercerimpacto.mundo.Sitio.centro(nivelLejos).orElseThrow();
            int bx = centro.getX() + 700, bz = centro.getZ() + 900, by = 245;
            // Una pista plana en el aire: sin nave ni lomas que estorben las fotos.
            for (int x = -60; x < 260; x++) for (int z = -20; z <= 20; z++) {
                nivelLejos.setBlock(new BlockPos(bx + x, by - 1, bz + z), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            }
            j.setGameMode(GameType.CREATIVE);
            j.teleportTo(nivelLejos, bx, by, bz, java.util.Set.of(), -90, 16, true);
        }
        if (t == fin + 19 && t > 0) LOG.info("CHEQUEO lugar {}", j.blockPosition().toShortString());
        if (t == fin + 20 || t == fin + 230 || t == fin + 340 || t == fin + 420) modelos(j, t - fin);
        if (t >= fin) return;
        ServerLevel nivel = (ServerLevel) j.level();
        // La última parada dura el triple, para que cargue la nave entera.
        int fase = t - parada * ESPERA;
        String nombre = PARADAS[parada];
        if (fase == 0) {
            j.setGameMode(GameType.SPECTATOR);
            nivel.setDayTime(nombre.equals("cabana") ? 16000 : 6000);
            if (nombre.equals("aldea")) soltarPersonajes(nivel);
            meta = buscar(nivel, nombre);
            LOG.info("PARADA {} en {}", nombre, meta);
            if (meta != null && !nombre.equals("enemigos")) mirar(j, nivel, nombre, false);
            if (nombre.equals("enemigos")) j.connection.teleport(plataforma.getX() + 0.5, plataforma.getY() + 2.5, plataforma.getZ() + 9.5, 180, 6);
        }
        if (fase == 120 && meta != null && !nombre.equals("enemigos")) mirar(j, nivel, nombre, true);
        if (nombre.equals("cabana") && (fase == 130 || fase == 450)) {
            for (Personaje q : nivel.getEntitiesOfClass(Personaje.class, j.getBoundingBox().inflate(120))) {
                LOG.info("PERSONAJE {} dormido={} en {}", q.rol(), q.isSleeping(), q.blockPosition().subtract(meta));
            }
        }
        // El libro tiene que llegar al cliente antes de poder abrirlo.
        if (fase == 200 && nombre.equals("puente")) {
            j.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.item.ItemStack(Contenido.GUIA.get()));
        }
        if (fase == 340 && nombre.equals("puente")) {
            j.openItemGui(j.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        if (fase == 420 && nombre.equals("hallazgo") && meta != null) {
            var h = com.tercerimpacto.mundo.Hallazgos.en(nivel, Math.floorDiv(meta.getX(), com.tercerimpacto.mundo.Hallazgos.CELDA), Math.floorDiv(meta.getZ(), com.tercerimpacto.mundo.Hallazgos.CELDA))
                    .orElseThrow();
            boolean hay = nivel.getBlockState(h.caja()).is(Contenido.CAJA_NEGRA.get());
            com.tercerimpacto.progreso.Registros.leer(j, h.caja());
            LOG.info("CHEQUEO hallazgo {} caja={} total={}", h.tipo(), hay, com.tercerimpacto.progreso.Progreso.ver(j, "hallazgos"));
        }
        if (fase == 130 && nombre.equals("enemigos")) desfileEnemigos(j, nivel);
        if (nombre.equals("enemigos") && fase > 130) {
            nivel.getEntitiesOfClass(com.tercerimpacto.enemigo.Latigo.class, j.getBoundingBox().inflate(40))
                    .forEach(com.tercerimpacto.enemigo.Enemigo::destellar);
        }
        if (fase == 400 && nombre.equals("desfile")) {
            var h = nivel.getEntitiesOfClass(com.tercerimpacto.npc.Habitante.class, j.getBoundingBox().inflate(200));
            if (!h.isEmpty()) com.tercerimpacto.npc.Trueque.abrir(j, h.get(0));
        }
        if (fase == 400 && nombre.equals("aldea")) com.tercerimpacto.social.Mensajes.enviar(j, 1, true);
        if (fase == 100 && nombre.equals("terminal")) {
            com.tercerimpacto.progreso.Terminales.abrir(j, "misiones", j.blockPosition());
        }
        if (fase == 200 && nombre.equals("vehiculos") && meta != null) {
            BlockPos p = plataforma.offset(-4, 0, 3);
            Contenido.TODOTERRENO.get().spawn(nivel, p, EntitySpawnReason.COMMAND);
            var v = com.tercerimpacto.vehiculo.Vtol.enviar(j);
            if (v != null) v.snapTo(plataforma.getX() + 3, plataforma.getY() + 3, plataforma.getZ() - 3, 45, 0);
            var asuka = com.tercerimpacto.npc.Registro.traer(nivel, Rol.ASUKA, plataforma.offset(0, 0, 3));
            if (asuka != null) asuka.ordenar(j, com.tercerimpacto.npc.Registro.Modo.SEGUIR);
        }
        if (fase == (parada == PARADAS.length - 1 ? 3 * ESPERA - 60 : ESPERA - 60)) LOG.info("ESCENA {}", parada + 5);
    }

    /** Sube al Centinela, dispara y después lo mira desde afuera. */
    private static double alturaInicial, alturaMaxima;
    private static float carreraMaxima;

    private static void modelos(ServerPlayer j, int t) {
        ServerLevel nivel = (ServerLevel) j.level();
        if (t == 20) {
            nivel.setDayTime(6000);
            var pista = com.tercerimpacto.mundo.Sitio.centro(nivel).orElseThrow();
            LOG.info("CHEQUEO pista antes {}", j.blockPosition().toShortString());
            j.stopRiding();
            j.teleportTo(nivel, pista.getX() + 700, 245, pista.getZ() + 900, java.util.Set.of(), -90, 16, true);
            var u = com.tercerimpacto.Contenido.CENTINELA.get().create(nivel, net.minecraft.world.entity.EntitySpawnReason.EVENT);
            u.snapTo(j.getX(), j.getY(), j.getZ(), -90, 0);
            nivel.addFreshEntity(u);
            u.activar(95, 100);
            j.startRiding(u, true, true);
            u.puesto(j.blockPosition());
            u.lanzar();
            com.tercerimpacto.sistemas.Operacion.ultima(j, j.blockPosition());
        } else if (t == 230) {
            var angel = com.tercerimpacto.sistemas.Operacion.jefe();
            if (angel != null) {
                // Apunta unos grados al costado: el fijado tiene que corregirlo.
                j.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                        angel.getBoundingBox().getCenter().add(6, 0, 6));
                LOG.info("CHEQUEO tiro antes vida={} campo={} dist={}", angel.getHealth(), angel.campo(), (int) angel.distanceTo(j));
            }
            com.tercerimpacto.mundo.Unidades.orden(j, "atacar");
        } else if (t == 340) {
            var u = j.getVehicle();
            j.stopRiding();
            j.setGameMode(GameType.SPECTATOR);
            if (u != null) j.teleportTo(nivel, u.getX() + 100, u.getY() + 90, u.getZ() + 60, java.util.Set.of(), 180, 55, true);
        } else {
            LOG.info("MODELOS LISTOS");
        }
        if (t == 230) LOG.info("CHEQUEO catapulta subio={}", (int) (alturaMaxima - alturaInicial));
        if (t == 340 && com.tercerimpacto.sistemas.Operacion.jefe() != null) {
            var angel = com.tercerimpacto.sistemas.Operacion.jefe();
            LOG.info("CHEQUEO tiro despues vida={} campo={}", angel.getHealth(), angel.campo());
            angel.kill(nivel);
        }
        if (t == 420) {
            var otro = com.tercerimpacto.sistemas.Operacion.jefe();
            LOG.info("CHEQUEO segunda_ola={}", otro == null ? "no" : otro.getType().getDescription().getString());
            com.tercerimpacto.social.Historia.ahora(j);
            com.tercerimpacto.sistemas.Operacion.terminar();
        }
        if (t == 230 || t == 340) {
            var jefe = com.tercerimpacto.sistemas.Operacion.jefe();
            var cerca = nivel.getEntitiesOfClass(com.tercerimpacto.vehiculo.Unidad.class, j.getBoundingBox().inflate(300),
                    com.tercerimpacto.vehiculo.Unidad::aliada);
            LOG.info("CHEQUEO operacion activa={} jefe={} a={} aliadas={} aliada_a={} cable={}", com.tercerimpacto.sistemas.Operacion.activa(),
                    jefe == null ? "no" : jefe.getType().getDescription().getString(), jefe == null ? -1 : (int) jefe.distanceTo(j),
                    cerca.size(), cerca.isEmpty() || jefe == null ? -1 : (int) cerca.get(0).distanceTo(jefe),
                    j.getVehicle() instanceof com.tercerimpacto.vehiculo.Unidad u && u.cable());
        }
        if (t == 230) LOG.info("CHEQUEO rifle accion={}", j.getVehicle() instanceof com.tercerimpacto.vehiculo.Unidad u ? u.accion() : -1);
    }

    private static void desfileEnemigos(ServerPlayer j, ServerLevel nivel) {
        BlockPos base = plataforma;
        nivel.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, j.getBoundingBox().inflate(32)).forEach(m -> m.discard());
        int i = 0;
        for (var tipo : com.tercerimpacto.enemigo.Enemigos.TODOS) {
            // Dos filas: los chicos delante, los Ángeles detrás.
            boolean chico = i < 3 || i == 7;
            int orden = i == 7 ? 3 : chico ? i : i - 3;
            var e = tipo.get().spawn(nivel, base.offset(orden * 4 - 6, chico ? 0 : 1, chico ? -1 : -7), EntitySpawnReason.COMMAND);
            if (e instanceof net.minecraft.world.entity.Mob m) {
                m.setNoAi(true);
                m.setYRot(0);
                m.setYHeadRot(0);
                m.setYBodyRot(0);
            }
            i++;
        }
        j.connection.teleport(base.getX() + 0.5, base.getY() + 2.5, base.getZ() + 9.5, 180, 6);
    }

    private static BlockPos bioma(ServerLevel nivel, String nombre, BlockPos desde) {
        ResourceKey<Biome> clave = ResourceKey.create(Registries.BIOME, TercerImpacto.id(nombre));
        var hallado = nivel.findClosestBiome3d(b -> b.is(clave), desde, 6400, 32, 64);
        return hallado == null ? null : hallado.getFirst();
    }

    /** El punto más cercano suele ser el borde: busca uno bien metido en el bioma. */
    private static BlockPos adentro(ServerLevel nivel, String nombre, BlockPos p) {
        if (p == null) return null;
        ResourceKey<Biome> clave = ResourceKey.create(Registries.BIOME, TercerImpacto.id(nombre));
        for (int r = 0; r <= 640; r += 32) {
            for (int x = -r; x <= r; x += 32) {
                for (int z = -r; z <= r; z += 32) {
                    BlockPos c = p.offset(x, 0, z);
                    if (nivel.getBiome(c).is(clave) && nivel.getBiome(c.offset(48, 0, 0)).is(clave)
                            && nivel.getBiome(c.offset(-48, 0, 0)).is(clave) && nivel.getBiome(c.offset(0, 0, 48)).is(clave)
                            && nivel.getBiome(c.offset(0, 0, -48)).is(clave)) return c;
                }
            }
        }
        return p;
    }

    private static BlockPos buscar(ServerLevel nivel, String parada) {
        BlockPos origen = new BlockPos(0, 70, 0);
        switch (parada) {
            case "desfile", "terminal", "enemigos": return plataforma;
            case "puesto": {
                BlockPos p = adentro(nivel, "paramo_rojo", bioma(nivel, "paramo_rojo", origen));
                if (p == null) return null;
                nivel.getChunk(p.getX() >> 4, p.getZ() >> 4);
                return new BlockPos(p.getX(), nivel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()), p.getZ());
            }
            case "hallazgo": {
                // La mano es lo más vistoso; si no hay ninguna cerca, sirve cualquier sitio.
                com.tercerimpacto.mundo.Hallazgos.Hallazgo otro = null;
                for (int a = -8; a <= 8; a++) {
                    for (int b = -8; b <= 8; b++) {
                        var h = com.tercerimpacto.mundo.Hallazgos.en(nivel, a, b).orElse(null);
                        if (h == null) continue;
                        if (h.tipo() == com.tercerimpacto.mundo.Hallazgos.Tipo.UNIDAD) return h.centro();
                        otro = h;
                    }
                }
                return otro == null ? null : otro.centro();
            }
            case "aldea", "cabana", "jardin": return com.tercerimpacto.mundo.Nave.cercana(nivel, origen)
                    .map(p -> com.tercerimpacto.mundo.Sitio.centro(nivel).orElse(p)).orElse(null);
            default: return com.tercerimpacto.mundo.Nave.cercana(nivel, origen).orElse(null);
        }
    }

    /** Borra el desfile para que los personajes aparezcan solos, como en una partida nueva. */
    private static void soltarPersonajes(ServerLevel nivel) {
        var registro = com.tercerimpacto.npc.Registro.de(nivel.getServer());
        for (Rol rol : Rol.values()) {
            var ficha = registro.ficha(rol);
            var p = com.tercerimpacto.npc.Registro.buscar(nivel.getServer(), ficha.uuid);
            if (p != null) p.discard();
            ficha.uuid = null;
            ficha.casa = null;
        }
    }

    /** Cámaras: la aldea desde arriba, la cabaña de noche y salas del arca. */
    private static void mirar(ServerPlayer j, ServerLevel nivel, String parada, boolean cargado) {
        int x = meta.getX(), y = meta.getY(), z = meta.getZ();
        if (parada.equals("aldea")) {
            j.connection.teleport(x - 48.0, y + 34.0, z + 62.0, -143, 32);
            return;
        }
        if (parada.equals("jardin")) {
            j.connection.teleport(x + 2.0, y + 14.0, z + 4.0, 35, 34);
            return;
        }
        if (parada.equals("hallazgo")) {
            j.connection.teleport(x + 6.0, y + 12.0, z + 34.0, 170, 0);
            return;
        }
        if (parada.equals("cabana")) {
            j.connection.teleport(x + 53.0, y + 1.6, z - 14.0, 180, 30);
            return;
        }
        int[] sala = com.tercerimpacto.mundo.Nave.sala(parada);
        if (sala == null) {
            j.connection.teleport(x + 0.5, y, z + 1.8, 180, 6);
            return;
        }
        // Desde un rincón junto a la puerta, mirando en diagonal al fondo.
        double u = sala[0] + 1.8, v = sala[2] + sala[3] * 2.2;
        float giro = (float) Math.toDegrees(Math.atan2(-Math.min(sala[4] - 4, 24), sala[3] * 13));
        j.connection.teleport(x + u, y + sala[1] * 7 + 3.6, z + v, giro, 27);
    }
}
