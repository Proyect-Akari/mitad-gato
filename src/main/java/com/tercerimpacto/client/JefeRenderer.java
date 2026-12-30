package com.tercerimpacto.client;

import static com.tercerimpacto.client.EnemigoRenderer.aro;
import static com.tercerimpacto.client.EnemigoRenderer.c;
import static com.tercerimpacto.client.EnemigoRenderer.cola;
import static com.tercerimpacto.client.EnemigoRenderer.cubos;
import static com.tercerimpacto.client.EnemigoRenderer.grupo;
import static com.tercerimpacto.client.EnemigoRenderer.pieza;
import static com.tercerimpacto.client.EnemigoRenderer.suelta;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.enemigo.Jefe;

/** Nefilim (coloso de cuatro brazos), Behemot (bestia de cuatro patas) y Ofanim (ruedas con un ojo). */
public class JefeRenderer extends MobRenderer<Jefe, JefeRenderer.Estado, JefeRenderer.Modelo> {
    public static class Estado extends LivingEntityRenderState {
        int carga;
    }

    public static class Modelo extends EntityModel<Estado> {
        Modelo(ModelPart raiz) {
            super(raiz);
        }

        private ModelPart parte(String n) {
            return root().hasChild(n) ? root().getChild(n) : null;
        }

        @Override
        public void setupAnim(Estado e) {
            super.setupAnim(e);
            float t = e.ageInTicks, paso = e.walkAnimationPos * 0.25F, fuerza = Math.min(e.walkAnimationSpeed * 3, 1.0F);
            int ataque = e.carga / 100, reloj = e.carga % 100;
            float sube = ataque == 0 ? 0 : Math.min(1, reloj / (float) Jefe.AVISO);
            float golpe = reloj >= Jefe.AVISO ? Math.min(1, (reloj - Jefe.AVISO) / 6.0F) : 0;
            float alza = sube * (1 - golpe);
            int i = 0;
            for (String n : new String[] {"pata0", "pata1", "pata2", "pata3"}) {
                ModelPart p = parte(n);
                if (p != null) {
                    p.xRot = (float) Math.cos(paso + (i == 0 || i == 3 ? 0 : Math.PI)) * fuerza * 0.45F;
                    if (ataque == Jefe.PISOTON && i < (parte("pata2") == null ? 1 : 2)) p.xRot -= alza * 1.1F;
                }
                i++;
            }
            for (int b = 0; b < 4; b++) {
                ModelPart p = parte("brazo" + b);
                if (p == null) continue;
                float lado = b % 2 == 0 ? -1 : 1;
                p.xRot = (float) Math.sin(t * 0.04F + b) * 0.12F + (b < 2 ? (float) Math.cos(paso + b * Math.PI) * fuerza * 0.35F : -0.3F);
                p.zRot = -lado * (b < 2 ? 0.08F : 0.7F + (float) Math.sin(t * 0.05F + b) * 0.15F);
                if (ataque == Jefe.LLUVIA) {
                    p.xRot -= alza * 2.6F;
                } else if (ataque == Jefe.PISOTON) {
                    p.xRot += -alza * 2.0F + golpe * 0.5F;
                }
            }
            ModelPart cabeza = parte("cabeza");
            if (cabeza != null) {
                cabeza.yRot = (float) Math.sin(t * 0.025F) * 0.25F * (ataque == 0 ? 1 : 0);
                cabeza.xRot = ataque == Jefe.RAYO ? 0.35F * sube : (float) Math.sin(t * 0.06F) * 0.06F;
            }
            ModelPart nucleo = parte("nucleo");
            if (nucleo != null) {
                float s = 1 + (float) Math.sin(t * (ataque == 0 ? 0.12F : 0.7F)) * 0.1F + (ataque == Jefe.RAYO ? alza * 0.5F : 0);
                nucleo.xScale = nucleo.yScale = nucleo.zScale = s;
            }
            float prisa = 1 + sube * 4;
            ModelPart r1 = parte("rueda0"), r2 = parte("rueda1"), r3 = parte("rueda2"), halo = parte("halo");
            if (r1 != null) r1.zRot = t * 0.02F * prisa;
            if (r2 != null) {
                r2.yRot = -t * 0.028F * prisa;
                r2.zRot = 1.5708F;
            }
            if (r3 != null) r3.xRot = t * 0.035F * prisa;
            if (halo != null) halo.yRot = t * 0.02F;
            for (String n : new String[] {"ala_i", "ala_d"}) {
                ModelPart p = parte(n);
                if (p != null) p.yRot = (n.endsWith("i") ? 1 : -1) * ((float) Math.sin(t * 0.05F) * 0.2F - alza * 0.5F);
            }
            // Poses de los ataques nuevos, del aturdimiento y del duelo.
            float brazos = 0, apertura = 0, inclina = 0;
            if (ataque == Jefe.EMBESTIDA) {
                float carga = Math.min(1, reloj / 22.0F), corre = reloj >= 30 && reloj < 58 ? 1 : 0;
                inclina = 0.25F * carga + 0.3F * corre;
                brazos = 1.1F * carga;
            } else if (ataque == Jefe.ANDANADA) {
                float a = Math.min(1, reloj / 20.0F);
                brazos = -1.3F * a;
                apertura = 1.0F * a;
                inclina = -0.18F * a;
            } else if (ataque == Jefe.BARRIDO) {
                float a = Math.min(1, reloj / 28.0F), gira = Math.clamp((reloj - 35) / 30.0F, 0, 1);
                if (cabeza != null) cabeza.yRot = (gira * 2 - 1) * 0.9F * a;
                root().yRot += (gira * 2 - 1) * 0.3F * a;
                brazos = 0.5F * a;
                apertura = 0.6F * a;
            } else if (ataque == Jefe.GARRA) {
                float arriba = Math.min(1, reloj / 16.0F), baja = Math.clamp((reloj - 19) / 3.0F, 0, 1);
                brazos = -2.7F * arriba + 2.4F * baja;
                inclina = -0.15F * arriba + 0.55F * baja;
            } else if (ataque == 4) {
                inclina = 0.35F + (float) Math.sin(t * 0.5F) * 0.05F;
                brazos = 0.2F;
                if (cabeza != null) cabeza.xRot = 0.6F;
            } else if (ataque == 5) {
                inclina = 0.2F + (float) Math.sin(t * 1.6F) * 0.03F;
                brazos = -1.5F;
            }
            for (int b = 0; b < 2; b++) {
                ModelPart p = parte("brazo" + b);
                if (p == null) continue;
                p.xRot += brazos;
                p.zRot += (b == 0 ? 1 : -1) * apertura;
            }
            root().xRot += inclina;
            // El cuerpo se inclina sobre los pies, no sobre el cuello.
            root().z += 24 * (float) Math.sin(inclina);
            root().y += 24 * (1 - (float) Math.cos(inclina));

            ModelPart padre = root();
            for (int k = 0; padre.hasChild("cola" + k); k++) {
                padre = padre.getChild("cola" + k);
                padre.yRot = (float) Math.sin(t * 0.08F - k * 0.6F) * 0.22F;
            }
        }
    }

