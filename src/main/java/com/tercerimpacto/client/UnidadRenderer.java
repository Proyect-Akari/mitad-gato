package com.tercerimpacto.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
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

    /** Caja suelta, con giro opcional. Color: 0 blindaje, 1 estructura, 2 detalle, 3 luz, 4 advertencia, 5 número. */
    private static void placa(PartDefinition p, int color, float x, float y, float z, float dx, float dy, float dz) {
        p.addOrReplaceChild("p" + n++, CubeListBuilder.create().texOffs(0, color * 32).addBox(x, y, z, dx, dy, dz), PartPose.ZERO);
    }

    /** Placa en ángulo: se centra en (x, y, z) y gira sobre su centro. */
    private static void filo(PartDefinition p, int color, float x, float y, float z, float dx, float dy, float dz,
            float rx, float ry, float rz) {
        p.addOrReplaceChild("f" + n++, CubeListBuilder.create().texOffs(0, color * 32)
                .addBox(-dx / 2, -dy / 2, -dz / 2, dx, dy, dz), PartPose.offsetAndRotation(x, y, z, rx, ry, rz));
    }

    private static PartDefinition parte(PartDefinition raiz, String nombre, float x, float y) {
        return raiz.addOrReplaceChild(nombre, CubeListBuilder.create(), PartPose.offset(x, y, 0));
    }

    /**
     * Esqueleto común, alto y fino: 38 de alto en vez de 32. Los pies quedan en y=24; las caderas suben a 5 y
     * los hombros a -7.
     */
    private static PartDefinition[] esqueleto(MeshDefinition malla) {
        PartDefinition r = malla.getRoot();
        PartDefinition cabeza = parte(r, "head", 0, -9);
        parte(cabeza, "hat", 0, 0);
        PartDefinition torso = parte(r, "body", 0, -9);
        PartDefinition brazoD = parte(r, "right_arm", -5, -7), brazoI = parte(r, "left_arm", 5, -7);
        PartDefinition piernaD = parte(r, "right_leg", -2.2F, 5), piernaI = parte(r, "left_leg", 2.2F, 5);

        placa(torso, 1, -1, -1, -1, 2, 2, 2);                    // cuello
        placa(torso, 0, -4.5F, 0.5F, -2.5F, 9, 4.5F, 5);         // caja torácica
        placa(torso, 1, -2, 5, -1.5F, 4, 6, 3);                  // cintura
        placa(torso, 0, -3.5F, 11, -2, 7, 3, 4);                 // pelvis
        for (int i = 0; i < 3; i++) placa(torso, 1, -2.5F, 5.5F + i * 1.8F, -1.9F, 5, 1, 0.5F);
        for (int lado : new int[] {-1, 1}) {
            filo(torso, 0, lado * 2.3F, 2, -3, 4.8F, 2, 1, 0, 0, -lado * 0.35F);   // pectorales en V
            filo(torso, 2, lado * 2.2F, 4, -2.9F, 4, 0.6F, 0.8F, 0, 0, -lado * 0.35F);
            filo(torso, 0, lado * 3.4F, 13, -0.5F, 2, 5, 3.5F, 0, 0, -lado * 0.3F); // faldones
        }

        for (PartDefinition b : new PartDefinition[] {brazoD, brazoI}) {
            float s = b == brazoD ? -1 : 1;
            placa(b, 1, -1, -0.5F, -1, 2, 10, 2);                // brazo
            placa(b, 1, -0.8F, 9, -0.8F, 1.6F, 8, 1.6F);         // antebrazo
            filo(b, 0, s * 0.6F, -0.3F, 0, 4.5F, 3, 4.5F, 0, 0, s * 0.3F);       // hombrera inclinada
            filo(b, 2, s * 1.4F, 1.4F, 0, 3.5F, 0.8F, 4.8F, 0, 0, s * 0.3F);
            placa(b, 0, -1.4F, 4, -1.4F, 2.8F, 3.5F, 2.8F);
            placa(b, 0, -1.5F, 10, -1.6F, 3, 5.5F, 3.2F);        // guarda
            filo(b, 2, 0, 10, 1.8F, 1, 4, 1, 0.5F, 0, 0);        // codo en punta
            placa(b, 1, -1.2F, 17, -1.2F, 2.4F, 2.5F, 2.4F);     // mano
        }

        for (PartDefinition q : new PartDefinition[] {piernaD, piernaI}) {
            placa(q, 1, -1.2F, 0, -1.2F, 2.4F, 9, 2.4F);         // muslo
            placa(q, 0, -1.7F, 1, -1.8F, 3.4F, 6, 2);
            filo(q, 2, 0, 9, -2, 2.6F, 3, 1.2F, -0.3F, 0, 0);    // rodillera
            placa(q, 0, -1.5F, 10, -1.5F, 3, 6, 3);              // canilla que se abre abajo
            placa(q, 0, -1.9F, 13, -1.8F, 3.8F, 4, 3.8F);
            placa(q, 1, -1, 17, -1, 2, 1, 2);
            placa(q, 0, -1.8F, 17.5F, -3.2F, 3.6F, 1.5F, 5);     // pie
        }
        placa(torso, 4, -3.6F, 10.6F, -2.1F, 7.2F, 0.9F, 4.2F);          // cinturón de advertencia
        for (PartDefinition b : new PartDefinition[] {brazoD, brazoI}) {
            placa(b, 5, b == brazoD ? -2.3F : 1.3F, 4.3F, -2, 1, 3, 4);  // número, al costado del brazo
        }
        for (PartDefinition q : new PartDefinition[] {piernaD, piernaI}) placa(q, 4, -2, 13.5F, -1.9F, 4, 0.8F, 4);
        // Relieve: capas de blindaje en ángulo.
        for (int lado : new int[] {-1, 1}) {
            filo(torso, 0, lado * 3.9F, 3.5F, 0, 1.4F, 4, 4.4F, 0, 0, lado * 0.25F);      // costillar
            filo(torso, 2, lado * 2, -0.2F, -2, 3.2F, 0.8F, 2, 0.25F, 0, lado * 0.3F);    // cuello de la coraza
            filo(torso, 0, lado * 1.8F, 1.5F, 2.8F, 3, 5, 1, 0, lado * 0.3F, 0);          // omóplatos
            filo(torso, 0, lado * 1.7F, 12.8F, -2.3F, 2.6F, 4, 0.8F, -0.15F, 0, -lado * 0.25F);
        }
        filo(torso, 2, 0, 5.8F, -2.2F, 2.2F, 2.2F, 0.6F, 0, 0, 0.785F);
        for (PartDefinition b : new PartDefinition[] {brazoD, brazoI}) {
            float s = b == brazoD ? -1 : 1;
            filo(b, 0, s * 1.6F, -2, 0, 3.6F, 1.2F, 3.6F, 0, 0, s * 0.55F);               // segunda capa del hombro
            filo(b, 2, 0, 13, -1.9F, 1.2F, 5, 0.8F, -0.12F, 0, 0);
            filo(b, 0, s * 1.3F, 9.6F, 0.8F, 0.8F, 3, 1.6F, 0.6F, 0, s * 0.3F);
        }
        for (PartDefinition q : new PartDefinition[] {piernaD, piernaI}) {
            float s = q == piernaD ? -1 : 1;
            filo(q, 0, s * 1.9F, 3, 0, 1, 6, 2.6F, 0, 0, -s * 0.12F);                     // placa del muslo
            filo(q, 2, 0, 4, -2, 1, 4, 0.6F, 0, 0, 0);
            filo(q, 0, 0, 11.5F, 2, 2, 5, 1.4F, 0.25F, 0, 0);                             // gemelo
            filo(q, 0, s * 1.9F, 14.5F, 0.3F, 0.8F, 4.5F, 2.5F, 0, 0, s * 0.2F);
            filo(q, 1, 0, 17.6F, 2.2F, 1.4F, 2.6F, 1.4F, -0.5F, 0, 0);                    // talón
            filo(q, 2, 0, 18, -3.3F, 2.6F, 1, 1.6F, 0.35F, 0, 0);
        }
        return new PartDefinition[] {cabeza, torso, brazoD, brazoI, piernaD, piernaI};
    }

    public static LayerDefinition egida() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition[] e = esqueleto(malla);
        PartDefinition cabeza = e[0], torso = e[1], brazoI = e[3];
        placa(cabeza, 0, -2.5F, -5.5F, -2.5F, 5, 4.5F, 5);       // casco
        filo(cabeza, 0, 0, -1.2F, -2.6F, 3, 2, 2.5F, 0.35F, 0, 0);       // mentón
        placa(cabeza, 3, -2.2F, -3.8F, -2.8F, 4.4F, 0.8F, 0.4F);         // visor
        filo(cabeza, 2, 0, -6, 0, 1, 1.5F, 6, 0.2F, 0, 0);               // cresta baja
        for (int lado : new int[] {-1, 1}) {
            filo(cabeza, 2, lado * 2.9F, -4.5F, 1.5F, 0.8F, 2, 5, 0.35F, lado * 0.25F, 0);   // aletas hacia atrás
            filo(torso, 2, lado * 2.5F, 1, 3.8F, 1, 7, 2, 0.5F, 0, lado * 0.35F);             // radiadores
        }
        placa(torso, 3, -0.8F, 2.6F, -3.2F, 1.6F, 1.6F, 0.8F);
        placa(brazoI, 2, 2, 7, -3, 0.8F, 9, 6);                  // escudo
        filo(brazoI, 2, 2.4F, 7, 0, 0.8F, 4.2F, 4.2F, 0.785F, 0, 0);
        filo(brazoI, 2, 2.4F, 16, 0, 0.8F, 4.2F, 4.2F, 0.785F, 0, 0);
        placa(brazoI, 3, 2.9F, 10, -1, 0.3F, 3, 2);
        return LayerDefinition.create(malla, 128, 192);
    }

    public static LayerDefinition centinela() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition[] e = esqueleto(malla);
        PartDefinition cabeza = e[0], torso = e[1], brazoD = e[2];
        placa(cabeza, 0, -2, -5, -2.5F, 4, 4, 4.5F);             // cabeza chica
        filo(cabeza, 2, 0, -5.8F, -0.8F, 5.4F, 1, 6, -0.2F, 0, 0);       // capucha
        for (int lado : new int[] {-1, 1}) filo(cabeza, 2, lado * 2.6F, -3.3F, 0.2F, 0.8F, 5, 4.5F, 0, 0, -lado * 0.15F);
        placa(cabeza, 1, -1.3F, -4.3F, -3.4F, 2.6F, 2.6F, 1.2F);         // lente
        placa(cabeza, 3, -0.6F, -3.6F, -3.7F, 1.2F, 1.2F, 0.4F);
        filo(cabeza, 1, 2.8F, -8, 1.5F, 0.4F, 7, 0.4F, -0.2F, 0, 0.15F);  // antena
        placa(torso, 1, -2.5F, 1, 2.5F, 5, 7, 2.5F);             // mochila
        filo(torso, 0, 0, 3, 5.4F, 4, 4, 0.5F, 0, 0, 0.785F);    // disco de sensores
        filo(torso, 2, 0, 14, 3, 5, 9, 0.6F, 0.35F, 0, 0);       // faldón trasero
        placa(brazoD, 1, -3, 9, -2, 2, 7, 3);                    // cañón largo
        placa(brazoD, 1, -2.6F, 16, -1.2F, 1.2F, 11, 1.2F);
        placa(brazoD, 2, -3.2F, 10, -1.5F, 0.6F, 5, 2);
        placa(brazoD, 3, -2.8F, 26.5F, -1.4F, 1.6F, 0.8F, 1.6F);
        return LayerDefinition.create(malla, 128, 192);
    }
}
