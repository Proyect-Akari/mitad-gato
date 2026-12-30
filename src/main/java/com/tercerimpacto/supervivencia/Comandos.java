package com.tercerimpacto.supervivencia;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import com.tercerimpacto.Datos;
import com.tercerimpacto.npc.Registro;
import com.tercerimpacto.npc.Relacion;
import com.tercerimpacto.npc.Rol;
import com.tercerimpacto.progreso.Progreso;
import com.tercerimpacto.sistemas.Momentos;
import com.tercerimpacto.social.Alertas;
import com.tercerimpacto.social.Honor;

/** Comandos /ark para probar cada cosa sin jugar horas. */
public final class Comandos {
    private interface Accion {
        String hacer(ServerPlayer j, int n);
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> numero(String nombre, int max, Accion a) {
        return Commands.literal(nombre).then(Commands.argument("n", IntegerArgumentType.integer(0, max))
                .executes(c -> correr(c, a, IntegerArgumentType.getInteger(c, "n"))));
    }

    private static int correr(CommandContext<CommandSourceStack> c, Accion a, int n) throws CommandSyntaxException {
        ServerPlayer j = c.getSource().getPlayerOrException();
        String texto = a.hacer(j, n);
        j.displayClientMessage(Component.literal("§b[ark] " + texto), false);
        return 1;
    }

