package com.tercerimpacto.client;

import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.common.NeoForge;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.Datos;
import com.tercerimpacto.Ropa;
import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.dialogo.AbrirDialogoPayload;
import com.tercerimpacto.gato.AccionPayload;

@Mod(value = TercerImpacto.MOD_ID, dist = Dist.CLIENT)
public class TercerImpactoClient {
    private static final ClientAsset.Texture AKARI = new ClientAsset.ResourceTexture(TercerImpacto.id("entity/akari"));
    private static final ClientAsset.Texture AKARI_FINA = new ClientAsset.ResourceTexture(TercerImpacto.id("entity/akari_slim"));
    private static final KeyMapping.Category CATEGORIA = new KeyMapping.Category(TercerImpacto.id("principal"));
    private static final KeyMapping TRANSFORMAR = new KeyMapping(
            "key.tercerimpacto.transformar", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORIA);
    private static final KeyMapping DIARIO = new KeyMapping(
            "key.tercerimpacto.diario", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORIA);
    private static final KeyMapping PATAS = new KeyMapping(
            "key.tercerimpacto.cuatro_patas", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORIA);

    static final KeyMapping ARMA = new KeyMapping(
            "key.tercerimpacto.unidad_arma", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORIA);
    static final KeyMapping ESCUDO = new KeyMapping(
            "key.tercerimpacto.unidad_escudo", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORIA);

    static final KeyMapping CAMBIAR = new KeyMapping(
            "key.tercerimpacto.unidad_cambiar", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORIA);

