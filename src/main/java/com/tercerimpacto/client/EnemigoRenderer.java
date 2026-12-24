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
        return LayerDefinition.create(malla, 128, 128);
    }
}