    private final Identifier textura;

    public JefeRenderer(EntityRendererProvider.Context contexto, String nombre) {
        super(contexto, new Modelo(contexto.bakeLayer(EnemigoRenderer.capa(nombre))), 1.0F);
        textura = TercerImpacto.id("textures/entity/" + nombre + ".png");
        var brillo = RenderTypes.eyes(TercerImpacto.id("textures/entity/" + nombre + "_brillo.png"));
        addLayer(new EyesLayer<Estado, Modelo>(this) {
            @Override
            public RenderType renderType() {
                return brillo;
            }
        });
    }

    @Override
    public Estado createRenderState() {
        return new Estado();
    }

    @Override
    public void extractRenderState(Jefe jefe, Estado estado, float parcial) {
        super.extractRenderState(jefe, estado, parcial);
        estado.carga = jefe.carga();
    }

    @Override
    public Identifier getTextureLocation(Estado estado) {
        return textura;
    }

    /** No se cae de costado al morir: se hunde. */
    @Override
    protected float getFlipDegrees() {
        return 0;
    }

    @Override
    protected boolean shouldShowName(Jefe jefe, double distancia) {
        return false;
    }

    // Y crece hacia abajo (24 = suelo), -Z es el frente. Materiales: 0 cuerpo, 1 oscuro, 2 núcleo, 3 hueso.
    public static LayerDefinition modelo(String nombre) {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition r = malla.getRoot();
        switch (nombre) {
            case "nefilim" -> nefilim(r);
            case "behemot" -> behemot(r);
            default -> ofanim(r);
        }
        return LayerDefinition.create(malla, 128, 128);
    }

