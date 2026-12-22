package com.tercerimpacto.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.cordura.Figura;

/** Silueta alta y sin rostro. */
public class FiguraRenderer extends EntityRenderer<Figura, EntityRenderState> {
    private static final Identifier TEXTURA = TercerImpacto.id("textures/entity/figura.png");
    private final ModelPart cuerpo;

    public FiguraRenderer(EntityRendererProvider.Context contexto) {
        super(contexto);
        MeshDefinition malla = new MeshDefinition();
        // Y negativa = hacia arriba, una vez invertido el modelo.
        malla.getRoot().addOrReplaceChild("cuerpo", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3, -44, -3, 6, 8, 6)
                .texOffs(0, 0).addBox(-4, -36, -2, 8, 18, 4)
                .texOffs(0, 0).addBox(-6, -36, -1, 2, 24, 2)
                .texOffs(0, 0).addBox(4, -36, -1, 2, 24, 2)
                .texOffs(0, 0).addBox(-3, -18, -1, 2, 18, 2)
                .texOffs(0, 0).addBox(1, -18, -1, 2, 18, 2), PartPose.ZERO);
        this.cuerpo = LayerDefinition.create(malla, 32, 32).bakeRoot().getChild("cuerpo");
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState estado, PoseStack pose, SubmitNodeCollector colector, CameraRenderState camara) {
        pose.pushPose();
        pose.scale(-1.0F, -1.0F, 1.0F);
        colector.submitModelPart(cuerpo, pose, RenderTypes.entityCutoutNoCull(TEXTURA), estado.lightCoords,
                OverlayTexture.NO_OVERLAY, null);
        pose.popPose();
        super.submit(estado, pose, colector, camara);
    }
}
