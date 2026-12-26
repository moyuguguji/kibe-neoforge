package io.github.lucaargolo.kibe.client.model

import net.minecraft.client.render.model.BakedModel
import net.minecraft.client.render.model.json.ModelTransformationMode
import net.minecraft.client.util.math.MatrixStack
import net.neoforged.neoforge.client.model.BakedModelWrapper

/**
 * Wraps a baked item model so Minecraft routes it through IClientItemExtensions.getCustomRenderer()
 * while preserving the original model's particle sprite and display transforms.
 */
class BuiltinWrapperModel(
    originalModel: BakedModel,
    private val skipVanillaTransform: Boolean = false
) : BakedModelWrapper<BakedModel>(originalModel) {

    override fun isBuiltin(): Boolean = true

    override fun applyTransform(
        cameraTransformType: ModelTransformationMode,
        poseStack: MatrixStack,
        applyLeftHandTransform: Boolean
    ): BakedModel {
        return if (skipVanillaTransform) {
            this
        } else {
            super.applyTransform(cameraTransformType, poseStack, applyLeftHandTransform)
        }
    }

}
