package com.tercerimpacto.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.enemigo.Enemigo;

/**
 * Dibuja a todos los enemigos. Las piezas se animan según su nombre (giro, anillo,
 * pata, brazo, ala, latigo, nucleo) y el Campo A.T. es un hexágono frente a la cámara.
 */
public class EnemigoRenderer<T extends Enemigo> extends MobRenderer<T, EnemigoRenderer.Estado, EnemigoRenderer.Modelo> {
    private static final Identifier CAMPO = TercerImpacto.id("textures/entity/campo_at.png");

    public static class Estado extends LivingEntityRenderState {
        int golpe, carga;
    }

    private static final String[] PIEZAS = {"giro_a", "giro_b", "anillo", "pata_i", "pata_d", "brazo_i", "brazo_d",
            "ala_i", "ala_d", "latigo_i", "latigo_d", "nucleo"};

    public static class Modelo extends EntityModel<Estado> {
        Modelo(ModelPart raiz) {
            super(raiz);
        }

        @Override
        public void setupAnim(Estado e) {
            super.setupAnim(e);
            float t = e.ageInTicks;
            float paso = e.walkAnimationPos * 0.6662F, fuerza = Math.min(e.walkAnimationSpeed, 1.0F);
            if (root().hasChild("halo")) {
                ModelPart h = root().getChild("halo");
                h.yRot = t * 0.03F;
                h.y += (float) Math.sin(t * 0.07F) * 1.5F;
            }
            if (root().hasChild("giro_c")) {
                ModelPart g = root().getChild("giro_c");
                g.xRot = t * 0.045F;
                g.zRot = t * 0.02F;
            }
            for (int lado : new int[] {-1, 1}) {
                String suf = lado < 0 ? "_d" : "_i";
                if (root().hasChild("costillas" + suf)) {
                    root().getChild("costillas" + suf).yRot = lado * (float) Math.max(0, Math.sin(t * 0.08F)) * (0.2F + Math.min(e.carga, 1) * 0.5F);
                }
                if (root().hasChild("ala2" + suf)) root().getChild("ala2" + suf).zRot = lado * (float) Math.sin(t * 0.35F - 1.2F) * 0.4F;
            }
            ModelPart padre = root();
            for (int i = 0; padre.hasChild("cola" + i); i++) {
                padre = padre.getChild("cola" + i);
                padre.yRot = (float) Math.sin(t * 0.14F - i * 0.7F) * 0.28F;
            }
            for (String n : PIEZAS) {
                if (!root().hasChild(n)) continue;
                ModelPart p = root().getChild(n);
                switch (n) {
                    case "giro_a" -> p.yRot = t * (0.04F + e.carga * 0.002F);
                    case "giro_b" -> p.yRot = -t * (0.07F + e.carga * 0.003F);
                    case "anillo" -> p.yRot = t * (0.15F + Math.min(e.carga, 1) * 0.4F);
                    case "pata_i" -> p.xRot = (float) Math.cos(paso) * fuerza * 0.9F;
                    case "pata_d" -> p.xRot = (float) Math.cos(paso + Math.PI) * fuerza * 0.9F;
                    case "brazo_i" -> p.xRot = (float) Math.cos(paso + Math.PI) * fuerza * 0.7F - e.carga * 0.05F;
                    case "brazo_d" -> p.xRot = (float) Math.cos(paso) * fuerza * 0.7F - e.carga * 0.05F;
                    case "ala_i" -> p.zRot = (float) Math.sin(t * 0.35F) * 0.55F;
                    case "ala_d" -> p.zRot = -(float) Math.sin(t * 0.35F) * 0.55F;
                    case "latigo_i", "latigo_d" -> {
                        float lado = n.endsWith("i") ? 1 : -1;
                        p.zRot = lado * (0.25F + (float) Math.sin(t * 0.12F + lado) * 0.15F + e.carga * 0.06F);
                        p.xRot = -e.carga * 0.05F;
                    }
                    case "nucleo" -> {
                        float s = 1 + (float) Math.sin(t * (0.15F + Math.min(e.carga, 1) * 0.5F)) * 0.12F;
                        p.xScale = s;
                        p.yScale = s;
                        p.zScale = s;
                    }
                    default -> { }
                }
            }
        }
    }