    private static void nefilim(PartDefinition r) {
        // Piernas largas: cadera en y=-16, pies en y=24.
        for (int i = 0; i < 2; i++) {
            int l = i == 0 ? -1 : 1;
            CubeListBuilder b = c(cubos(), 1, -2, 0, -2, 4, 18, 4);
            c(b, 0, -3, 2, -3, 6, 12, 3);
            c(b, 3, -2.5F, 16, -3.5F, 5, 5, 5);
            c(b, 1, -1.5F, 20, -1.5F, 3, 17, 3);
            c(b, 0, -2.5F, 27, -3, 5, 11, 5);
            c(b, 3, -3, 37, -6, 6, 3, 10);
            c(b, 3, -0.5F, 15, -5, 1, 5, 2);
            pieza(r, "pata" + i, b, l * 5, -16, 0);
        }
        suelta(r, 0, 0, -18, 0, 13, 5, 7, 0, 0, 0);                 // pelvis
        for (int i = 0; i < 6; i++) suelta(r, 3, 0, -22 - i * 2.6F, 1.5F, 4.5F, 2, 4, 0, 0, 0);   // columna
        suelta(r, 1, 0, -26, 1, 5, 12, 3, 0, 0, 0);
        suelta(r, 0, 0, -38, 1, 14, 13, 6, 0.08F, 0, 0);            // caja torácica
        for (int l : new int[] {-1, 1}) {
            for (int i = 0; i < 4; i++) {
                suelta(r, 3, l * 4.5F, -43 + i * 3.4F, -3.4F, 8, 1.4F, 1.6F, 0, l * 0.25F, -l * 0.2F);
                suelta(r, 3, l * 1.4F, -41.8F + i * 3.4F, -4.4F, 1.4F, 2.2F, 1.4F, 0, 0, 0);
            }
            suelta(r, 0, l * 10, -45, 1, 9, 5, 9, 0, 0, l * 0.4F);       // hombreras
            for (int i = 0; i < 3; i++) suelta(r, 3, l * (9 + i * 3), -49 + i, 1, 1.6F, 9 - i * 2, 1.6F, 0, 0, l * (0.35F + i * 0.25F));
        }
        pieza(r, "nucleo", c(c(cubos(), 2, -3.5F, -3.5F, -2, 7, 7, 4), 3, -4.5F, -0.5F, -1, 9, 1, 2), 0, -36, -4);
        CubeListBuilder cab = c(cubos(), 3, -4, -10, -5, 8, 10, 7);
        c(cab, 1, -3, -7, -5.6F, 2, 2, 1);
        c(cab, 1, 1, -7, -5.6F, 2, 2, 1);
        c(cab, 2, -2.6F, -6.6F, -5.9F, 1, 1, 1);
        c(cab, 2, 1.6F, -6.6F, -5.9F, 1, 1, 1);
        c(cab, 1, -0.5F, -5, -5.4F, 1, 5, 1);
        c(cab, 0, -5, -12, -3, 10, 3, 7);
        PartDefinition cabeza = pieza(r, "cabeza", cab, 0, -46, -1);
        for (int l : new int[] {-1, 1}) {
            suelta(cabeza, 3, l * 5.5F, -12, 1, 1.6F, 11, 1.6F, -0.3F, 0, l * 0.55F);
            suelta(cabeza, 3, l * 9, -17, 2.5F, 1.2F, 7, 1.2F, -0.4F, 0, l * 0.1F);
        }
        aro(grupo(r, "halo", 0, -66, 0), 2, 13, 30, 2.4F, true);
        // Cuatro brazos: 0 y 1 cuelgan, 2 y 3 se abren desde la espalda.
        for (int i = 0; i < 4; i++) {
            int l = i % 2 == 0 ? -1 : 1;
            boolean alto = i >= 2;
            CubeListBuilder b = c(cubos(), 1, -1.5F, 0, -1.5F, 3, 16, 3);
            c(b, 0, -2.5F, 1, -2.5F, 5, 9, 5);
            c(b, 3, -2, 15, -2, 4, 4, 4);
            c(b, 1, -1, 18, -1, 2, 15, 2);
            c(b, 0, -2, 22, -2, 4, 10, 4);
            for (int d = -1; d <= 1; d++) c(b, 3, d * 1.8F - 0.5F, 33, -1.5F, 1, alto ? 9 : 6, 1);
            pieza(r, "brazo" + i, b, l * (alto ? 7 : 11), alto ? -40 : -44, alto ? 4 : 0);
        }
        cola(r, -20, 3, 6, 4, 6);
    }

