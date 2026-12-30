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

    public static class Estado extends HumanoidRenderState {
        int arma, accion, barrera;
        float paso, fase, marcha, despierta, mirada;
        boolean cabina, guardia;
        float carrera, guardiaK, impacto, llama, abre;
        net.minecraft.world.phys.Vec3 dueloA, dueloMedio, dueloB;
        net.minecraft.world.phys.Vec3 toma;
        net.minecraft.world.phys.Vec3 boca, fin;
    }

    /** Peso y articulaciones: zancada lenta, rebote, golpes con impulso y rodilla en tierra para disparar. */
    static class Modelo extends HumanoidModel<Estado> {
        Modelo(net.minecraft.client.model.geom.ModelPart raiz) {
            super(raiz);
        }

        /** 0 antes de a, 1 después de b, suave en el medio. */
        private static float tramo(float t, float a, float b) {
            float k = Math.clamp((t - a) / (b - a), 0, 1);
            return k * k * (3 - 2 * k);
        }

        /** Arranca rápido y frena al final: para anticipar un movimiento. */
        private static float sale(float t, float a, float b) {
            float k = 1 - Math.clamp((t - a) / (b - a), 0, 1);
            return 1 - k * k * k;
        }

        /** El golpe: llega de golpe, se pasa un poco y vuelve. */
        private static float golpeSeco(float t, float a, float b) {
            float k = Math.clamp((t - a) / (b - a), 0, 1) - 1;
            return 1 + 2.7F * k * k * k + 1.7F * k * k;
        }

        private static float mezcla(float a, float b, float k) {
            return a + (b - a) * k;
        }

        @Override
        public void setupAnim(Estado e) {
            super.setupAnim(e);
            var codoD = rightArm.getChild("bajo");
            var codoI = leftArm.getChild("bajo");
            var rodD = rightLeg.getChild("bajo");
            var rodI = leftLeg.getChild("bajo");
            float f = e.fase, m = e.marcha, s = (float) Math.sin(f), c = (float) Math.cos(f);
            float respira = (float) Math.sin(e.ageInTicks * 0.05F);

            // Zancada: la rodilla se dobla cuando la pierna avanza; el torso gira y el cuerpo rebota.
            rightLeg.xRot = c * 0.55F * m;
            leftLeg.xRot = -c * 0.55F * m;
            rightLeg.yRot = leftLeg.yRot = 0;
            rightLeg.zRot = 0.02F;
            leftLeg.zRot = -0.02F;
            rodD.xRot = Math.max(0, s) * 0.95F * m + 0.03F;
            rodI.xRot = Math.max(0, -s) * 0.95F * m + 0.03F;
            root().y += (float) Math.abs(s) * 1.4F * m - 0.5F * m;
            body.xRot = 0.07F * m;
            body.yRot = c * 0.12F * m;
            body.zRot = s * 0.035F * m;
            rightArm.xRot = -c * 0.4F * m + respira * 0.02F;
            leftArm.xRot = c * 0.4F * m + respira * 0.02F;
            rightArm.yRot = leftArm.yRot = 0;
            rightArm.zRot = 0.09F + respira * 0.015F;
            leftArm.zRot = -0.09F - respira * 0.015F;
            codoD.xRot = -0.35F - 0.2F * m;
            codoI.xRot = -0.2F - 0.25F * m * Math.max(0, -c);
            head.xRot = e.mirada * 0.6F;
            head.yRot = 0;

            // Arma al frente en guardia; "libre" deja que siga al brazo durante un golpe.
            float libre = 0, apunta = 0, t = e.paso, vuela = 0;
            if (e.accion == Unidad.TAJO) {
                float alza = sale(t, 0, 9), baja = golpeSeco(t, 10, 15), vuelve = tramo(t, 18, 26), q = 1 - vuelve;
                rightArm.xRot = mezcla(rightArm.xRot, mezcla(-2.95F * alza, 0.15F, baja), q);
                rightArm.zRot = mezcla(rightArm.zRot, mezcla(0.65F * alza, -0.6F, baja), q);
                rightArm.yRot = mezcla(0.55F * alza, -0.8F, baja) * q;
                codoD.xRot = mezcla(codoD.xRot, mezcla(-1.4F * alza, -0.05F, baja), q);
                leftArm.xRot = mezcla(leftArm.xRot, mezcla(-0.9F * alza, 0.7F, baja), q);
                codoI.xRot = mezcla(codoI.xRot, -0.8F, alza * q);
                body.yRot = mezcla(0.6F * alza, -0.65F, baja) * q;
                body.xRot = mezcla(-0.2F * alza, 0.5F, baja) * q;
                head.yRot = -body.yRot * 0.6F;
                libre = alza * q * 0.8F;
                leftLeg.xRot -= 0.75F * alza * q;
                rodI.xRot += 0.85F * alza * q;
                rightLeg.xRot += 0.45F * baja * q;
                rodD.xRot += 0.3F * alza * q;
            } else if (e.accion == Unidad.ESTOCADA) {
                float atras = sale(t, 0, 10), lanza = golpeSeco(t, 11, 16), vuelve = tramo(t, 22, 32), q = 1 - vuelve;
                rightArm.xRot = mezcla(rightArm.xRot, mezcla(0.85F * atras, -1.6F, lanza), q);
                codoD.xRot = mezcla(codoD.xRot, mezcla(-2.0F * atras, 0, lanza), q);
                leftArm.xRot = mezcla(leftArm.xRot, mezcla(-1.35F * atras, 0.8F, lanza), q);
                codoI.xRot = mezcla(codoI.xRot, -0.5F, atras * q);
                body.yRot = mezcla(0.75F * atras, -0.55F, lanza) * q;
                body.xRot = mezcla(-0.1F * atras, 0.5F, lanza) * q;
                head.yRot = -body.yRot * 0.7F;
                leftLeg.xRot -= (0.35F * atras + 0.7F * lanza) * q;
                rodI.xRot += (0.5F * atras + 0.5F * lanza) * q;
                rightLeg.xRot += 0.7F * lanza * q;
                rodD.xRot += 0.45F * atras * (1 - lanza) * q;
            } else if (e.accion == Unidad.POSITRON) {
                float baja = tramo(t, 0, 20), vuelve = tramo(t, Unidad.CARGA + Unidad.FUEGO + 2, Unidad.CARGA + Unidad.FUEGO + 20);
                float k = baja * (1 - vuelve);
                float culatazo = golpeSeco(t, Unidad.CARGA, Unidad.CARGA + 3) * (1 - tramo(t, Unidad.CARGA + 5, Unidad.CARGA + 20));
                // El temblor crece mientras carga y no para mientras el haz sale.
                float tiembla = (tramo(t, 18, Unidad.CARGA) * 0.6F + (t > Unidad.CARGA && t < Unidad.CARGA + Unidad.FUEGO ? 0.8F : 0))
                        * (float) Math.sin(e.ageInTicks * 3.1F) * 0.035F * k;
                rightLeg.xRot = mezcla(rightLeg.xRot, 0.2F, k);
                rodD.xRot = mezcla(rodD.xRot, 1.6F, k);
                leftLeg.xRot = mezcla(leftLeg.xRot, -1.45F, k);
                rodI.xRot = mezcla(rodI.xRot, 1.5F, k);
                root().z += 3.5F * culatazo;
                rightArm.xRot = mezcla(rightArm.xRot, -0.95F + e.mirada * 0.5F, k) - culatazo * 0.4F + tiembla;
                codoD.xRot = mezcla(codoD.xRot, -0.7F, k);
                leftArm.xRot = mezcla(leftArm.xRot, -1.45F + e.mirada * 0.5F, k) - culatazo * 0.3F - tiembla;
                leftArm.yRot = 0.7F * k;
                codoI.xRot = mezcla(codoI.xRot, -0.25F, k);
                body.xRot = 0.2F * k - 0.38F * culatazo + tiembla;
                body.yRot = -0.22F * k;
                head.xRot = mezcla(head.xRot, 0.22F + e.mirada, k) - 0.25F * culatazo;
                head.zRot = 0.16F * k;
                apunta = e.mirada * k;
            } else if (e.accion == Unidad.SALTO) {
                float agacha = sale(t, 0, 7), sube = golpeSeco(t, 8, 13);
                float cae = e.mirada > 0.4F ? 1 : tramo(t, 34, 42);
                vuela = sube;
                float ondea = (float) Math.sin(e.ageInTicks * 1.4F) * 0.04F;
                // Primero se encoge; después vuela acostada hacia adelante, con el arma abierta al costado.
                leftLeg.xRot = mezcla(-1.2F * agacha, -0.15F + ondea, sube);
                rodI.xRot = mezcla(1.7F * agacha, 0.95F, sube);
                rightLeg.xRot = mezcla(-0.7F * agacha, 0.4F - ondea, sube);
                rodD.xRot = mezcla(1.5F * agacha, 0.35F, sube);
                body.xRot = mezcla(0.55F * agacha, 0.1F, sube);
                head.xRot = mezcla(0.2F * agacha, -0.55F, sube);
                rightArm.xRot = mezcla(0.6F * agacha, 0.25F, sube);
                rightArm.zRot = mezcla(0.35F, 1.15F, sube);
                leftArm.xRot = mezcla(0.6F * agacha, 0.75F, sube);
                leftArm.zRot = mezcla(-0.35F, -0.45F, sube);
                codoD.xRot = -0.35F;
                codoI.xRot = mezcla(-0.9F, -0.3F, sube);
                // En la picada levanta el puño.
                rightArm.xRot = mezcla(rightArm.xRot, -2.9F, cae * sube);
                rightArm.zRot = mezcla(rightArm.zRot, 0.25F, cae * sube);
                codoD.xRot = mezcla(codoD.xRot, -1.3F, cae * sube);
                root().xRot = 0.8F * sube - 0.35F * cae * sube;
                libre = 1;
            } else if (e.accion == Unidad.REMATE) {
                float cae = golpeSeco(t, 0, 4), vuelve = tramo(t, 13, 24), q = 1 - vuelve;
                float rebote = t > 4 ? (float) Math.sin((t - 4) * 1.6F) * Math.max(0, 1 - (t - 4) / 8) : 0;
                rightArm.xRot = mezcla(rightArm.xRot, mezcla(-2.9F, -0.55F, cae), q);
                codoD.xRot = mezcla(codoD.xRot, mezcla(-1.3F, -0.05F, cae), q);
                leftArm.xRot = mezcla(leftArm.xRot, 0.9F, q);
                leftArm.zRot = mezcla(leftArm.zRot, -0.7F, q);
                leftLeg.xRot = mezcla(leftLeg.xRot, -1.45F, cae * q);
                rodI.xRot = mezcla(rodI.xRot, 1.65F, cae * q);
                rightLeg.xRot = mezcla(rightLeg.xRot, 0.35F, cae * q);
                rodD.xRot = mezcla(rodD.xRot, 1.7F, cae * q);
                body.xRot = (mezcla(-0.25F, 0.85F, cae) + rebote * 0.08F) * q;
                body.yRot = -0.35F * cae * q;
                head.xRot = -0.35F * cae * q;
                libre = q;
            }

            // Carrera: torso tirado hacia adelante, cadera que gira y brazos con el codo cerrado.
            float k2 = tramo(e.carrera, 0.05F, 0.75F) * Math.min(1, m * 1.5F);
            if (k2 > 0 && (e.accion == Unidad.NADA || (e.accion >= Unidad.PUNO_D && e.accion <= Unidad.PATADA))) {
                body.xRot += 0.6F * k2;
                body.yRot += c * 0.22F * k2;
                head.xRot -= 0.35F * k2;
                head.yRot -= c * 0.18F * k2;
                rightLeg.xRot = mezcla(rightLeg.xRot, c * 1.2F - 0.25F, k2);
                leftLeg.xRot = mezcla(leftLeg.xRot, -c * 1.2F - 0.25F, k2);
                rodD.xRot = mezcla(rodD.xRot, 0.25F + Math.max(0, s) * 1.9F, k2);
                rodI.xRot = mezcla(rodI.xRot, 0.25F + Math.max(0, -s) * 1.9F, k2);
                rightArm.xRot = mezcla(rightArm.xRot, -c * 1.35F + 0.1F, k2);
                leftArm.xRot = mezcla(leftArm.xRot, c * 1.35F + 0.1F, k2);
                rightArm.zRot = mezcla(rightArm.zRot, 0.22F, k2);
                leftArm.zRot = mezcla(leftArm.zRot, -0.22F, k2);
                codoD.xRot = mezcla(codoD.xRot, -1.55F - Math.max(0, c) * 0.4F, k2);
                codoI.xRot = mezcla(codoI.xRot, -1.55F - Math.max(0, -c) * 0.4F, k2);
                root().y -= (float) Math.abs(s) * 2.2F * k2;
            }
            if (e.accion == Unidad.PUNO_D || e.accion == Unidad.PUNO_I) {
                boolean der = e.accion == Unidad.PUNO_D;
                float atras = sale(t, 0, 4), pega = golpeSeco(t, 4, 8), vuelve = tramo(t, 9, 13), q = 1 - vuelve;
                var brazo = der ? rightArm : leftArm;
                var codo = der ? codoD : codoI;
                var otro = der ? leftArm : rightArm;
                var codoOtro = der ? codoI : codoD;
                float signo = der ? 1 : -1;
                brazo.xRot = mezcla(brazo.xRot, mezcla(0.65F * atras, -1.6F, pega), q);
                brazo.yRot = -signo * 0.2F * pega * q;
                codo.xRot = mezcla(codo.xRot, mezcla(-2.1F * atras, 0, pega), q);
                // La otra mano queda cubriendo la cara.
                otro.xRot = mezcla(otro.xRot, -0.9F, atras * q);
                codoOtro.xRot = mezcla(codoOtro.xRot, -1.8F, atras * q);
                body.yRot += signo * mezcla(0.6F * atras, -0.7F, pega) * q;
                body.xRot += 0.28F * pega * q;
                head.yRot -= body.yRot * 0.6F;
                (der ? leftLeg : rightLeg).xRot -= 0.6F * pega * q;
                (der ? rodI : rodD).xRot += 0.6F * pega * q;
                (der ? rightLeg : leftLeg).xRot += 0.35F * pega * q;
                libre = Math.max(libre, atras * q);
            } else if (e.accion == Unidad.PATADA) {
                float sube = sale(t, 0, 7), pega = golpeSeco(t, 8, 13), vuelve = tramo(t, 16, 24), q = 1 - vuelve;
                rightLeg.xRot = mezcla(rightLeg.xRot, mezcla(-1.2F * sube, -1.85F, pega), q);
                rodD.xRot = mezcla(rodD.xRot, mezcla(2.1F * sube, 0, pega), q);
                rodI.xRot += 0.35F * sube * q;
                body.xRot += mezcla(0.2F * sube, -0.45F, pega) * q;
                body.yRot += -0.35F * pega * q;
                head.xRot += 0.3F * pega * q;
                rightArm.xRot = mezcla(rightArm.xRot, 0.9F, sube * q);
                rightArm.zRot = mezcla(rightArm.zRot, 0.55F, sube * q);
                leftArm.xRot = mezcla(leftArm.xRot, -1.1F, sube * q);
                codoI.xRot = mezcla(codoI.xRot, -1.5F, sube * q);
            }
            // Guardia: sube los antebrazos en cruz y se planta; cada golpe recibido la empuja hacia atrás.
            if (e.dueloA != null) {
                float empuja = (float) Math.sin(e.ageInTicks * 1.7F) * 0.05F;
                rightArm.xRot = leftArm.xRot = -1.45F + empuja;
                codoD.xRot = codoI.xRot = -0.15F;
                body.xRot = 0.42F + empuja;
                head.xRot = -0.3F;
                leftLeg.xRot = -0.85F;
                rodI.xRot = 1.0F;
                rightLeg.xRot = 0.65F;
                rodD.xRot = 0.15F;
                libre = 1;
            } else if (e.guardiaK > 0) {
                float g = sale(e.guardiaK, 0, 1), golpe = e.impacto * e.impacto;
                rightArm.xRot = mezcla(rightArm.xRot, -1.3F + golpe * 0.45F, g);
                leftArm.xRot = mezcla(leftArm.xRot, -1.15F + golpe * 0.45F, g);
                rightArm.yRot = mezcla(rightArm.yRot, -0.85F, g);
                leftArm.yRot = mezcla(leftArm.yRot, 0.85F, g);
                rightArm.zRot = mezcla(rightArm.zRot, 0.45F, g);
                leftArm.zRot = mezcla(leftArm.zRot, -0.45F, g);
                codoD.xRot = mezcla(codoD.xRot, -1.75F, g);
                codoI.xRot = mezcla(codoI.xRot, -1.65F, g);
                head.xRot += (0.35F - golpe * 0.5F) * g;
                body.xRot += (0.28F - golpe * 0.5F) * g;
                leftLeg.xRot -= 0.55F * g;
                rodI.xRot += 0.7F * g;
                rightLeg.xRot += 0.35F * g;
                rodD.xRot += 0.45F * g;
                root().z += 4 * golpe * g;
                libre = Math.max(libre, 0.6F * g);
            }

            // Sin piloto queda encorvada; al encender se va irguiendo.
            float dormida = 1 - tramo(e.despierta, 0, 40);
            if (dormida > 0) {
                head.xRot = mezcla(head.xRot, 0.75F, dormida);
                body.xRot = mezcla(body.xRot, 0.14F, dormida);
                rightArm.xRot = mezcla(rightArm.xRot, 0.12F, dormida);
                leftArm.xRot = mezcla(leftArm.xRot, 0.12F, dormida);
                codoD.xRot = mezcla(codoD.xRot, -0.08F, dormida);
                codoI.xRot = mezcla(codoI.xRot, -0.08F, dormida);
                libre = Math.max(libre, dormida);
            }

            // El torso gira sobre la cadera (hombros y cabeza lo siguen) y la altura sale de las piernas.
            float incl = body.xRot, sen = (float) Math.sin(incl), cae = 1 - (float) Math.cos(incl);
            body.z -= 14 * sen;
            body.y += 14 * cae;
            head.z -= 14 * sen;
            head.y += 14 * cae;
            rightArm.z -= 12 * sen;
            leftArm.z -= 12 * sen;
            rightArm.y += 12 * cae;
            leftArm.y += 12 * cae;
            if (vuela < 1) {
                float pieD = 9 * (float) (Math.cos(rightLeg.xRot) + Math.cos(rightLeg.xRot + rodD.xRot));
                float pieI = 9 * (float) (Math.cos(leftLeg.xRot) + Math.cos(leftLeg.xRot + rodI.xRot));
                root().y += Math.max(0, 18 - Math.max(pieD, pieI)) * (1 - vuela);
            }
            for (String nombre : new String[] {"hoja", "lanza", "rifle"}) {
                if (!codoD.hasChild(nombre)) continue;
                var arma = codoD.getChild(nombre);
                arma.xRot = -(rightArm.xRot + codoD.xRot) * (1 - libre) + apunta + libre * 0.25F;
                arma.yRot = -rightArm.yRot * (1 - libre);
                if (!nombre.equals("rifle")) arma.visible = nombre.equals("hoja") == (e.arma == 0);
            }
            // En primera persona la cabeza y el torso no se dibujan: se ven los brazos, el arma y las piernas.
            head.visible = !e.cabina;
            body.visible = !e.cabina;
        }
    }

    private final Identifier textura;

    public UnidadRenderer(EntityRendererProvider.Context contexto, ModelLayerLocation capa, String nombre) {
        super(contexto, new Modelo(contexto.bakeLayer(capa)), 0.5F);
        textura = TercerImpacto.id("textures/entity/unidad_" + nombre + ".png");
    }

    @Override
    public Estado createRenderState() {
        return new Estado();
    }

    @Override
    public void extractRenderState(Unidad u, Estado estado, float parcial) {
        super.extractRenderState(u, estado, parcial);
        estado.arma = u.empunada();
        estado.accion = u.accion();
        estado.paso = u.pasoVista() + parcial;
        estado.fase = u.zancadaAntes + (u.zancada - u.zancadaAntes) * parcial;
        estado.guardia = u.guardia();
        estado.carrera = u.carrera();
        estado.guardiaK = u.guardiaAntes + (u.guardiaK - u.guardiaAntes) * parcial;
        estado.impacto = Math.max(0, u.impactoCliente - parcial) / 10.0F;
        float vuelo = u.pasoVista() + parcial;
        if (u.accion() == Unidad.SALTO && vuelo > 5) {
            estado.llama = Math.min(1, (vuelo - 5) / 5);
            estado.abre = Math.max(0, 1 - Math.abs(vuelo - 10) / 8);
        } else {
            estado.llama = u.accion() == Unidad.REMATE ? Math.max(0, 1 - vuelo / 8) : 0;
            estado.abre = 0;
        }
        estado.marcha = Math.min(1, u.walkAnimation.speed(parcial) * 2.2F);
        estado.despierta = u.despiertaAntes + (u.despierta - u.despiertaAntes) * parcial;
        var mc = net.minecraft.client.Minecraft.getInstance();
        estado.cabina = mc.player != null && mc.player.getVehicle() == u && mc.options.getCameraType().isFirstPerson();
        if (estado.cabina) {
            estado.bodyRot = mc.player.getViewYRot(parcial);
            estado.yRot = 0;
        }
        estado.mirada = u.getFirstPassenger() == null ? 0 : (float) Math.toRadians(u.getFirstPassenger().getViewXRot(parcial));
        boolean fuego = u.accion() == Unidad.POSITRON && u.pasoVista() > Unidad.CARGA && u.pasoVista() <= Unidad.CARGA + Unidad.FUEGO;
        boolean carga = u.accion() == Unidad.POSITRON && u.pasoVista() <= Unidad.CARGA;
        estado.boca = fuego || carga ? Unidad.boca(u.getYRot(parcial)) : null;
        estado.fin = fuego ? u.finRayo() : null;
        estado.dueloA = null;
        var rival = u.duelo() < 0 ? null : u.level().getEntity(u.rival());
        if (rival != null) {
            var yo = u.getPosition(parcial);
            estado.dueloA = net.minecraft.world.phys.Vec3.directionFromRotation(0, estado.bodyRot).scale(10).add(0, 22, 0);
            estado.dueloB = rival.getPosition(parcial).add(0, rival.getBbHeight() / 2, 0).subtract(yo);
            estado.dueloMedio = estado.dueloA.lerp(estado.dueloB, Math.clamp(u.duelo() / 100.0, 0.05, 0.95));
        }
        estado.toma = u.cable() ? net.minecraft.world.phys.Vec3.atBottomCenterOf(u.toma()).add(0, 24, 5)
                .subtract(u.getPosition(parcial)) : null;
    }

    /** El rayo sale muy lejos de la caja de la unidad: mientras dispara se dibuja siempre. */
    @Override
    public boolean shouldRender(Unidad u, net.minecraft.client.renderer.culling.Frustum vista, double x, double y, double z) {
        return u.accion() >= Unidad.SALTO || u.duelo() >= 0 || u.accion() == Unidad.POSITRON || u.cable() || super.shouldRender(u, vista, x, y, z);
    }

    @Override
    public void submit(Estado estado, com.mojang.blaze3d.vertex.PoseStack pose,
            net.minecraft.client.renderer.SubmitNodeCollector colector,
            net.minecraft.client.renderer.state.CameraRenderState camara) {
        super.submit(estado, pose, colector, camara);
        if (estado.boca != null) Positron.dibujar(estado, pose, colector);
        if (estado.dueloA != null) Positron.duelo(estado, pose, colector);
        if (estado.llama > 0) Positron.propulsor(estado, pose, colector);
        if (estado.guardiaK > 0.05F) Positron.escudo(estado, pose, colector);
        if (estado.toma != null) {
            var atras = net.minecraft.world.phys.Vec3.directionFromRotation(0, estado.bodyRot).scale(-4).add(0, 22, 0);
            Positron.cable(pose, colector, estado.toma, atras);
        }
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
    /** Miembro de arriba → su tramo de abajo (antebrazo o canilla), con la articulación a 9. */
    private static final java.util.Map<PartDefinition, PartDefinition> ABAJO = new java.util.HashMap<>();

    /** Caja suelta, con giro opcional. Color: 0 blindaje, 1 estructura, 2 detalle, 3 luz, 4 advertencia, 5 número. */
    private static void placa(PartDefinition p, int color, float x, float y, float z, float dx, float dy, float dz) {
        if (ABAJO.containsKey(p) && y + dy / 2 >= 9) {
            p = ABAJO.get(p);
            y -= 9;
        }
        p.addOrReplaceChild("p" + n++, CubeListBuilder.create().texOffs(0, color * 32).addBox(x, y, z, dx, dy, dz), PartPose.ZERO);
    }

    /** Placa en ángulo: se centra en (x, y, z) y gira sobre su centro. */
    private static void filo(PartDefinition p, int color, float x, float y, float z, float dx, float dy, float dz,
            float rx, float ry, float rz) {
        if (ABAJO.containsKey(p) && y >= 9) {
            p = ABAJO.get(p);
            y -= 9;
        }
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
        ABAJO.clear();
        for (PartDefinition m : new PartDefinition[] {brazoD, brazoI, piernaD, piernaI}) ABAJO.put(m, parte(m, "bajo", 0, 9));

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
        PartDefinition brazoD = e[2];
        // Hoja táctica.
        PartDefinition hoja = parte(ABAJO.get(brazoD), "hoja", 0, 9);
        placa(hoja, 1, -0.6F, -0.7F, -2, 1.2F, 1.4F, 5);          // mango
        placa(hoja, 2, -0.9F, -1, 3, 1.8F, 2, 1.4F);              // pomo
        placa(hoja, 1, -0.8F, -3, -3.4F, 1.6F, 6, 1.4F);          // guarda
        placa(hoja, 2, -1, -1.4F, -4, 2, 2.8F, 1);
        placa(hoja, 2, -0.3F, -1.7F, -18, 0.6F, 3.4F, 14);        // filo
        placa(hoja, 3, -0.4F, -0.35F, -15, 0.8F, 0.7F, 11);       // canal encendido
        placa(hoja, 2, -0.3F, -1.2F, -21, 0.6F, 2.4F, 3);
        placa(hoja, 2, -0.3F, -0.6F, -23.5F, 0.6F, 1.2F, 2.5F);   // punta
        // Lanza corta.
        PartDefinition lanza = parte(ABAJO.get(brazoD), "lanza", 0, 9);
        placa(lanza, 1, -0.6F, -0.6F, -3, 1.2F, 1.2F, 12);        // asta
        for (int i = 0; i < 4; i++) placa(lanza, 2, -0.75F, -0.75F, 2 + i * 1.6F, 1.5F, 1.5F, 0.5F);
        placa(lanza, 2, -1, -1, 9, 2, 2, 1.6F);                   // contera
        placa(lanza, 1, -1.1F, -1.8F, -9, 2.2F, 3.4F, 6);         // cuerpo
        placa(lanza, 1, -0.4F, 3.2F, -7, 0.8F, 0.8F, 10);         // guardamano
        placa(lanza, 1, -0.4F, 1.6F, -7, 0.8F, 1.6F, 0.8F);
        placa(lanza, 1, -0.4F, 0.6F, 2.5F, 0.8F, 3, 0.8F);
        placa(lanza, 1, -0.4F, -3.2F, -8, 0.8F, 1.4F, 5);         // asa superior
        placa(lanza, 3, -1.2F, -0.8F, -7.5F, 0.3F, 1, 2);
        placa(lanza, 2, -1.3F, -1.3F, -14, 2.6F, 2.6F, 5);        // cono
        placa(lanza, 2, -0.95F, -0.95F, -18, 1.9F, 1.9F, 4);
        placa(lanza, 3, -0.8F, -0.8F, -19, 1.6F, 1.6F, 1);
        placa(lanza, 2, -0.6F, -0.6F, -23, 1.2F, 1.2F, 4);
        placa(lanza, 2, -0.25F, -0.25F, -27, 0.5F, 0.5F, 4);      // punta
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
        // Rifle de precisión largo, apuntando al frente (-z) desde la mano.
        PartDefinition rifle = parte(ABAJO.get(brazoD), "rifle", 0, 9);
        placa(rifle, 1, -0.9F, -1.6F, -8, 1.8F, 2.6F, 11);        // cajón de mecanismos
        placa(rifle, 1, -0.7F, -1.1F, -17, 1.4F, 1.6F, 9);        // guardamanos
        for (int i = 0; i < 5; i++) placa(rifle, 0, -0.85F, -0.7F, -16 + i * 1.6F, 1.7F, 0.6F, 0.8F);  // ranuras
        placa(rifle, 1, -0.35F, -0.7F, -29, 0.7F, 0.7F, 12);      // cañón
        placa(rifle, 2, -0.7F, -1, -31.5F, 1.4F, 1.3F, 2.6F);     // freno de boca
        placa(rifle, 1, -0.25F, -2.4F, -6, 0.5F, 0.8F, 0.8F);     // soportes de la mira
        placa(rifle, 1, -0.25F, -2.4F, -1, 0.5F, 0.8F, 0.8F);
        placa(rifle, 1, -0.7F, -3.6F, -7, 1.4F, 1.3F, 8);         // mira
        placa(rifle, 2, -0.9F, -3.8F, -8.6F, 1.8F, 1.7F, 1.8F);
        placa(rifle, 3, -0.5F, -3.4F, -8.8F, 1, 0.9F, 0.3F);      // lente
        placa(rifle, 2, -0.4F, -4.3F, -3.5F, 0.8F, 0.8F, 0.8F);   // torreta
        placa(rifle, 1, -0.6F, 1, -5, 1.2F, 3.4F, 2);             // cargador
        filo(rifle, 1, 0, 2.2F, 0.5F, 0.9F, 3.4F, 1.3F, 0.3F, 0, 0);     // empuñadura
        placa(rifle, 1, -0.6F, -1.2F, 3, 1.2F, 1, 7);             // culata calada
        placa(rifle, 1, -0.6F, 1.6F, 5, 1.2F, 0.8F, 5);
        placa(rifle, 0, -0.8F, -1.6F, 9.5F, 1.6F, 4.6F, 1.2F);    // cantonera
        for (int lado : new int[] {-1, 1}) filo(rifle, 2, lado * 1.3F, 3, -15, 0.35F, 6, 0.35F, 0.25F, 0, -lado * 0.3F); // bípode
        return LayerDefinition.create(malla, 128, 192);
    }
}
