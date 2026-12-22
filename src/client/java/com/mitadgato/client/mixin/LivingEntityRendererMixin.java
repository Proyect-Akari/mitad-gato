package com.mitadgato.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import com.mitadgato.MitadGato;
import com.mitadgato.client.GatoRenderData;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
	private void mitadgato$extraer(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
		boolean gato = entity instanceof Player && entity.getAttachedOrElse(MitadGato.ES_GATO, false);
		state.setData(GatoRenderData.ES_GATO, gato);
		state.setData(GatoRenderData.CUATRO_PATAS, gato && entity.getAttachedOrElse(MitadGato.CUATRO_PATAS, false));
	}
}
