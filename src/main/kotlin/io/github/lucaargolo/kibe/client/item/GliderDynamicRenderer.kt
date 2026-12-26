package io.github.lucaargolo.kibe.client.item

import io.github.lucaargolo.kibe.client.KibeModClient
import io.github.lucaargolo.kibe.item.Glider
import io.github.lucaargolo.kibe.utils.ModIdentifier
import net.minecraft.client.MinecraftClient
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.VertexConsumerProvider
import net.minecraft.client.render.item.BuiltinModelItemRenderer
import net.minecraft.client.render.model.json.JsonUnbakedModel
import net.minecraft.client.render.model.json.ModelTransformation
import net.minecraft.client.render.model.json.ModelTransformationMode
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.item.ItemStack
import net.minecraft.registry.Registries
import net.minecraft.screen.PlayerScreenHandler
import net.minecraft.util.Identifier
import net.minecraft.util.math.random.Random
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader

class GliderDynamicRenderer : BuiltinModelItemRenderer(
    MinecraftClient.getInstance().blockEntityRenderDispatcher,
    MinecraftClient.getInstance().entityModelLoader
) {

    private var deployedTransform: ModelTransformation? = null
    private var itemTransform: ModelTransformation? = null
    private var transformsLoaded = false

    fun invalidateCache() {
        transformsLoaded = false
        deployedTransform = null
        itemTransform = null
    }

    private fun ensureTransformsLoaded() {
        if (!transformsLoaded) {
            deployedTransform = loadTransformFromJson(Identifier.of("kibe:models/item/glider"))
            itemTransform = loadTransformFromJson(Identifier.of("minecraft:models/item/generated"))
            transformsLoaded = true
        }
    }

    private fun loadTransformFromJson(location: Identifier): ModelTransformation? {
        val file = Identifier.of(location.namespace, location.path + ".json")
        return try {
            val resource = MinecraftClient.getInstance().resourceManager.getResource(file).orElse(null) ?: return null
            BufferedReader(InputStreamReader(resource.inputStream, Charsets.UTF_8)).use { reader ->
                JsonUnbakedModel.deserialize(reader).transformations
            }
        } catch (_: IOException) {
            null
        }
    }

    override fun render(
        stack: ItemStack,
        mode: ModelTransformationMode,
        matrixStack: MatrixStack,
        vertexConsumerProvider: VertexConsumerProvider,
        lightmap: Int,
        overlay: Int
    ) {
        ensureTransformsLoaded()

        val isEnabled = Glider.isEnabled(stack)
        val isGui = (mode == ModelTransformationMode.GUI || mode == ModelTransformationMode.FIXED)
        val force3d = (mode == ModelTransformationMode.GROUND || mode == ModelTransformationMode.HEAD || mode == ModelTransformationMode.NONE)
        val leftHanded = (mode == ModelTransformationMode.FIRST_PERSON_LEFT_HAND || mode == ModelTransformationMode.THIRD_PERSON_LEFT_HAND)

        matrixStack.push()
        // ItemRenderer translated (-0.5, -0.5, -0.5) before calling customRenderer;
        // re-center to apply the chosen ModelTransformation cleanly.
        matrixStack.translate(0.5, 0.5, 0.5)
        if (force3d || (isEnabled && !isGui)) {
            deployedTransform?.getTransformation(mode)?.apply(leftHanded, matrixStack)
        } else {
            itemTransform?.getTransformation(mode)?.apply(leftHanded, matrixStack)
        }
        matrixStack.translate(-0.5, -0.5, -0.5)

        val cutoutBuffer = vertexConsumerProvider.getBuffer(RenderLayer.getEntityCutout(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE))
        val itemId = Registries.ITEM.getId(stack.item)
        val random = Random.create(42L)

        if (force3d || (isEnabled && !isGui)) {
            val handleModel = KibeModClient.bakedModel(HANDLE_ID)
            handleModel?.getQuads(null, null, random)?.forEach { q ->
                cutoutBuffer.quad(matrixStack.peek(), q, 1f, 1f, 1f, 1f, lightmap, overlay)
            }

            val gliderModel = KibeModClient.bakedModel(ModIdentifier.of("item/${itemId.path}_active"))
            gliderModel?.getQuads(null, null, random)?.forEach { q ->
                cutoutBuffer.quad(matrixStack.peek(), q, 1f, 1f, 1f, 1f, lightmap, overlay)
            }
        } else {
            val statusId = if (isEnabled) ACTIVE_ICON_ID else ModIdentifier.of("item/${itemId.path}_inactive")
            val invModel = KibeModClient.bakedModel(statusId)
            invModel?.getQuads(null, null, random)?.forEach { q ->
                cutoutBuffer.quad(matrixStack.peek(), q, 1f, 1f, 1f, 1f, lightmap, overlay)
            }
        }

        matrixStack.pop()
    }

    companion object {
        val INSTANCE: GliderDynamicRenderer by lazy { GliderDynamicRenderer() }
        private val HANDLE_ID = ModIdentifier.of("item/glider_handle")
        private val ACTIVE_ICON_ID = ModIdentifier.of("item/glider_active")
    }

}