    private static void behemot(PartDefinition r) {
        suelta(r, 0, 0, 2, -5, 16, 15, 16, -0.08F, 0, 0);            // pecho
        suelta(r, 1, 0, 5, 8, 13, 12, 12, 0.05F, 0, 0);
        suelta(r, 0, 0, 4, 16, 14, 13, 8, 0.12F, 0, 0);              // ancas
        for (int i = 0; i < 9; i++) {
            float z = -11 + i * 3.6F, h = 11 - Math.abs(i - 3) * 1.3F;
            suelta(r, 3, 0, -6 - h / 2 + i * 0.5F, z, 2, h, 2.4F, -0.55F, 0, 0);       // lomo de púas
            for (int l : new int[] {-1, 1}) suelta(r, 3, l * 5, -5 + i * 0.6F, z, 1.4F, h * 0.55F, 1.6F, -0.4F, 0, l * 0.55F);
        }
        for (int l : new int[] {-1, 1}) {
            for (int i = 0; i < 5; i++) suelta(r, 3, l * 8, 4, -10 + i * 3.4F, 1.2F, 12, 1.4F, 0.15F, 0, l * 0.12F);
            suelta(r, 0, l * 9, -4, -7, 7, 7, 11, 0, 0, l * 0.5F);
        }
        pieza(r, "nucleo", c(c(cubos(), 2, -4, -4, -2, 8, 8, 4), 3, -5, -5, 0, 10, 10, 1), 0, 8, -13);
        CubeListBuilder cab = c(cubos(), 0, -6, -6, -11, 12, 10, 11);
        c(cab, 3, -6.5F, -8, -9, 13, 3, 8);
        c(cab, 1, -5, -2, -16, 10, 5, 6);
        c(cab, 3, -5, 4, -15, 10, 2, 11);
        for (int i = 0; i < 5; i++) {
            c(cab, 3, -4.6F + i * 2.1F, 3, -15.8F, 1, 3, 1);
            c(cab, 3, -4.6F + i * 2.1F, 1.5F, -14.6F, 1, 3, 1);
        }
        for (int l : new int[] {-1, 1}) {
            c(cab, 2, l * 3 - 1.5F, -3.5F, -11.6F, 3, 2, 1);
            c(cab, 2, l * 5.6F - 0.5F, -5, -8, 1, 2, 2);
        }
        PartDefinition cabeza = pieza(r, "cabeza", cab, 0, -1, -13);
        for (int l : new int[] {-1, 1}) {
            suelta(cabeza, 3, l * 9, -8, -4, 9, 3, 3, 0, 0, -l * 0.35F);
            suelta(cabeza, 3, l * 14, -13, -6, 2.6F, 10, 2.6F, -0.35F, 0, l * 0.25F);
            suelta(cabeza, 3, l * 15, -19, -8, 1.6F, 5, 1.6F, -0.6F, 0, 0);
            suelta(cabeza, 3, l * 6, 4, -12, 1.4F, 8, 1.4F, -0.7F, 0, -l * 0.3F);
        }
        for (int i = 0; i < 4; i++) {
            int l = i % 2 == 0 ? -1 : 1;
            boolean delante = i < 2;
            CubeListBuilder b = c(cubos(), 0, -3.5F, -2, -4, 7, 10, 8);
            c(b, 1, -2.5F, 7, -2.5F, 5, 8, 5);
            c(b, 0, -3, 11, -3.5F, 6, 5, 6);
            c(b, 3, -4, 15, -6, 8, 3, 10);
            for (int d = -1; d <= 1; d++) c(b, 3, d * 2.6F - 0.5F, 16, -9, 1, 2, 3);
            c(b, 3, l * 3.5F - 0.7F, 2, 0, 2, 2, 6);
            pieza(r, "pata" + i, b, l * (delante ? 9.5F : 8), 6, delante ? -7 : 16);
        }
        cola(r, 2, 19, 7, 7, 6);
    }