    private final Identifier textura;
    private final ModelPart escudo;

    public EnemigoRenderer(EntityRendererProvider.Context contexto, String nombre) {
        super(contexto, new Modelo(contexto.bakeLayer(capa(nombre))), 0.6F);
        this.textura = TercerImpacto.id("textures/entity/" + nombre + ".png");
        var brillo = RenderTypes.eyes(TercerImpacto.id("textures/entity/" + nombre + "_brillo.png"));
        addLayer(new net.minecraft.client.renderer.entity.layers.EyesLayer<Estado, Modelo>(this) {
            @Override
            public net.minecraft.client.renderer.rendertype.RenderType renderType() {
                return brillo;
            }
        });
        MeshDefinition malla = new MeshDefinition();
        malla.getRoot().addOrReplaceChild("escudo", CubeListBuilder.create().texOffs(0, 0).addBox(-16, -16, 0, 32, 32, 0),
                PartPose.ZERO);
        this.escudo = LayerDefinition.create(malla, 64, 32).bakeRoot().getChild("escudo");
    }

    public static ModelLayerLocation capa(String nombre) {
        return new ModelLayerLocation(TercerImpacto.id(nombre), "main");
    }

    @Override
    public Estado createRenderState() {
        return new Estado();
    }

    @Override
    public void extractRenderState(T entidad, Estado estado, float parcial) {
        super.extractRenderState(entidad, estado, parcial);
        estado.golpe = entidad.golpe();
        estado.carga = entidad.carga();
    }

    @Override
    public void submit(Estado estado, PoseStack pose, SubmitNodeCollector colector, CameraRenderState camara) {
        super.submit(estado, pose, colector, camara);
        if (estado.golpe <= 0) return;
        float tam = Math.max(estado.boundingBoxWidth, estado.boundingBoxHeight * 0.7F) * 0.7F + 0.3F;
        float pulso = tam * (1 + estado.golpe * 0.015F);
        pose.pushPose();
        pose.translate(0, estado.boundingBoxHeight / 2, 0);
        pose.mulPose(camara.orientation);
        pose.translate(0, 0, estado.boundingBoxWidth / 2 + 0.4F);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.scale(pulso, pulso, pulso);
        colector.submitModelPart(escudo, pose, RenderTypes.entityTranslucent(CAMPO), 0xF000F0, OverlayTexture.NO_OVERLAY, null);
        pose.popPose();
    }

    @Override
    public Identifier getTextureLocation(Estado estado) {
        return textura;
    }

    @Override
    protected boolean shouldShowName(T entidad, double distancia) {
        return false;
    }

    // ===== Modelos. Y crece hacia abajo (24 = suelo), -Z es el frente. =====
    // Materiales: 0 cuerpo, 1 oscuro, 2 núcleo, 3 hueso o cristal claro.

    private static int n;

    private static CubeListBuilder cubos() {
        return CubeListBuilder.create();
    }

    private static CubeListBuilder c(CubeListBuilder b, int m, float x, float y, float z, float dx, float dy, float dz) {
        return b.texOffs(m % 2 * 64, m / 2 * 64).addBox(x, y, z, dx, dy, dz);
    }

    private static PartDefinition pieza(PartDefinition r, String nombre, CubeListBuilder b, float x, float y, float z) {
        return r.addOrReplaceChild(nombre, b, PartPose.offset(x, y, z));
    }

    private static void suelta(PartDefinition r, int m, float x, float y, float z, float dx, float dy, float dz,
            float rx, float ry, float rz) {
        r.addOrReplaceChild("c" + n++, c(cubos(), m, -dx / 2, -dy / 2, -dz / 2, dx, dy, dz),
                PartPose.offsetAndRotation(x, y, z, rx, ry, rz));
    }