    public static void registrar(RegisterCommandsEvent e) {
        var ark = Commands.literal("ark")
                .then(numero("chapter", 4, (j, n) -> {
                    Progreso.poner(j, "capitulo", n);
                    return "capítulo " + n;
                }))
                .then(numero("set_honor", 100, (j, n) -> {
                    Honor.sumar(j, n - Honor.ver(j), "comando");
                    return "honor " + n;
                }))
                .then(numero("set_lfield", 100, (j, n) -> {
                    j.setData(Datos.EXPOSICION, n);
                    return "contaminación " + n + "%";
                }))
                .then(numero("set_sanity", 100, (j, n) -> {
                    j.setData(Datos.CORDURA, n);
                    return "cordura " + n + "%";
                }))
                .then(numero("event", Alertas.cuantas() - 1, (j, n) -> Alertas.empezar(j, n) ? "evento " + n
                        : "no se pudo (falta el objeto o no hay terreno)"))
                .then(numero("contract", com.tercerimpacto.social.Contratos.cuantos() - 1, (j, n) -> {
                    com.tercerimpacto.social.Contratos.empezar(j, n);
                    return "contrato " + n;
                }))
                .then(Commands.literal("radio").executes(c -> correr(c, (j, n) -> {
                    com.tercerimpacto.social.Radio.sintonizar(j);
                    return "onda corta";
                }, 0)))
                .then(numero("surprise", Momentos.CUANTOS - 1, (j, n) -> {
                    Momentos.ocurrir(j, n);
                    return "sorpresa " + n;
                }))
                .then(numero("weather", 3, (j, n) -> {
                    Clima.forzar((net.minecraft.server.level.ServerLevel) j.level(), Clima.Tipo.values()[n]);
                    return "clima " + Clima.Tipo.values()[n].name().toLowerCase(java.util.Locale.ROOT);
                }))
                .then(numero("narrative", 1, (j, n) -> {
                    Progreso.poner(j, "modo_narrativo", n);
                    return n == 1 ? "modo narrativo (sin heridas ni frío)" : "modo realismo duro";
                }))
                .then(Commands.literal("operacion").executes(c -> correr(c, (j, n) -> {
                    var centro = com.tercerimpacto.mundo.Sitio.centro((net.minecraft.server.level.ServerLevel) j.level());
                    return com.tercerimpacto.sistemas.Operacion.empezar(j, centro.orElse(null)) ? "operación iniciada"
                            : "ya hay una en curso o acá no hay aldea";
                }, 0)))
                .then(Commands.literal("nightmare").executes(c -> correr(c, (j, n) -> {
                    Sueno.pesadilla(j);
                    return "pesadilla";
                }, 0)))
                .then(Commands.literal("debug_ai").executes(c -> correr(c, (j, n) -> com.tercerimpacto.ia.Charla.estado(), 0)));
        var confianza = Commands.literal("set_trust");
        for (Rol rol : Rol.values()) {
            confianza.then(Commands.literal(rol.id).then(Commands.argument("n", IntegerArgumentType.integer(-100, 100))
                    .executes(c -> correr(c, (j, n) -> {
                        var registro = Registro.de(((net.minecraft.server.level.ServerLevel) j.level()).getServer());
                        registro.ficha(rol).memoria.computeIfAbsent(j.getUUID(), id -> new Relacion()).confianza = n;
                        registro.setDirty();
                        return "confianza de " + rol.nombre + ": " + n;
                    }, IntegerArgumentType.getInteger(c, "n")))));
        }
        e.getDispatcher().register(ark.then(confianza));
        e.getDispatcher().register(Commands.literal("unidades")
                .executes(c -> correr(c, (j, n) -> {
                    com.tercerimpacto.mundo.Unidades.ver(j);
                    return "unidades";
                }, 0))
                .then(Commands.literal("pedir").executes(c -> correr(c, (j, n) -> {
                    com.tercerimpacto.mundo.Unidades.pedir(j);
                    return "permiso";
                }, 0)))
                .then(Commands.literal("reparar").executes(c -> correr(c, (j, n) -> {
                    com.tercerimpacto.mundo.Unidades.reparar(j);
                    return "mantenimiento";
                }, 0))));
        e.getDispatcher().register(Commands.literal("historia")
                .executes(c -> correr(c, (j, n) -> {
                    com.tercerimpacto.social.Historia.ahora(j);
                    return "historia";
                }, 0))
                .then(Commands.literal("final").executes(c -> correr(c, (j, n) -> {
                    if (!com.tercerimpacto.social.Historia.alFinal(j) && !j.isCreative()) return "todavía no: mirá /historia";
                    var centro = com.tercerimpacto.mundo.Sitio.centro((net.minecraft.server.level.ServerLevel) j.level());
                    if (centro.isEmpty() || j.blockPosition().distSqr(centro.get()) > 400 * 400) return "tenés que estar en la aldea";
                    return com.tercerimpacto.sistemas.Operacion.ultima(j, centro.get()) ? "la última operación"
                            : "ya hay una operación en curso";
                }, 0))));
        e.getDispatcher().register(Commands.literal("guia").executes(c -> correr(c, (j, n) -> {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(j, new com.tercerimpacto.progreso.TerminalPayload(
                    "juego_guia", "Guía", java.util.List.of(), java.util.List.of(), java.util.List.of()));
            return "guía abierta";
        }, 0)));
        e.getDispatcher().register(Commands.literal("expediente").executes(c -> correr(c, (j, n) -> {
            com.tercerimpacto.social.Secreto.ver(j);
            return "expediente";
        }, 0)));
        e.getDispatcher().register(Commands.literal("album").executes(c -> correr(c, (j, n) -> {
            com.tercerimpacto.social.Archivo.album(j);
            return "álbum";
        }, 0)));
        e.getDispatcher().register(Commands.literal("expedientes").executes(c -> correr(c, (j, n) -> {
            com.tercerimpacto.social.Archivo.expedientes(j);
            return "expedientes";
        }, 0)));
        e.getDispatcher().register(Commands.literal("aldea")
                .executes(c -> correr(c, (j, n) -> {
                    com.tercerimpacto.mundo.Obras.ver(j);
                    return "obras " + com.tercerimpacto.mundo.Obras.nivel(j) + "/5";
                }, 0))
                .then(Commands.literal("entregar").executes(c -> correr(c, (j, n) -> {
                    com.tercerimpacto.mundo.Obras.entregar(j);
                    return "obras " + com.tercerimpacto.mundo.Obras.nivel(j) + "/5";
                }, 0))));
        e.getDispatcher().register(Commands.literal("contrato")
                .executes(c -> correr(c, (j, n) -> {
                    com.tercerimpacto.social.Contratos.pedir(j);
                    return "contratos nivel " + com.tercerimpacto.social.Contratos.nivel(j);
                }, 0))
                .then(Commands.literal("abandonar").executes(c -> correr(c, (j, n) -> {
                    com.tercerimpacto.social.Contratos.abandonar(j);
                    return "contrato abandonado";
                }, 0)))
                .then(Commands.literal("registros").executes(c -> correr(c, (j, n) -> {
                    com.tercerimpacto.social.Contratos.leer(j);
                    return "registros";
                }, 0))));
    }

    private Comandos() { }
}
