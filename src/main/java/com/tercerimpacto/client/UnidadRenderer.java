package com.tercerimpacto.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.vehiculo.Unidad;

/** Diseños propios: la Égida, ancha y con disco de escudo; el Centinela, encapuchado y con cañón. */
public class UnidadRenderer extends HumanoidMobRenderer<Unidad, UnidadRenderer.Estado, HumanoidModel<UnidadRenderer.Estado>> {
    public static final ModelLayerLocation EGIDA = new ModelLayerLocation(TercerImpacto.id("egida"), "main");
    public static final ModelLayerLocation CENTINELA = new ModelLayerLocation(TercerImpacto.id("centinela"), "main");

    public static class Estado extends HumanoidRenderState { }

    private final Identifier textura;

    public UnidadRenderer(EntityRendererProvider.Context contexto, ModelLayerLocation capa, String nombre) {
        super(contexto, new HumanoidModel<>(contexto.bakeLayer(capa)), 0.5F);
        textura = TercerImpacto.id("textures/entity/unidad_" + nombre + ".png");
    }

    @Override
    public Estado createRenderState() {
        return new Estado();
    }

    @Override
    public Identifier getTextureLocation(Estado estado) {
        return textura;
    }

    @Override
    protected boolean shouldShowName(Unidad entidad, double distancia) {
        return false;
    }

    private static int n;

    /** Placa extra. Color: 0 blindaje, 1 oscuro, 2 detalle, 3 luz. */
    private static void placa(PartDefinition p, int color, float x, float y, float z, float dx, float dy, float dz) {
        p.addOrReplaceChild("p" + n++, CubeListBuilder.create().texOffs(64, color * 32).addBox(x, y, z, dx, dy, dz), PartPose.ZERO);
    }

    public static LayerDefinition egida() {
        MeshDefinition malla = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition r = malla.getRoot(), cabeza = r.getChild("head"), torso = r.getChild("body"),
                brazoD = r.getChild("right_arm"), brazoI = r.getChild("left_arm");
        placa(cabeza, 2, -1, -10.5F, -4.5F, 2, 3, 9);          // cresta baja
        placa(cabeza, 1, -4.5F, -2.5F, -4.8F, 9, 2.5F, 2);     // mandíbula
        placa(cabeza, 0, -5, -6, -2, 1, 4, 4);
        placa(cabeza, 0, 4, -6, -2, 1, 4, 4);
        placa(torso, 0, -5, 0.5F, -3, 10, 4.5F, 1.5F);         // peto
        placa(torso, 2, -3, 1.5F, -3.5F, 6, 1, 1);
        placa(torso, 3, -1, 3, -3.6F, 2, 1.5F, 1);
        placa(torso, 1, -3, 7, -2.5F, 6, 3, 0.5F);
        placa(torso, 2, -4.5F, 10, -2.5F, 9, 2, 5);            // cinturón
        for (int i = 0; i < 3; i++) placa(torso, 1, -3.5F, 1 + i * 2.5F, 2, 7, 1, 2.5F);   // radiadores
        for (PartDefinition b : new PartDefinition[] {brazoD, brazoI}) {
            float s = b == brazoD ? -4.5F : -1.5F;
            placa(b, 0, s, -3.5F, -3, 6, 4, 6);                // hombrera cuadrada
            placa(b, 2, s, 0.5F, -3, 6, 1, 6);
            placa(b, 1, s + 1, 7, -2.5F, 4, 4, 5);             // antebrazo
        }
        placa(brazoI, 2, 3, 3, -4, 1, 9, 8);                   // disco de escudo
        placa(brazoI, 3, 3.6F, 6, -1.5F, 1, 3, 3);
        for (String lado : new String[] {"right_leg", "left_leg"}) {
            PartDefinition p = r.getChild(lado);
            placa(p, 2, -2, 4.5F, -3, 4, 2.5F, 1.5F);          // rodillera
            placa(p, 0, -2.5F, 9, -3.5F, 5, 3, 6);             // bota
            placa(p, 1, -2.3F, 0, -2.3F, 4.6F, 2, 4.6F);
        }
        return LayerDefinition.create(malla, 128, 128);
    }

    public static LayerDefinition centinela() {
        MeshDefinition malla = HumanoidModel.createMesh(new CubeDeformation(-0.25F), 0.0F);
        PartDefinition r = malla.getRoot(), cabeza = r.getChild("head"), torso = r.getChild("body"),
                brazoD = r.getChild("right_arm"), brazoI = r.getChild("left_arm");
        placa(cabeza, 2, -4.5F, -9, -4.5F, 9, 1.5F, 9);        // capucha
        placa(cabeza, 2, -4.8F, -9, -3, 1, 8, 7.5F);
        placa(cabeza, 2, 3.8F, -9, -3, 1, 8, 7.5F);
        placa(cabeza, 1, -1.5F, -6, -5, 3, 3, 1.5F);           // lente saliente
        placa(cabeza, 1, 4.5F, -13, 1, 0.5F, 6, 0.5F);         // antena
        placa(torso, 2, -4.5F, 0, -2.8F, 3, 8, 1);             // correajes
        placa(torso, 2, 1.5F, 0, -2.8F, 3, 8, 1);
        placa(torso, 3, -0.5F, 2, -2.6F, 1, 4, 0.8F);
        placa(torso, 1, -3.5F, 1, 2, 7, 8, 3);                 // mochila
        placa(torso, 0, -2.5F, 2, 5, 5, 5, 0.5F);
        placa(torso, 0, -5, 10, -2.5F, 10, 1.5F, 5);
        placa(brazoD, 2, -3.8F, -2.5F, -2.5F, 5, 3, 5);
        placa(brazoI, 2, -1.2F, -2.5F, -2.5F, 5, 3, 5);
        placa(brazoD, 1, -2.5F, 6, -2.5F, 3, 6, 5);            // cañón largo
        placa(brazoD, 1, -2, 12, -1.5F, 2, 10, 2);
        placa(brazoD, 3, -2.2F, 20, -1.7F, 2.4F, 1, 2.4F);
        placa(brazoD, 0, -3.5F, 7, -1.5F, 1, 5, 3);
        for (String lado : new String[] {"right_leg", "left_leg"}) {
            PartDefinition p = r.getChild(lado);
            placa(p, 2, -2.3F, 0, -2.5F, 4.6F, 5, 1);
            placa(p, 1, -1.5F, 5, -2.8F, 3, 2, 1);
            placa(p, 0, -2.2F, 10, -3.5F, 4.4F, 2, 5.5F);
        }
        return LayerDefinition.create(malla, 128, 128);
    }
}