    public static LayerDefinition modelo(String nombre) {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition r = malla.getRoot();
        switch (nombre) {
            case "errante" -> {
                suelta(r, 0, 0, 5, 0, 7, 13, 4, 0.12F, 0, 0);
                suelta(r, 0, 0, -5, -1, 6, 7, 6, 0.2F, 0.3F, 0.15F);
                pieza(r, "nucleo", c(cubos(), 2, -2, -2, -1, 4, 4, 2), 0, 3, -3);
                pieza(r, "brazo_i", c(cubos(), 0, 0, -1, -1, 2, 15, 2), 3.5F, 0, 0);
                pieza(r, "brazo_d", c(c(cubos(), 0, -3, -1, -1.5F, 3, 9, 3), 3, -3, 8, -1, 2, 10, 2), -3.5F, 0, 0);
                pieza(r, "pata_i", c(cubos(), 1, -1.5F, 0, -1.5F, 3, 13, 3), 2, 11, 0);
                pieza(r, "pata_d", c(cubos(), 1, -1.5F, 0, -1.5F, 3, 13, 3), -2, 11, 0);
                suelta(r, 3, 4, -1, 1, 2, 6, 2, 0, 0, 0.7F);
                suelta(r, 3, -2, 2, 3, 2, 7, 2, -0.8F, 0, -0.4F);
                suelta(r, 3, 1, -9, 0, 1, 4, 1, 0, 0, 0.3F);
            }
            case "rastrero" -> {
                suelta(r, 1, 0, 19, 0, 8, 5, 12, 0, 0, 0);
                suelta(r, 1, 0, 19, -8, 6, 4, 5, 0.2F, 0, 0);
                pieza(r, "nucleo", c(cubos(), 2, -1.5F, -1.5F, -1.5F, 3, 3, 3), 0, 16, 1);
                for (int i = -1; i <= 1; i++) suelta(r, 3, i * 2, 15, 3 + i * 2, 1, 5, 1, -0.6F, 0, i * 0.4F);
                pieza(r, "brazo_i", c(cubos(), 0, 0, 0, -1, 7, 2, 2), 3, 18, -4);
                pieza(r, "brazo_d", c(cubos(), 0, -7, 0, -1, 7, 2, 2), -3, 18, -4);
                pieza(r, "pata_i", c(c(cubos(), 0, 0, 0, -1, 7, 2, 2), 0, 5, 2, -1, 2, 4, 2), 3, 18, 3);
                pieza(r, "pata_d", c(c(cubos(), 0, -7, 0, -1, 7, 2, 2), 0, -7, 2, -1, 2, 4, 2), -3, 18, 3);
            }
            case "serafin" -> {
                suelta(r, 0, 0, 18, 0, 5, 5, 11, 0.1F, 0, 0);
                suelta(r, 3, 0, 17, -7, 4, 3, 4, 0.3F, 0, 0);
                pieza(r, "nucleo", c(cubos(), 2, -1.5F, -1.5F, -1.5F, 3, 3, 3), 0, 20, -2);
                pieza(r, "ala_i", c(c(cubos(), 3, 0, 0, -3, 14, 1, 6), 0, 12, 0, -1, 10, 1, 3), 2, 16, 0);
                pieza(r, "ala_d", c(c(cubos(), 3, -14, 0, -3, 14, 1, 6), 0, -22, 0, -1, 10, 1, 3), -2, 16, 0);
                suelta(r, 1, 0, 18, 9, 2, 2, 10, -0.15F, 0, 0);
            }
            case "octaedro" -> {
                pieza(r, "nucleo", c(cubos(), 2, -5, -5, -5, 10, 10, 10), 0, 5, 0);
                PartDefinition a = pieza(r, "giro_a", cubos(), 0, 5, 0);
                for (int i = 0; i < 4; i++) {
                    float g = (float) (i * Math.PI / 2);
                    float x = (float) Math.cos(g) * 13, z = (float) Math.sin(g) * 13;
                    suelta(a, 3, x, -7, z, 5, 14, 5, z * 0.04F, 0, -x * 0.04F);
                    suelta(a, 0, x, 7, z, 5, 14, 5, -z * 0.04F, 0, x * 0.04F);
                }
                PartDefinition b = pieza(r, "giro_b", cubos(), 0, 5, 0);
                suelta(b, 3, 0, -17, 0, 8, 8, 8, 0.785F, 0, 0.615F);
                suelta(b, 0, 0, 17, 0, 8, 8, 8, 0.785F, 0, 0.615F);
                for (int i = 0; i < 6; i++) {
                    float g = (float) (i * Math.PI / 3);
                    suelta(b, 1, (float) Math.cos(g) * 19, 0, (float) Math.sin(g) * 19, 2, 6, 2, 0, -g, 0);
                }
            }
            case "orbe" -> {
                pieza(r, "nucleo", c(cubos(), 2, -6, -6, -6, 12, 12, 12), 0, 2, 0);
                suelta(r, 1, 0, 2, 0, 16, 16, 16, 0.785F, 0.785F, 0);
                PartDefinition a = pieza(r, "giro_a", cubos(), 0, 2, 0);
                PartDefinition b = pieza(r, "giro_b", cubos(), 0, 2, 0);
                for (int i = 0; i < 12; i++) {
                    float g = (float) (i * Math.PI / 6);
                    suelta(a, 0, (float) Math.cos(g) * 19, 0, (float) Math.sin(g) * 19, 3, 6, 10, 0, -g, 0);
                    if (i % 2 == 0) suelta(b, 3, (float) Math.cos(g) * 14, -14, (float) Math.sin(g) * 14, 3, 12, 3, 0, -g, 0.6F);
                    if (i % 2 == 1) suelta(b, 3, (float) Math.cos(g) * 14, 14, (float) Math.sin(g) * 14, 3, 12, 3, 0, -g, -0.6F);
                }
            }
            case "zancudo" -> {
                suelta(r, 0, 0, -20, 0, 14, 14, 9, 0.15F, 0, 0);
                suelta(r, 1, 0, -10, 0, 7, 10, 6, 0, 0, 0);
                suelta(r, 0, 0, -3, 0, 11, 6, 7, 0, 0, 0);
                pieza(r, "nucleo", c(cubos(), 2, -3, -3, -2, 6, 6, 4), 0, -18, -6);
                // Máscara ósea ahorquillada, baja sobre el pecho.
                suelta(r, 3, 0, -29, -7, 9, 7, 3, 0.2F, 0, 0);
                suelta(r, 3, -3, -34, -6, 2, 6, 2, 0, 0, -0.4F);
                suelta(r, 3, 3, -34, -6, 2, 6, 2, 0, 0, 0.4F);
                suelta(r, 1, -2, -30, -9, 2, 2, 1, 0, 0, 0);
                suelta(r, 1, 2, -30, -9, 2, 2, 1, 0, 0, 0);
                for (int lado : new int[] {-1, 1}) {
                    suelta(r, 3, lado * 10, -27, 0, 8, 5, 10, 0, 0, lado * 0.35F);
                    pieza(r, lado > 0 ? "brazo_i" : "brazo_d",
                            c(c(c(cubos(), 0, -2, 0, -2, 4, 16, 4), 1, -3, 15, -3, 6, 14, 6), 3, -1, 29, -1, 2, 8, 2),
                            lado * 10, -24, 0);
                    pieza(r, lado > 0 ? "pata_i" : "pata_d",
                            c(c(c(cubos(), 0, -2.5F, 0, -2.5F, 5, 12, 5), 1, -2, 12, -1, 4, 12, 4), 3, -3, 21, -5, 6, 3, 8),
                            lado * 4, 0, 0);
                }
            }
            case "latigo" -> {
                suelta(r, 0, 0, -4, 0, 10, 12, 7, 0.3F, 0, 0);
                suelta(r, 3, 0, -13, -3, 14, 7, 6, 0.4F, 0, 0);
                for (int i = 0; i < 5; i++) suelta(r, i % 2, 0, 4 + i * 5, i * 1.5F, 7 - i, 5, 5 - i * 0.7F, 0.25F, 0, 0);
                pieza(r, "nucleo", c(cubos(), 2, -2.5F, -2.5F, -2, 5, 5, 4), 0, 0, -5);
                suelta(r, 2, -4, -13, -6, 2, 2, 1, 0, 0, 0);
                suelta(r, 2, 4, -13, -6, 2, 2, 1, 0, 0, 0);
                for (int lado : new int[] {-1, 1}) {
                    CubeListBuilder b = cubos();
                    for (int i = 0; i < 6; i++) c(b, i < 2 ? 0 : 2, lado > 0 ? i * 4 : -4 - i * 4, i * i * 0.6F, -1, 4, 2, 2);
                    pieza(r, lado > 0 ? "latigo_i" : "latigo_d", b, lado * 6, -6, -2);
                }
            }
            default -> { // dron
                PartDefinition a = pieza(r, "anillo", cubos(), 0, 20, 0);
                for (int i = 0; i < 10; i++) {
                    float g = (float) (i * Math.PI / 5);
                    suelta(a, i % 5 == 0 ? 2 : 1, (float) Math.cos(g) * 7, 0, (float) Math.sin(g) * 7, 2, 2, 5, 0, -g, 0);
                }
                pieza(r, "nucleo", c(cubos(), 2, -1.5F, -1.5F, -1.5F, 3, 3, 3), 0, 20, 0);
            }
        }
        detalles(nombre, r);
        return LayerDefinition.create(malla, 128, 128);
    }

