package com.tercerimpacto.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

import com.tercerimpacto.client.GatoRenderData;

/** Acomoda el cuerpo (y la armadura) en cuatro patas. */
@Mixin(HumanoidModel.class)
public class HumanoidModelMixin {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void tercerimpacto$cuatroPatas(HumanoidRenderState state, CallbackInfo ci) {
        float fuma = state.getRenderDataOrDefault(GatoRenderData.FUMANDO, 0.0F);
        if (fuma > 0.0F) {
            // La mano sube a la boca, aspira y baja un poco al exhalar.
            float sube = Math.min(fuma / 8.0F, 1.0F);
            float calada = (float) Math.max(0.0, Math.sin(fuma * 0.31F)) * 0.25F;
            this.rightArm.xRot = sube * (-1.75F + calada) + (1.0F - sube) * this.rightArm.xRot;
            this.rightArm.yRot = sube * -0.55F;
            this.head.xRot += sube * (calada - 0.12F);
        }
        if (!state.getRenderDataOrDefault(GatoRenderData.CUATRO_PATAS, false)) return;
        if (state.isPassenger || state.isFallFlying || state.swimAmount > 0.0F) return;

        // En el modelo, Y crece hacia abajo (24 = suelo) y -Z es hacia adelante.
        this.head.y = 14.0F;
        this.head.z = -7.0F;

        this.body.y = 14.0F;
        this.body.z = -6.0F;
        this.body.xRot = 1.74F;
        this.body.yRot = 0.0F;

        float paso = state.walkAnimationPos * 0.6662F;
        float fuerza = state.walkAnimationSpeed;

        tercerimpacto$pata(this.rightArm, -5.0F, 14.0F, -4.0F, (float) Math.cos(paso) * fuerza);
        tercerimpacto$pata(this.leftArm, 5.0F, 14.0F, -4.0F, (float) Math.cos(paso + Math.PI) * fuerza);
        tercerimpacto$pata(this.rightLeg, -1.9F, 12.0F, 5.5F, (float) Math.cos(paso + Math.PI) * fuerza);
        tercerimpacto$pata(this.leftLeg, 1.9F, 12.0F, 5.5F, (float) Math.cos(paso) * fuerza);
    }

    private static void tercerimpacto$pata(ModelPart pata, float x, float y, float z, float angulo) {
        pata.x = x;
        pata.y = y;
        pata.z = z;
        pata.xRot = angulo;
        pata.yRot = 0.0F;
        pata.zRot = 0.0F;
    }
}
