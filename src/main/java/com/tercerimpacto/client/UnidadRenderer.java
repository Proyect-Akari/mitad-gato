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
        float carrera;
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
            float libre = 0, apunta = 0, t = e.paso;
            if (e.accion == Unidad.TAJO) {
                float alza = tramo(t, 0, 10), baja = tramo(t, 10, 14), vuelve = tramo(t, 18, 26);
                float x = mezcla(mezcla(-2.9F * alza, -0.1F, baja), rightArm.xRot, vuelve);
                rightArm.xRot = x;
                rightArm.zRot = mezcla(mezcla(0.6F * alza, -0.5F, baja), 0.09F, vuelve);
                rightArm.yRot = mezcla(mezcla(0.5F * alza, -0.7F, baja), 0, vuelve);
                codoD.xRot = mezcla(mezcla(-1.2F * alza, -0.1F, baja), -0.35F, vuelve);
                body.yRot = mezcla(mezcla(0.5F * alza, -0.55F, baja), 0, vuelve);
                body.xRot = mezcla(mezcla(-0.12F * alza, 0.3F, baja), 0, vuelve);
                libre = alza * (1 - vuelve) * 0.8F;
                leftLeg.xRot -= 0.4F * baja * (1 - vuelve);
                rodI.xRot += 0.4F * baja * (1 - vuelve);
            } else if (e.accion == Unidad.ESTOCADA) {
                float atras = tramo(t, 0, 11), lanza = tramo(t, 11, 15), vuelve = tramo(t, 22, 32);
                float k = 1 - vuelve;
                rightArm.xRot = mezcla(0.7F * atras, -1.5F, lanza) * k;
                codoD.xRot = mezcla(mezcla(-1.8F * atras, -0.05F, lanza), -0.35F, vuelve);
                body.yRot = mezcla(0.6F * atras, -0.45F, lanza) * k;
                body.xRot = 0.3F * lanza * k;
                leftArm.xRot = mezcla(-1.1F * atras, 0.5F, lanza) * k;
                leftLeg.xRot -= 0.7F * lanza * k;
                rodI.xRot += 0.8F * lanza * k;
                rightLeg.xRot += 0.5F * lanza * k;
                root().y += 2.5F * lanza * k;
            } else if (e.accion == Unidad.POSITRON) {
                float baja = tramo(t, 0, 18), vuelve = tramo(t, Unidad.CARGA + Unidad.FUEGO, Unidad.CARGA + Unidad.FUEGO + 20);
                float k = baja * (1 - vuelve);
                float culatazo = tramo(t, Unidad.CARGA, Unidad.CARGA + 2) * (1 - tramo(t, Unidad.CARGA + 3, Unidad.CARGA + 24));
                // Rodilla en tierra, las dos manos en el rifle.
                rightLeg.xRot = mezcla(rightLeg.xRot, 0.15F, k);
                rodD.xRot = mezcla(rodD.xRot, 1.55F, k);
                leftLeg.xRot = mezcla(leftLeg.xRot, -1.45F, k);
                rodI.xRot = mezcla(rodI.xRot, 1.5F, k);
                root().y += 7.5F * k;
                root().z += 3 * culatazo;
                rightArm.xRot = mezcla(rightArm.xRot, -0.9F + e.mirada * 0.5F, k) - culatazo * 0.3F;
                codoD.xRot = mezcla(codoD.xRot, -0.65F, k);
                leftArm.xRot = mezcla(leftArm.xRot, -1.35F + e.mirada * 0.5F, k) - culatazo * 0.25F;
                leftArm.yRot = 0.7F * k;
                codoI.xRot = mezcla(codoI.xRot, -0.3F, k);
                body.xRot = 0.12F * k - 0.2F * culatazo;
                body.yRot = -0.15F * k;
                head.xRot = mezcla(head.xRot, 0.18F + e.mirada, k);
                head.zRot = 0.12F * k;
                apunta = e.mirada * k;
            }

            // Carrera: el torso se tira hacia adelante y los brazos bombean.
            float k2 = e.carrera * m;
            if (k2 > 0 && (e.accion == Unidad.NADA || e.accion >= Unidad.PUNO_D)) {
                body.xRot += 0.45F * k2;
                head.xRot -= 0.2F * k2;
                rightLeg.xRot = mezcla(rightLeg.xRot, c * 1.15F - 0.15F, k2);
                leftLeg.xRot = mezcla(leftLeg.xRot, -c * 1.15F - 0.15F, k2);
                rodD.xRot = mezcla(rodD.xRot, Math.max(0, s) * 1.7F + 0.2F, k2);
                rodI.xRot = mezcla(rodI.xRot, Math.max(0, -s) * 1.7F + 0.2F, k2);
                rightArm.xRot = mezcla(rightArm.xRot, -c * 1.2F, k2);
                leftArm.xRot = mezcla(leftArm.xRot, c * 1.2F, k2);
                codoD.xRot = mezcla(codoD.xRot, -1.4F, k2);
                codoI.xRot = mezcla(codoI.xRot, -1.4F, k2);
                root().y -= (float) Math.abs(c) * 1.6F * k2;
            }
            if (e.accion == Unidad.PUNO_D || e.accion == Unidad.PUNO_I) {
                boolean der = e.accion == Unidad.PUNO_D;
                float atras = tramo(t, 0, 4), sale = tramo(t, 4, 7), vuelve = tramo(t, 8, 13), q = 1 - vuelve;
                var brazo = der ? rightArm : leftArm;
                var codo = der ? codoD : codoI;
                float signo = der ? 1 : -1;
                brazo.xRot = mezcla(brazo.xRot, mezcla(0.5F * atras, -1.55F, sale), q);
                codo.xRot = mezcla(codo.xRot, mezcla(-1.9F * atras, 0, sale), q);
                body.yRot += signo * mezcla(0.45F * atras, -0.55F, sale) * q;
                body.xRot += 0.2F * sale * q;
                (der ? leftLeg : rightLeg).xRot -= 0.45F * sale * q;
                libre = Math.max(libre, atras * q);
            } else if (e.accion == Unidad.PATADA) {
                float sube = tramo(t, 0, 8), sale = tramo(t, 8, 12), vuelve = tramo(t, 16, 24), q = 1 - vuelve;
                rightLeg.xRot = mezcla(rightLeg.xRot, mezcla(-1.0F * sube, -1.75F, sale), q);
                rodD.xRot = mezcla(rodD.xRot, mezcla(1.8F * sube, 0.05F, sale), q);
                body.xRot += -0.35F * sale * q;
                rightArm.xRot = mezcla(rightArm.xRot, 0.7F, sube * q);
                leftArm.xRot = mezcla(leftArm.xRot, -0.9F, sube * q);
            }
            // Guardia y duelo: los antebrazos cruzados delante, o las palmas empujando.
            if (e.dueloA != null) {
                rightArm.xRot = leftArm.xRot = -1.45F + (float) Math.sin(e.ageInTicks * 1.7F) * 0.04F;
                codoD.xRot = codoI.xRot = -0.15F;
                body.xRot = 0.3F;
                leftLeg.xRot = -0.7F;
                rodI.xRot = 0.8F;
                rightLeg.xRot = 0.55F;
                root().y += 2;
                libre = 1;
            } else if (e.guardia) {
                rightArm.xRot = leftArm.xRot = -1.05F;
                rightArm.yRot = -0.55F;
                leftArm.yRot = 0.55F;
                codoD.xRot = codoI.xRot = -1.55F;
                head.xRot += 0.2F;
                body.xRot += 0.12F;
                rodD.xRot += 0.25F;
                rodI.xRot += 0.25F;
                root().y += 1.5F;
                libre = 0.6F;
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
        return u.duelo() >= 0 || u.accion() == Unidad.POSITRON || u.cable() || super.shouldRender(u, vista, x, y, z);
    }

    @Override
    public void submit(Estado estado, com.mojang.blaze3d.vertex.PoseStack pose,
            net.minecraft.client.renderer.SubmitNodeCollector colector,
            net.minecraft.client.renderer.state.CameraRenderState camara) {
        super.submit(estado, pose, colector, camara);
        if (estado.boca != null) Positron.dibujar(estado, pose, colector);
        if (estado.dueloA != null) Positron.duelo(estado, pose, colector);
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