    private static PartDefinition grupo(PartDefinition r, String nombre, float x, float y, float z) {
        return pieza(r, nombre, cubos(), x, y, z);
    }

    /** Aro de fragmentos, con huecos para que se vea roto. */
    private static void aro(PartDefinition p, int m, float radio, int piezas, float largo, boolean roto) {
        for (int i = 0; i < piezas; i++) {
            if (roto && i % 5 == 3) continue;
            float g = (float) (i * Math.PI * 2 / piezas);
            suelta(p, m, (float) Math.cos(g) * radio, 0, (float) Math.sin(g) * radio, 1, 1, largo, 0, -g, 0);
        }
    }

    /** Cadena de segmentos que ondula. */
    private static void cola(PartDefinition r, float y, float z, int tramos, int grueso, float largo) {
        PartDefinition p = r;
        for (int i = 0; i < tramos; i++) {
            float g = Math.max(1, grueso - i * 0.8F);
            CubeListBuilder b = c(cubos(), i % 2, -g / 2, -g / 2, 0, g, g, largo);
            c(b, 3, -0.5F, -g / 2 - 2, 1, 1, 2, 1);
            p = pieza(p, "cola" + i, b, 0, i == 0 ? y : 0, i == 0 ? z : largo);
        }
    }

    private static void detalles(String nombre, PartDefinition r) {
        switch (nombre) {
            case "errante" -> {
                for (int i = 0; i < 6; i++) suelta(r, 3, 0, -1 + i * 2.2F, 2.8F, 2.5F - i * 0.2F, 1.2F, 2, -0.5F, 0, 0);
                for (int lado : new int[] {-1, 1}) {
                    PartDefinition g = grupo(r, lado > 0 ? "costillas_i" : "costillas_d", lado * 3.6F, 3, -2);
                    for (int i = 0; i < 3; i++) suelta(g, 3, -lado * 1.6F, -2.5F + i * 2.4F, -1.3F, 4, 0.8F, 0.8F, 0, 0, -lado * 0.25F);
                    suelta(r, 3, lado * 1.5F, -5.5F, -4.6F, 1.8F, 0.8F, 0.6F, 0, 0, lado * 0.35F);
                    suelta(r, 2, lado * 1.5F, -4.8F, -4.5F, 1, 0.6F, 0.4F, 0, 0, lado * 0.35F);
                }
                suelta(r, 3, 0, -3.2F, -4, 4, 3, 1, 0.3F, 0, 0);
                aro(grupo(r, "halo", 0, -13, 0), 2, 6, 16, 1.8F, true);
            }
            case "rastrero" -> {
                cola(r, 19, 6, 5, 4, 4);
                for (int lado : new int[] {-1, 1}) {
                    suelta(r, 3, lado * 2.5F, 20.5F, -11.5F, 1, 1, 4, 0.2F, lado * 0.35F, 0);
                    suelta(r, 3, lado * 1.2F, 21.5F, -11, 0.6F, 2, 0.6F, -0.3F, 0, 0);
                    for (int i = 0; i < 3; i++) suelta(r, 2, lado * (1 + i * 0.7F), 18 - i * 0.6F, -10.6F + i, 0.8F, 0.8F, 0.6F, 0, 0, 0);
                    for (int i = 0; i < 4; i++) suelta(r, 0, lado * 3, 16.2F, -4 + i * 3, 3.5F, 1, 3.4F, 0.15F, 0, lado * 0.45F);
                    suelta(r, 3, lado * 9.5F, 16.5F, 3, 1, 4, 1, 0, 0, lado * 0.5F);
                    suelta(r, 3, lado * 9.5F, 16.5F, -4, 1, 4, 1, 0, 0, lado * 0.5F);
                }
            }
            case "serafin" -> {
                for (int lado : new int[] {-1, 1}) {
                    PartDefinition a = grupo(r, lado > 0 ? "ala2_i" : "ala2_d", lado * 2, 19, 3);
                    for (int i = 0; i < 4; i++) suelta(a, i % 2 == 0 ? 3 : 0, lado * (3.5F + i * 2.6F), i * 0.5F, 2 + i, 3, 0.6F, 6 - i, 0, -lado * 0.4F, 0);
                    suelta(r, 2, lado * 1.4F, 16.6F, -9.2F, 0.8F, 0.8F, 0.6F, 0, 0, 0);
                    suelta(r, 3, lado * 2.4F, 14.8F, -6, 0.8F, 4, 0.8F, -0.7F, 0, lado * 0.4F);
                }
                cola(r, 18, 6, 6, 2, 3);
                aro(grupo(r, "halo", 0, 11, -5), 2, 4.5F, 14, 1.4F, false);
            }
            case "octaedro" -> {
                PartDefinition c3 = grupo(r, "giro_c", 0, 5, 0);
                aro(c3, 3, 10, 24, 2, false);
                for (int i = 0; i < 8; i++) {
                    float g = (float) (i * Math.PI / 4);
                    suelta(c3, 2, (float) Math.cos(g) * 10, 0, (float) Math.sin(g) * 10, 1.6F, 3, 1.6F, 0, -g, 0.785F);
                }
                for (int x : new int[] {-6, 6}) {
                    for (int z : new int[] {-6, 6}) suelta(r, 1, x, 5, z, 1, 14, 1, 0, 0, 0);
                    for (int y : new int[] {-2, 12}) {
                        suelta(r, 1, x, y, 0, 1, 1, 12, 0, 0, 0);
                        suelta(r, 1, 0, y, x, 12, 1, 1, 0, 0, 0);
                    }
                }
            }
            case "orbe" -> {
                PartDefinition c3 = grupo(r, "giro_c", 0, 2, 0);
                aro(c3, 3, 13, 28, 2.4F, true);
                for (int i = 0; i < 8; i++) {
                    float g = (float) (i * Math.PI / 4);
                    suelta(r, 3, (float) Math.cos(g) * 7, 2 + (float) Math.sin(g) * 7, -8.6F, 1.4F, 4, 1, 0, 0, g + 1.57F);
                }
                suelta(r, 2, 0, 2, -9.4F, 5, 5, 1.4F, 0, 0, 0.785F);
                suelta(r, 1, 0, 2, -10.4F, 1.2F, 4, 0.8F, 0, 0, 0);
                for (int i = 0; i < 6; i++) suelta(r, i % 2, (i - 2.5F) * 3, 17 + (i % 3) * 3, (i % 2) * 3 - 1.5F, 0.8F, 8 + i % 3 * 3, 0.8F, 0, 0, (i - 2.5F) * 0.06F);
            }
            case "zancudo" -> {
                for (int lado : new int[] {-1, 1}) {
                    PartDefinition g = grupo(r, lado > 0 ? "costillas_i" : "costillas_d", lado * 7, -18, -4);
                    for (int i = 0; i < 4; i++) {
                        suelta(g, 3, -lado * 2.5F, -6 + i * 3.6F, -2.2F, 6, 1.2F, 1.2F, 0, -lado * 0.25F, -lado * 0.22F);
                        suelta(g, 3, -lado * 5.2F, -5.4F + i * 3.6F, -3.4F, 1.2F, 2.4F, 1.2F, 0.4F, 0, 0);
                    }
                    for (int i = 0; i < 3; i++) suelta(r, 3, lado * (9 + i * 2.6F), -31 + i * 1.6F, 0, 1.4F, 6 - i, 1.4F, 0, 0, lado * (0.5F + i * 0.2F));
                    suelta(r, 3, lado * 5, -26.5F, -5, 9, 1.4F, 1.6F, 0, 0, lado * 0.25F);
                }
                for (int i = 0; i < 8; i++) suelta(r, 3, 0, -26 + i * 3.4F, 5.2F, 3, 1.8F, 2.4F, -0.6F, 0, 0);
                aro(grupo(r, "halo", 0, -40, -3), 2, 9, 22, 2.2F, true);
                cola(r, 0, 3, 5, 3, 5);
            }
            case "latigo" -> {
                for (int i = 0; i < 4; i++) suelta(r, i % 2, 0, -12 + i * 4.6F, 3.5F + i, 13 - i * 2, 3, 2.5F, 0.55F, 0, 0);
                for (int lado : new int[] {-1, 1}) {
                    PartDefinition g = grupo(r, lado > 0 ? "costillas_i" : "costillas_d", lado * 5.2F, -3, -3);
                    for (int i = 0; i < 3; i++) suelta(g, 3, -lado * 2, -3 + i * 3, -1.6F, 4.5F, 0.9F, 0.9F, 0, 0, -lado * 0.3F);
                    suelta(r, 3, lado * 7.5F, -18, -3, 1.2F, 7, 1.2F, 0, 0, lado * 0.55F);
                    suelta(r, 3, lado * 2, -9, -7, 1, 4, 1, -0.35F, 0, -lado * 0.3F);
                    for (int i = 0; i < 4; i++) suelta(r, 1, lado * 4, 8 + i * 4, i * 1.4F, 5 - i * 0.6F, 0.7F, 0.7F, 0, 0, lado * 0.6F);
                }
                cola(r, 22, 6, 6, 3, 3.5F);
            }
            default -> {
                PartDefinition c3 = grupo(r, "giro_c", 0, 20, 0);
                aro(c3, 3, 5, 14, 1.4F, true);
                suelta(r, 3, 0, 20, -2.2F, 2.2F, 2.2F, 0.8F, 0, 0, 0.785F);
                for (int lado : new int[] {-1, 1}) {
                    suelta(r, 1, lado * 2, 16.5F, 0, 0.5F, 5, 0.5F, 0, 0, lado * 0.35F);
                    suelta(r, 2, lado * 2.9F, 14, 0, 0.9F, 0.9F, 0.9F, 0, 0, 0);
                    suelta(r, 0, lado * 4.5F, 21, 0, 3, 0.7F, 2, 0, 0, lado * 0.25F);
                }
                suelta(r, 1, 0, 23, 0, 1.4F, 3, 1.4F, 0, 0, 0);
            }
        }
    }
}
