package com.tercerimpacto.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

import com.tercerimpacto.TercerImpacto;
import com.tercerimpacto.vehiculo.Unidad;

/** El rayo de positrones: núcleo blanco, dos envolturas, anillos que viajan y la esfera de la boca. */
final class Positron {
    static void dibujar(UnidadRenderer.Estado e, PoseStack pose, SubmitNodeCollector colector) {
        var tipo = RenderTypes.entityTranslucentEmissive(TercerImpacto.id("textures/entity/positron.png"));
        float t = e.paso, edad = e.ageInTicks;
        if (e.fin == null) {
            // Carga: una esfera que crece y aros que se cierran sobre la boca.
            float k = Math.min(1, t / Unidad.CARGA);
            Vec3 d = e.boca.normalize();
            colector.submitCustomGeometry(pose, tipo, (p, v) -> {
                tubo(p, v, e.boca.subtract(d.scale(k * 1.6)), e.boca.add(d.scale(k * 1.6)), k * 1.6F, edad, 255, 255, 255);
                tubo(p, v, e.boca.subtract(d.scale(k * 2.4)), e.boca.add(d.scale(k * 2.4)), k * 2.6F, -edad, 110, 60, 200);
                for (int i = 0; i < 3; i++) {
                    float a = (edad * 0.08F + i / 3.0F) % 1;
                    aro(p, v, e.boca.add(d.scale(-a * 6)), d, 1 + a * 7, 0.35F, 255, 170, 60);
                }
            });
            return;
        }
        float desde = t - Unidad.CARGA;
        // Sale de golpe y se va afinando al final.
        float grosor = Math.min(1, desde / 3) * Math.min(1, Math.max(0, Unidad.FUEGO - desde) / 12);
        if (grosor <= 0) return;
        Vec3 todo = e.fin.subtract(e.boca);
        Vec3 d = todo.normalize();
        Vec3 punta = e.boca.add(d.scale(Math.min(todo.length(), desde * 10)));
        float late = 1 + (float) Math.sin(edad * 2.5F) * 0.08F;
        float g = grosor * late;
        colector.submitCustomGeometry(pose, tipo, (p, v) -> {
            tubo(p, v, e.boca, punta, 1.3F * g, edad * 3, 255, 255, 255);
            tubo(p, v, e.boca, punta, 2.4F * g, -edad * 2, 255, 190, 90);
            tubo(p, v, e.boca, punta, 3.6F * g, edad, 110, 50, 190);
            double largo = punta.subtract(e.boca).length();
            for (double s = (edad * 6) % 14; s < largo; s += 14) aro(p, v, e.boca.add(d.scale(s)), d, 5.5F * g, 0.6F, 200, 120, 255);
            tubo(p, v, e.boca.subtract(d.scale(3 * g)), e.boca.add(d.scale(3 * g)), 5 * g, edad * 4, 255, 220, 160);
        });
    }

    /** El choque de poderes: el haz de la unidad contra el del Ángel, y una bola donde se empujan. */
    static void duelo(UnidadRenderer.Estado e, PoseStack pose, SubmitNodeCollector colector) {
        var tipo = RenderTypes.entityTranslucentEmissive(TercerImpacto.id("textures/entity/positron.png"));
        float t = e.ageInTicks, late = 1 + (float) Math.sin(t * 2.2F) * 0.15F;
        colector.submitCustomGeometry(pose, tipo, (p, v) -> {
            tubo(p, v, e.dueloA, e.dueloMedio, 1.2F * late, t * 3, 255, 245, 200);
            tubo(p, v, e.dueloA, e.dueloMedio, 2.2F, -t * 2, 255, 150, 30);
            tubo(p, v, e.dueloB, e.dueloMedio, 1.4F * late, t * 3, 255, 200, 230);
            tubo(p, v, e.dueloB, e.dueloMedio, 2.6F, -t * 2, 170, 30, 90);
            Vec3 d = e.dueloB.subtract(e.dueloA).normalize();
            tubo(p, v, e.dueloMedio.subtract(d.scale(2)), e.dueloMedio.add(d.scale(2)), 5 * late, t * 4, 255, 255, 255);
            for (int i = 0; i < 3; i++) {
                float k = (t * 0.09F + i / 3.0F) % 1;
                aro(p, v, e.dueloMedio, d, 4 + k * 12, 0.7F * (1 - k), 255, 210, 120);
            }
        });
    }

    /** Las llamas de los propulsores de la espalda: abiertas al despegar, hacia atrás al volar. */
    static void propulsor(UnidadRenderer.Estado e, PoseStack pose, SubmitNodeCollector colector) {
        var tipo = RenderTypes.entityTranslucentEmissive(TercerImpacto.id("textures/entity/llama.png"));
        float t = e.ageInTicks;
        Vec3 frente = Vec3.directionFromRotation(0, e.bodyRot), lado = new Vec3(-frente.z, 0, frente.x);
        colector.submitCustomGeometry(pose, tipo, (p, v) -> {
            for (int s : new int[] {-1, 1}) {
                Vec3 boca = frente.scale(-3).add(lado.scale(s * 3.2)).add(0, 23, 0);
                float late = 0.85F + (float) Math.sin(t * 2.7F + s) * 0.15F;
                Vec3 punta = boca.add(frente.scale(-18 * late).add(0, -12 * late, 0).add(lado.scale(s * (3 + e.abre * 18))).scale(e.llama));
                // Lengüetas cada vez más finas: blanca al salir, amarilla y naranja en la punta.
                int[][] color = {{255, 255, 235}, {255, 245, 150}, {255, 215, 60}, {255, 165, 30}, {255, 110, 20}};
                for (int i = 0; i < 5; i++) {
                    Vec3 a = boca.lerp(punta, i / 5.0), b = boca.lerp(punta, (i + 1) / 5.0);
                    float grosor = (float) (2.8 * Math.sin((i + 1.2) * Math.PI / 6.4)) * late * e.llama;
                    tubo(p, v, a, b, grosor, t * 4, color[i][0], color[i][1], color[i][2]);
                }
            }
        });
    }