    private static void ofanim(PartDefinition r) {
        // El centro queda en y=3, la mitad de la caja de 2,6 bloques.
        int cy = 3;
        pieza(r, "nucleo", c(c(c(cubos(), 3, -6, -6, -5, 12, 12, 10), 2, -4, -4, -6, 8, 8, 1), 1, -1, -3.5F, -6.6F, 2, 7, 1), 0, cy, 0);
        for (int i = 0; i < 8; i++) {
            float g = (float) (i * Math.PI / 4);
            suelta(r, 0, (float) Math.cos(g) * 8, cy + (float) Math.sin(g) * 8, -2, 3, 7, 3, 0, 0, g + 1.5708F);
        }
        float[] radios = {25, 19.5F, 14};
        int[] material = {0, 3, 0};
        for (int k = 0; k < 3; k++) {
            PartDefinition rueda = grupo(r, "rueda" + k, 0, cy, 0);
            int n = 36 - k * 6;
            float largo = (float) (2 * Math.PI * radios[k] / n) + 0.6F;
            for (int i = 0; i < n; i++) {
                float g = (float) (i * Math.PI * 2 / n), x = (float) Math.cos(g) * radios[k], y = (float) Math.sin(g) * radios[k];
                suelta(rueda, material[k], x, y, 0, 2.2F, largo, 2.2F, 0, 0, g);
                if (i % 3 == 0) {
                    suelta(rueda, 2, x, y, -1.7F, 1.6F, 1.6F, 1, 0, 0, g);       // ojos en el aro
                    suelta(rueda, 3, x * 1.11F, y * 1.11F, 0, 4, 1, 1, 0, 0, g);
                }
            }
        }
        for (int l : new int[] {-1, 1}) {
            PartDefinition ala = grupo(r, l > 0 ? "ala_i" : "ala_d", l * 8, cy, 4);
            for (int i = 0; i < 7; i++) {
                float g = -1.05F + i * 0.35F;
                for (int s = 1; s <= 3; s++) {
                    suelta(ala, s == 3 ? 0 : 3, l * (float) Math.cos(g) * s * 9, (float) Math.sin(g) * s * 9, i % 2,
                            10, 3.5F - s * 0.7F, 1, 0, 0, l * g);
                }
            }
        }
        cola(r, cy + 27, 0, 5, 2, 4);
    }
}
