package com.tercerimpacto.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.npc.Personaje;

/** Las skins se pueden reemplazar con un paquete de recursos. */
public class PersonajeRenderer extends HumanoidMobRenderer<Personaje, PersonajeRenderer.Estado, HumanoidModel<PersonajeRenderer.Estado>> {
    public static class Estado extends HumanoidRenderState {
        Identifier textura;
    }

    public PersonajeRenderer(EntityRendererProvider.Context contexto, boolean brazosFinos) {
        super(contexto, new HumanoidModel<>(contexto.bakeLayer(
                brazosFinos ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public Estado createRenderState() {
        return new Estado();
    }

    @Override
    public void extractRenderState(Personaje npc, Estado estado, float parcial) {
        super.extractRenderState(npc, estado, parcial);
        estado.textura = TercerImpacto.id("textures/entity/npc/" + npc.rol().id + ".png");
    }

    @Override
    public Identifier getTextureLocation(Estado estado) {
        return estado.textura;
    }
}