    public TercerImpactoClient(IEventBus modBus) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(CabinaHud::sacudir);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(CabinaHud::ocultar);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(CabinaHud::volver);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(CabinaHud::clic);
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterGuiLayersEvent e) ->
                e.registerAboveAll(TercerImpacto.id("cabina"), CabinaHud::dibujar));
        modBus.addListener(TercerImpactoClient::teclas);
        modBus.addListener(TercerImpactoClient::capas);
        modBus.addListener(TercerImpactoClient::estados);
        modBus.addListener(TercerImpactoClient::renderizadores);
        modBus.addListener(Sentidos::registrarHud);
        modBus.addListener(DiarioHud::registrar);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(TercerImpactoClient::menu);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(TercerImpactoClient::abrirMenu);
        modBus.addListener((RegisterClientPayloadHandlersEvent e) -> e.register(com.tercerimpacto.social.MensajesPayload.TYPE,
                (paquete, contexto) -> MensajesScreen.recibir(paquete)));
        modBus.addListener((RegisterClientPayloadHandlersEvent e) -> e.register(com.tercerimpacto.npc.TruequePayload.TYPE,
                (paquete, contexto) -> Minecraft.getInstance().setScreen(new TruequeScreen(paquete))));
        modBus.addListener((RegisterClientPayloadHandlersEvent e) -> e.register(com.tercerimpacto.progreso.DiarioPayload.TYPE,
                (paquete, contexto) -> DiarioHud.lineas = paquete.lineas()));
        modBus.addListener((RegisterClientPayloadHandlersEvent e) -> e.register(
                com.tercerimpacto.celular.AbrirCelularPayload.TYPE,
                (paquete, contexto) -> net.minecraft.client.Minecraft.getInstance().setScreen(new CelularScreen(paquete))));
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) -> {
            e.registerLayerDefinition(VehiculoRenderer.COCHE, VehiculoRenderer::coche);
            e.registerLayerDefinition(VehiculoRenderer.AVION, VehiculoRenderer::avion);
            e.registerLayerDefinition(UnidadRenderer.EGIDA, UnidadRenderer::egida);
            e.registerLayerDefinition(UnidadRenderer.CENTINELA, UnidadRenderer::centinela);
            for (String n : JEFES) e.registerLayerDefinition(EnemigoRenderer.capa(n), () -> JefeRenderer.modelo(n));
            for (String n : ENEMIGOS) e.registerLayerDefinition(EnemigoRenderer.capa(n), () -> EnemigoRenderer.modelo(n));
        });
        modBus.addListener((RegisterClientPayloadHandlersEvent e) -> e.register(AbrirDialogoPayload.TYPE,
                (paquete, contexto) -> Minecraft.getInstance().setScreen(new DialogoScreen(paquete))));
        modBus.addListener((RegisterClientPayloadHandlersEvent e) -> e.register(
                com.tercerimpacto.progreso.TerminalPayload.TYPE, (paquete, contexto) -> TerminalScreen.recibir(paquete)));
        NeoForge.EVENT_BUS.addListener(Efectos::camara);
        NeoForge.EVENT_BUS.addListener(Efectos::niebla);
        NeoForge.EVENT_BUS.addListener(Efectos::mano);
        NeoForge.EVENT_BUS.addListener(Alucinaciones::tick);
        NeoForge.EVENT_BUS.addListener(Ambiente::tick);
        NeoForge.EVENT_BUS.addListener(TercerImpactoClient::tick);
    }

    private static void teclas(RegisterKeyMappingsEvent evento) {
        evento.registerCategory(CATEGORIA);
        evento.register(TRANSFORMAR);
        evento.register(PATAS);
        evento.register(DIARIO);
        evento.register(ARMA);
        evento.register(ESCUDO);
        evento.register(CAMBIAR);
    }

    private static void tick(ClientTickEvent.Post evento) {
        boolean enJuego = Minecraft.getInstance().player != null;
        if (enJuego && System.getenv("TI_PRUEBA") != null) PruebaCliente.tick();
        while (TRANSFORMAR.consumeClick()) {
            if (enJuego) ClientPacketDistributor.sendToServer(new AccionPayload(AccionPayload.TRANSFORMAR));
        }
        CabinaHud.camara();
        while (ARMA.consumeClick()) {
            if (enJuego) ClientPacketDistributor.sendToServer(new com.tercerimpacto.progreso.OrdenTerminalPayload("unidad", "atacar", 0));
        }
        while (CAMBIAR.consumeClick()) {
            if (enJuego) ClientPacketDistributor.sendToServer(new com.tercerimpacto.progreso.OrdenTerminalPayload("unidad", "cambiar", 0));
        }
        while (ESCUDO.consumeClick()) {
            if (enJuego) ClientPacketDistributor.sendToServer(new com.tercerimpacto.progreso.OrdenTerminalPayload("unidad", "barrera", 0));
        }
        while (DIARIO.consumeClick()) DiarioHud.abierta = !DiarioHud.abierta;
        while (PATAS.consumeClick()) {
            if (enJuego) ClientPacketDistributor.sendToServer(new AccionPayload(AccionPayload.CUATRO_PATAS));
        }
    }

    private static final String[] JEFES = {"nefilim", "behemot", "ofanim"};

    private static final String[] ENEMIGOS = {"errante", "rastrero", "serafin", "octaedro", "orbe", "zancudo", "latigo", "dron"};

    @SuppressWarnings("unchecked")
    private static void renderizadores(EntityRenderersEvent.RegisterRenderers evento) {
        for (int i = 0; i < ENEMIGOS.length; i++) {
            String n = ENEMIGOS[i];
            var tipo = (net.minecraft.world.entity.EntityType<com.tercerimpacto.enemigo.Enemigo>)
                    com.tercerimpacto.enemigo.Enemigos.TODOS.get(i).get();
            evento.registerEntityRenderer(tipo, c -> new EnemigoRenderer<>(c, n));
        }
        evento.registerEntityRenderer(com.tercerimpacto.enemigo.Enemigos.NEFILIM.get(), c -> new JefeRenderer(c, "nefilim"));
        evento.registerEntityRenderer(com.tercerimpacto.enemigo.Enemigos.BEHEMOT.get(), c -> new JefeRenderer(c, "behemot"));
        evento.registerEntityRenderer(com.tercerimpacto.enemigo.Enemigos.OFANIM.get(), c -> new JefeRenderer(c, "ofanim"));
        evento.registerEntityRenderer(Contenido.FIGURA.get(), FiguraRenderer::new);
        evento.registerEntityRenderer(Contenido.EGIDA.get(), c -> new UnidadRenderer(c, UnidadRenderer.EGIDA, "egida"));
        evento.registerEntityRenderer(Contenido.CENTINELA.get(),
                c -> new UnidadRenderer(c, UnidadRenderer.CENTINELA, "centinela"));
        evento.registerEntityRenderer(com.tercerimpacto.mueble.Muebles.ASIENTO.get(),
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        evento.registerEntityRenderer(Contenido.HABITANTE.get(), HabitanteRenderer::new);
        evento.registerEntityRenderer(Contenido.TODOTERRENO.get(),
                c -> new VehiculoRenderer<>(c, VehiculoRenderer.COCHE, "todoterreno"));
        evento.registerEntityRenderer(Contenido.VTOL.get(), c -> new VehiculoRenderer<>(c, VehiculoRenderer.AVION, "vtol"));
        Contenido.PERSONAJES.forEach((rol, t) -> evento.registerEntityRenderer(t.get(),
                contexto -> new PersonajeRenderer(contexto, rol != com.tercerimpacto.npc.Rol.GUARDIA)));
    }

    private static void capas(EntityRenderersEvent.AddLayers evento) {
        for (PlayerModelType tipo : evento.getSkins()) {
            AvatarRenderer<AbstractClientPlayer> renderer = evento.getPlayerRenderer(tipo);
            if (renderer != null) renderer.addLayer(new GatoLayer(renderer));
        }
    }

    private static void estados(RegisterRenderStateModifiersEvent evento) {
        evento.registerEntityModifier(
                new TypeToken<LivingEntityRenderer<? extends LivingEntity, LivingEntityRenderState, ?>>() {},
                (entidad, estado) -> {
                    boolean gato = entidad instanceof Player && entidad.getData(Datos.ES_GATO);
                    estado.setRenderData(GatoRenderData.ES_GATO, gato);
                    estado.setRenderData(GatoRenderData.CUATRO_PATAS, gato && entidad.getData(Datos.CUATRO_PATAS));
                    estado.setRenderData(GatoRenderData.OREJAS_OCULTAS,
                            entidad.getItemBySlot(EquipmentSlot.HEAD).is(Ropa.GORRA.get())
                                    || entidad.getItemBySlot(EquipmentSlot.HEAD).is(Ropa.VISOR.get()));
                    float fuma = 0.0F;
                    if (entidad.isUsingItem() && entidad.getUseItem().is(Contenido.CIGARRILLO.get())) {
                        fuma = entidad.getTicksUsingItem() + 1.0F;
                    }
                    estado.setRenderData(GatoRenderData.FUMANDO, fuma);
                    if (gato && estado instanceof AvatarRenderState avatar) {
                        avatar.skin = PlayerSkin.insecure(avatar.skin.model() == PlayerModelType.SLIM ? AKARI_FINA : AKARI, avatar.skin.cape(), avatar.skin.elytra(), avatar.skin.model());
                    }
                });
    }

    /** El menú propio reemplaza al de siempre (la prueba automática necesita el original). */
    private static void abrirMenu(net.neoforged.neoforge.client.event.ScreenEvent.Opening e) {
        if (!MenuScreen.clasico && System.getenv("TI_PRUEBA") == null
                && e.getNewScreen() instanceof net.minecraft.client.gui.screens.TitleScreen) {
            e.setNewScreen(new MenuScreen());
        }
    }

    /** Sello del mod sobre el menú principal. */
    private static void menu(net.neoforged.neoforge.client.event.ScreenEvent.Render.Post e) {
        if (!(e.getScreen() instanceof net.minecraft.client.gui.screens.TitleScreen)) return;
        var g = e.getGuiGraphics();
        var letra = net.minecraft.client.Minecraft.getInstance().font;
        g.fill(0, 0, e.getScreen().width, 3, 0xFF8A1020);
        g.drawString(letra, "TERCER IMPACTO", 6, 8, 0xFFFF4040);
        g.drawString(letra, "14 años después", 6, 19, Paleta.AMBAR);
    }
}