    /** El escudo de la guardia: hexágonos delante de los brazos, que se encienden al recibir un golpe. */
    static void escudo(UnidadRenderer.Estado e, PoseStack pose, SubmitNodeCollector colector) {
        var tipo = RenderTypes.entityTranslucentEmissive(TercerImpacto.id("textures/entity/llama.png"));
        Vec3 frente = Vec3.directionFromRotation(0, e.bodyRot), lado = new Vec3(-frente.z, 0, frente.x), alto = new Vec3(0, 1, 0);
        float g = e.guardiaK, golpe = e.impacto;
        colector.submitCustomGeometry(pose, tipo, (p, v) -> {
            Vec3 centro = frente.scale(9).add(0, 22, 0);
            for (int anillo = 0; anillo < 3; anillo++) {
                float radio = (5 + anillo * 4.5F) * g + golpe * 3, ancho = 0.3F + golpe * 0.9F;
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3, b = (i + 1) * Math.PI / 3;
                    Vec3 x = lado.scale(Math.cos(a)).add(alto.scale(Math.sin(a))), y = lado.scale(Math.cos(b)).add(alto.scale(Math.sin(b)));
                    cara(p, v, centro.add(x.scale(radio)), centro.add(y.scale(radio)), centro.add(y.scale(radio + ancho)),
                            centro.add(x.scale(radio + ancho)), 0, 1, 0, 1, 255, golpe > 0.3F ? 240 : 150, golpe > 0.3F ? 200 : 30);
                }
            }
        });
    }

    /** El cable umbilical: cuelga entre el andamio y la espalda, con un conector ámbar en la punta. */
    static void cable(PoseStack pose, SubmitNodeCollector colector, Vec3 toma, Vec3 espalda) {
        var tipo = RenderTypes.entityTranslucentEmissive(TercerImpacto.id("textures/entity/positron.png"));
        double cuelga = Math.min(14, espalda.distanceTo(toma) * 0.25);
        colector.submitCustomGeometry(pose, tipo, (p, v) -> {
            Vec3 antes = toma;
            for (int i = 1; i <= 16; i++) {
                double k = i / 16.0;
                Vec3 q = toma.lerp(espalda, k).add(0, -Math.sin(k * Math.PI) * cuelga, 0);
                tubo(p, v, antes, q, 0.45F, 0, 38, 36, 42);
                antes = q;
            }
            Vec3 d = espalda.subtract(toma).normalize();
            tubo(p, v, espalda.subtract(d.scale(1.5)), espalda, 0.9F, 0, 210, 130, 30);
        });
    }

    private static Vec3[] base(Vec3 d) {
        Vec3 a = d.cross(Math.abs(d.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        return new Vec3[] {a, d.cross(a).normalize()};
    }

    private static void tubo(PoseStack.Pose p, VertexConsumer v, Vec3 de, Vec3 a, float radio, float corre, int r, int g, int b) {
        Vec3 d = a.subtract(de);
        double largo = d.length();
        if (largo < 0.01 || radio <= 0) return;
        Vec3[] eje = base(d.normalize());
        float v0 = -corre * 0.05F, v1 = v0 + (float) largo / 16;
        for (int i = 0; i < 10; i++) {
            Vec3 x = punto(eje, i, radio), y = punto(eje, i + 1, radio);
            cara(p, v, de.add(x), de.add(y), a.add(y), a.add(x), i / 5.0F, (i + 1) / 5.0F, v0, v1, r, g, b);
        }
    }

    private static Vec3 punto(Vec3[] eje, int i, double radio) {
        double ang = i * Math.PI / 5;
        return eje[0].scale(Math.cos(ang) * radio).add(eje[1].scale(Math.sin(ang) * radio));
    }

    private static void aro(PoseStack.Pose p, VertexConsumer v, Vec3 c, Vec3 d, float radio, float ancho, int r, int g, int b) {
        Vec3[] eje = base(d);
        for (int i = 0; i < 10; i++) {
            cara(p, v, c.add(punto(eje, i, radio)), c.add(punto(eje, i + 1, radio)), c.add(punto(eje, i + 1, radio + ancho)),
                    c.add(punto(eje, i, radio + ancho)), 0, 0.25F, 0, 0.25F, r, g, b);
        }
    }

    /** Se dibuja por las dos caras. */
    private static void cara(PoseStack.Pose p, VertexConsumer v, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1, float v0,
            float v1, int r, int g, int bl) {
        vertice(p, v, a, u0, v0, r, g, bl);
        vertice(p, v, b, u1, v0, r, g, bl);
        vertice(p, v, c, u1, v1, r, g, bl);
        vertice(p, v, d, u0, v1, r, g, bl);
        vertice(p, v, d, u0, v1, r, g, bl);
        vertice(p, v, c, u1, v1, r, g, bl);
        vertice(p, v, b, u1, v0, r, g, bl);
        vertice(p, v, a, u0, v0, r, g, bl);
    }

    private static void vertice(PoseStack.Pose p, VertexConsumer v, Vec3 q, float u, float w, int r, int g, int b) {
        v.addVertex(p, (float) q.x, (float) q.y, (float) q.z).setColor(r, g, b, 255).setUv(u, w)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
    }

    private Positron() { }
}
