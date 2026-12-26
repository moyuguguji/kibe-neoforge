package io.github.lucaargolo.kibe.mixin;

import io.github.lucaargolo.kibe.utils.helper.GliderHelper;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererMixin {

    @Inject(at = @At("HEAD"), method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V")
    private void renderPre(AbstractClientPlayerEntity abstractClientPlayerEntity, float f, float tickDelta, MatrixStack matrixStack, VertexConsumerProvider vertexConsumerProvider, int i, CallbackInfo info) {
        if (GliderHelper.INSTANCE.isPlayerGliding(abstractClientPlayerEntity)) {
            float interpolatedYaw = abstractClientPlayerEntity.prevHeadYaw + (abstractClientPlayerEntity.headYaw - abstractClientPlayerEntity.prevHeadYaw) * tickDelta;

            matrixStack.push();
            matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-interpolatedYaw));
            matrixStack.translate(0f, abstractClientPlayerEntity.getHeight() / 2f, 0f);
            matrixStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
            matrixStack.translate(0f, -abstractClientPlayerEntity.getHeight() / 2f, 0f);
            matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(interpolatedYaw));

            GliderHelper.INSTANCE.setPlayerRenderPoppingNeeds(abstractClientPlayerEntity, true);
        }
    }

    @Inject(at = @At("RETURN"), method = "render(Lnet/minecraft/client/network/AbstractClientPlayerEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V")
    private void renderPost(AbstractClientPlayerEntity abstractClientPlayerEntity, float f, float tickDelta, MatrixStack matrixStack, VertexConsumerProvider vertexConsumerProvider, int i, CallbackInfo info) {
        if (GliderHelper.INSTANCE.needsPlayerRenderPopping(abstractClientPlayerEntity)) {
            matrixStack.pop();
            GliderHelper.INSTANCE.setPlayerRenderPoppingNeeds(abstractClientPlayerEntity, false);
        }
    }
}
