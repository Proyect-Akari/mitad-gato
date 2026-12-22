package com.tercerimpacto.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import com.tercerimpacto.TercerImpacto;

/** Dibuja las orejas y la cola, y las anima. */
public class GatoLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier TEXTURA = TercerImpacto.id("textures/entity/gato.png");
    private static final int SEGMENTOS = 5;

    private final ModelPart oreja;
    private final ModelPart cola;
    private final ModelPart punta;

    public GatoLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("oreja", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -2.0F, -0.5F, 3, 2, 1)
                .texOffs(0, 4).addBox(-0.5F, -3.0F, -0.5F, 1, 1, 1), PartPose.ZERO);
        root.addOrReplaceChild("cola", CubeListBuilder.create()
                .texOffs(0, 8).addBox(-1.0F, -1.0F, 0.0F, 2, 2, 3), PartPose.ZERO);
        root.addOrReplaceChild("punta", CubeListBuilder.create()
                .texOffs(16, 8).addBox(-1.0F, -1.0F, 0.0F, 2, 2, 3), PartPose.ZERO);

        ModelPart baked = LayerDefinition.create(mesh, 32, 32).bakeRoot();
        this.oreja = baked.getChild("oreja");
        this.cola = baked.getChild("cola");
        this.punta = baked.getChild("punta");
    }

    // Las rotaciones se aplican al PoseStack (no a las piezas) para que cada jugador
    // tenga su propia animación aunque el juego dibuje más tarde.
    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light,
            AvatarRenderState state, float yRot, float xRot) {
        if (!state.getRenderDataOrDefault(GatoRenderData.ES_GATO, false) || state.isInvisible) return;

        boolean patas = state.getRenderDataOrDefault(GatoRenderData.CUATRO_PATAS, false);
        float t = state.ageInTicks;

        // Orejas: pegadas a la cabeza, con un "tic" cada tanto.
        boolean ocultas = state.getRenderDataOrDefault(GatoRenderData.OREJAS_OCULTAS, false);
        for (int lado = -1; lado <= 1 && !ocultas; lado += 2) {
            float tic = (float) Math.pow(Math.max(0, Math.sin(t * 0.07F + lado * 1.3F)), 30);
            pose.pushPose();
            this.getParentModel().head.translateAndRotate(pose);
            pose.translate(lado * 2.5F / 16F, -8.0F / 16F, -1.0F / 16F);
            pose.mulPose(Axis.ZP.rotation(lado * (0.2F + tic * 0.35F)));
            pose.mulPose(Axis.XP.rotation(state.isCrouching ? 0.8F : -tic * 0.25F)); // agachado: orejas atrás
            dibujar(this.oreja, pose, collector, light, state);
            pose.popPose();
        }

        // Cola: cadena de segmentos que ondula; más rápido al caminar.
        float andar = Math.min(state.walkAnimationSpeed, 1.0F);
        pose.pushPose();
        this.getParentModel().body.translateAndRotate(pose);
        pose.translate(0.0F, 10.5F / 16F, 2.0F / 16F);
        for (int i = 0; i < SEGMENTOS; i++) {
            float onda = (float) Math.sin(t * 0.1F - i * 0.7F) * 0.22F
                    + (float) Math.sin(state.walkAnimationPos * 0.6662F - i * 0.6F) * 0.2F * andar;
            float curva = i == 0 ? (patas ? -1.25F : -0.8F) : 0.32F;
            pose.mulPose(Axis.YP.rotation(onda));
            pose.mulPose(Axis.XP.rotation(curva));
            dibujar(i == SEGMENTOS - 1 ? this.punta : this.cola, pose, collector, light, state);
            pose.translate(0.0F, 0.0F, 2.7F / 16F);
        }
        pose.popPose();
    }

    private static void dibujar(ModelPart parte, PoseStack pose, SubmitNodeCollector collector,
            int light, AvatarRenderState state) {
        collector.submitModelPart(parte, pose, RenderTypes.entityCutoutNoCull(TEXTURA), light,
                LivingEntityRenderer.getOverlayCoords(state, 0.0F), null);
    }
}
