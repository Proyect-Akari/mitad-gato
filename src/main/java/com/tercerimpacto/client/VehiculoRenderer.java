package com.tercerimpacto.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.vehiculo.Vtol;

/** Modelos del 4x4 y del VTOL. Cada material es un cuadrante de la textura. */
public class VehiculoRenderer<T extends Mob> extends MobRenderer<T, VehiculoRenderer.Estado, VehiculoRenderer.Modelo> {
    public static final ModelLayerLocation COCHE = new ModelLayerLocation(TercerImpacto.id("todoterreno"), "main");
    public static final ModelLayerLocation AVION = new ModelLayerLocation(TercerImpacto.id("vtol"), "main");

    public static class Estado extends LivingEntityRenderState {
        boolean rampa;
    }

    public static class Modelo extends EntityModel<Estado> {
        Modelo(ModelPart raiz) {
            super(raiz);
        }

        @Override
        public void setupAnim(Estado estado) {
            super.setupAnim(estado);
            if (root().hasChild("rampa")) root().getChild("rampa").xRot = estado.rampa ? -0.45F : 1.5F;
        }
    }

    private final Identifier textura;

    public VehiculoRenderer(EntityRendererProvider.Context contexto, ModelLayerLocation capa, String nombre) {
        super(contexto, new Modelo(contexto.bakeLayer(capa)), 1.5F);
        this.textura = TercerImpacto.id("textures/entity/" + nombre + ".png");
    }

    @Override
    public Estado createRenderState() {
        return new Estado();
    }

    @Override
    public void extractRenderState(T entidad, Estado estado, float parcial) {
        super.extractRenderState(entidad, estado, parcial);
        estado.rampa = entidad instanceof Vtol v && v.rampaAbierta();
    }

    @Override
    public Identifier getTextureLocation(Estado estado) {
        return textura;
    }

    @Override
    protected boolean shouldShowName(T entidad, double distancia) {
        return false;
    }

    // En los modelos, y crece hacia abajo (24 es el suelo) y -z es el frente.
    private static int n;

    private static void caja(PartDefinition p, int material, float x, float y, float z, float dx, float dy, float dz) {
        p.addOrReplaceChild("c" + n++, CubeListBuilder.create()
                .texOffs(material % 2 * 128, material / 2 * 128).addBox(x, y, z, dx, dy, dz), PartPose.ZERO);
    }

    /** 0 chasis, 1 goma y metal oscuro, 2 cristal, 3 detalles. */
    public static LayerDefinition coche() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition r = malla.getRoot();
        caja(r, 0, -14, 10, -22, 28, 7, 44);       // carrocería elevada
        caja(r, 0, -13, 6, -22, 26, 4, 12);        // capó
        caja(r, 0, -13, -6, -8, 26, 2, 28);        // techo
        for (int x : new int[] {-13, 11}) {
            caja(r, 0, x, -4, -8, 2, 14, 2);
            caja(r, 0, x, -4, 6, 2, 14, 2);
            caja(r, 0, x, -4, 18, 2, 14, 2);
            caja(r, 0, x, 4, -6, 2, 6, 24);
            caja(r, 2, x, -4, -6, 2, 8, 12);
            caja(r, 2, x, -4, 8, 2, 8, 10);
        }
        caja(r, 2, -11, -4, -9, 22, 10, 1);        // parabrisas grueso
        caja(r, 0, -11, -4, 19, 22, 14, 1);
        caja(r, 1, 11, -10, -11, 3, 16, 3);        // toma de aire
        caja(r, 1, -16, 12, -25, 32, 4, 3);        // defensa frontal
        caja(r, 1, -10, 8, -24, 2, 8, 2);
        caja(r, 1, 8, 8, -24, 2, 8, 2);
        caja(r, 3, -12, 8, -23, 4, 3, 1);          // faros
        caja(r, 3, 8, 8, -23, 4, 3, 1);
        caja(r, 3, -8, -8, -6, 16, 2, 3);
        for (int x : new int[] {-17, 11}) {
            for (int z : new int[] {-19, 9}) {
                caja(r, 1, x, 12, z, 6, 12, 12);
                caja(r, 0, x + (x < 0 ? -1 : 6), 16, z + 4, 1, 4, 4);
            }
        }
        return LayerDefinition.create(malla, 256, 256);
    }

    public static LayerDefinition avion() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition r = malla.getRoot();
        caja(r, 0, -12, 0, -28, 24, 18, 48);       // fuselaje
        caja(r, 0, -8, 4, -40, 16, 12, 12);        // morro
        caja(r, 2, -9, 1, -34, 18, 6, 8);          // cabina
        caja(r, 3, -13, 9, -28, 26, 3, 48);        // franja azul
        caja(r, 0, -48, 0, -8, 96, 3, 14);         // alas
        for (int x : new int[] {-52, 40}) {
            caja(r, 1, x, -6, -12, 12, 12, 22);    // turbinas
            caja(r, 3, x + 1, 6, -9, 10, 3, 16);
        }
        caja(r, 0, -4, 2, 20, 8, 8, 22);           // cola
        caja(r, 3, -1, -14, 34, 2, 18, 9);
        caja(r, 0, -16, 3, 36, 32, 2, 7);
        for (int x : new int[] {-10, 8}) {
            caja(r, 1, x, 18, -18, 2, 6, 2);
            caja(r, 1, x, 18, 8, 2, 6, 2);
        }
        r.addOrReplaceChild("rampa", CubeListBuilder.create().texOffs(128, 0).addBox(-9, 0, 0, 18, 2, 16),
                PartPose.offset(0, 16, 20));
        return LayerDefinition.create(malla, 256, 256);
    }
}
