package io.github.lucaargolo.kibe.client.item

import io.github.lucaargolo.kibe.block.EntangledChest
import io.github.lucaargolo.kibe.client.KibeModClient
import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import io.github.lucaargolo.kibe.utils.ModIdentifier
import net.minecraft.client.MinecraftClient
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.VertexConsumer
import net.minecraft.client.render.VertexConsumerProvider
import net.minecraft.client.render.item.BuiltinModelItemRenderer
import net.minecraft.client.render.model.BakedModel
import net.minecraft.client.render.model.json.ModelTransformationMode
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.item.ItemStack
import net.minecraft.screen.PlayerScreenHandler
import net.minecraft.util.math.Direction
import net.minecraft.util.math.random.Random

class EntangledBagItemRenderer : BuiltinModelItemRenderer(
    MinecraftClient.getInstance().blockEntityRenderDispatcher,
    MinecraftClient.getInstance().entityModelLoader
) {

    override fun render(
        stack: ItemStack,
        mode: ModelTransformationMode,
        matrixStack: MatrixStack,
        vertexConsumerProvider: VertexConsumerProvider,
        lightmap: Int,
        overlay: Int
    ) {
        val buffer = vertexConsumerProvider.getBuffer(RenderLayer.getEntityCutout(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE))
        val entry = matrixStack.peek()
        val random = Random.create(42L)

        renderModel(KibeModClient.bakedModel(BACKGROUND_ID), buffer, entry, random, 1f, 1f, 1f, lightmap, overlay)

        val isPrivate = stack.contains(ComponentTypeCompendium.ENTANGLED_KEY) &&
            stack.get(ComponentTypeCompendium.ENTANGLED_KEY) != EntangledChest.DEFAULT_KEY
        renderModel(KibeModClient.bakedModel(if (isPrivate) DIAMOND_CORE_ID else GOLD_CORE_ID), buffer, entry, random, 1f, 1f, 1f, lightmap, overlay)

        var r = 1f
        var g = 1f
        var b = 1f
        val runeSet = stack.get(ComponentTypeCompendium.RUNE_SET)
        if (!runeSet.isNullOrEmpty()) {
            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (dye in runeSet) {
                val rgb = dye.mapColor.color
                sumR += (rgb shr 16) and 0xFF
                sumG += (rgb shr 8) and 0xFF
                sumB += rgb and 0xFF
            }
            val count = runeSet.size * 255f
            r = sumR / count
            g = sumG / count
            b = sumB / count
        }

        renderModel(KibeModClient.bakedModel(RING_ID), buffer, entry, random, r, g, b, lightmap, overlay)
    }

    private fun renderModel(
        model: BakedModel?,
        buffer: VertexConsumer,
        entry: MatrixStack.Entry,
        random: Random,
        r: Float, g: Float, b: Float,
        light: Int, overlay: Int
    ) {
        if (model == null) return
        for (dir in Direction.entries) {
            for (q in model.getQuads(null, dir, random)) {
                buffer.quad(entry, q, r, g, b, 1f, light, overlay)
            }
        }
        for (q in model.getQuads(null, null, random)) {
            buffer.quad(entry, q, r, g, b, 1f, light, overlay)
        }
    }

    companion object {
        val INSTANCE: EntangledBagItemRenderer by lazy { EntangledBagItemRenderer() }
        private val BACKGROUND_ID = ModIdentifier.of("item/entangled_bag_background")
        private val DIAMOND_CORE_ID = ModIdentifier.of("item/entangled_bag_diamond_core")
        private val GOLD_CORE_ID = ModIdentifier.of("item/entangled_bag_gold_core")
        private val RING_ID = ModIdentifier.of("item/entangled_ring")
    }

}
