package com.tercerimpacto.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.npc.Habitante;

public class HabitanteRenderer extends HumanoidMobRenderer<Habitante, HabitanteRenderer.Estado, HumanoidModel<HabitanteRenderer.Estado>> {
    public static class Estado extends HumanoidRenderState {
        Identifier textura;
    }

    public HabitanteRenderer(EntityRendererProvider.Context contexto) {
        super(contexto, new HumanoidModel<>(contexto.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public Estado createRenderState() {
        return new Estado();
    }

    @Override
    public void extractRenderState(Habitante npc, Estado estado, float parcial) {
        super.extractRenderState(npc, estado, parcial);
        estado.textura = TercerImpacto.id("textures/entity/habitante/" + npc.oficio().id + ".png");
    }

    @Override
    public Identifier getTextureLocation(Estado estado) {
        return estado.textura;
    }
}
