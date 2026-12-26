package io.github.lucaargolo.kibe.client.item

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.block.EntangledTank
import io.github.lucaargolo.kibe.client.ClientFluidHelper
import io.github.lucaargolo.kibe.client.KibeModClient
import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import io.github.lucaargolo.kibe.data.state.EntangledTankState
import io.github.lucaargolo.kibe.utils.ModIdentifier
import net.minecraft.client.MinecraftClient
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.VertexConsumer
import net.minecraft.client.render.VertexConsumerProvider
import net.minecraft.client.render.item.BuiltinModelItemRenderer
import net.minecraft.client.render.model.BakedModel
import net.minecraft.client.render.model.json.ModelTransformationMode
import net.minecraft.client.texture.Sprite
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.item.ItemStack
import net.minecraft.screen.PlayerScreenHandler
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.random.Random

class EntangledBucketItemRenderer : BuiltinModelItemRenderer(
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

        val runeSet = stack.get(ComponentTypeCompendium.RUNE_SET) ?: KibeMod.DEFAULT_RUNE_SET
        val sb = StringBuilder(8)
        for (dye in runeSet) {
            sb.append(Integer.toHexString(dye.id))
        }
        val colorCode = sb.toString()
        val key = stack.get(ComponentTypeCompendium.ENTANGLED_KEY) ?: EntangledTank.DEFAULT_KEY

        EntangledTankState.CURRENT_CLIENT_PLAYER_REQUESTS.add(Pair(key, colorCode))
        val fluidInv = EntangledTankState.CLIENT_STATES[key]?.fluidInvMap?.get(colorCode)
        val fluidStack = fluidInv?.fluid
        if (fluidStack != null && !fluidStack.isEmpty) {
            val client = MinecraftClient.getInstance()
            val playerPos = client.player?.blockPos ?: BlockPos.ORIGIN
            val sprite = ClientFluidHelper.getStillSprite(fluidStack, client.world, playerPos)
            if (sprite != null) {
                val fluidColor = ClientFluidHelper.getTintColor(fluidStack, client.world, playerPos)
                val fr = ((fluidColor shr 16) and 0xFF) / 255f
                val fg = ((fluidColor shr 8) and 0xFF) / 255f
                val fb = (fluidColor and 0xFF) / 255f
                drawFluidLayer(buffer, entry, sprite, fr, fg, fb, lightmap, overlay)
            }
        }

        renderModel(KibeModClient.bakedModel(FOREGROUND_ID), buffer, entry, random, 1f, 1f, 1f, lightmap, overlay)

        val isPrivate = stack.contains(ComponentTypeCompendium.ENTANGLED_KEY) &&
            stack.get(ComponentTypeCompendium.ENTANGLED_KEY) != EntangledTank.DEFAULT_KEY
        renderModel(KibeModClient.bakedModel(if (isPrivate) DIAMOND_CORE_ID else GOLD_CORE_ID), buffer, entry, random, 1f, 1f, 1f, lightmap, overlay)

        var r = 1f
        var g = 1f
        var b = 1f
        if (runeSet.isNotEmpty()) {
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

    /**
     * Renders the 4 bucket fluid mouth rectangles matching assets/kibe/models/item/entangled_bucket_fluid.json
     * mapped onto the fluid's still sprite.
     */
    private fun drawFluidLayer(
        buffer: VertexConsumer,
        entry: MatrixStack.Entry,
        sprite: Sprite,
        r: Float, g: Float, b: Float,
        light: Int, overlay: Int
    ) {
        drawFluidRect(buffer, entry, sprite, 4f, 11f, 12f, 13f, r, g, b, light, overlay)
        drawFluidRect(buffer, entry, sprite, 5f, 10f, 11f, 11f, r, g, b, light, overlay)
        drawFluidRect(buffer, entry, sprite, 3f, 11f, 4f, 12f, r, g, b, light, overlay)
        drawFluidRect(buffer, entry, sprite, 12f, 11f, 13f, 12f, r, g, b, light, overlay)
    }

    private fun drawFluidRect(
        buffer: VertexConsumer,
        entry: MatrixStack.Entry,
        sprite: Sprite,
        px0: Float, py0: Float, px1: Float, py1: Float,
        r: Float, g: Float, b: Float,
        light: Int, overlay: Int
    ) {
        val x0 = px0 / 16f
        val y0 = py0 / 16f
        val x1 = px1 / 16f
        val y1 = py1 / 16f
        val zFront = 8.5f / 16f
        val zBack = 7.5f / 16f

        val u0 = sprite.getFrameU(x0)
        val u1 = sprite.getFrameU(x1)
        val v0 = sprite.getFrameV(1f - y1)
        val v1 = sprite.getFrameV(1f - y0)

        // South (+Z) face
        buffer.vertex(entry.positionMatrix, x0, y1, zFront).color(r, g, b, 1f).texture(u0, v0).overlay(overlay).light(light).normal(entry, 0f, 0f, 1f)
        buffer.vertex(entry.positionMatrix, x0, y0, zFront).color(r, g, b, 1f).texture(u0, v1).overlay(overlay).light(light).normal(entry, 0f, 0f, 1f)
        buffer.vertex(entry.positionMatrix, x1, y0, zFront).color(r, g, b, 1f).texture(u1, v1).overlay(overlay).light(light).normal(entry, 0f, 0f, 1f)
        buffer.vertex(entry.positionMatrix, x1, y1, zFront).color(r, g, b, 1f).texture(u1, v0).overlay(overlay).light(light).normal(entry, 0f, 0f, 1f)

        // North (-Z) face
        buffer.vertex(entry.positionMatrix, x1, y1, zBack).color(r, g, b, 1f).texture(u1, v0).overlay(overlay).light(light).normal(entry, 0f, 0f, -1f)
        buffer.vertex(entry.positionMatrix, x1, y0, zBack).color(r, g, b, 1f).texture(u1, v1).overlay(overlay).light(light).normal(entry, 0f, 0f, -1f)
        buffer.vertex(entry.positionMatrix, x0, y0, zBack).color(r, g, b, 1f).texture(u0, v1).overlay(overlay).light(light).normal(entry, 0f, 0f, -1f)
        buffer.vertex(entry.positionMatrix, x0, y1, zBack).color(r, g, b, 1f).texture(u0, v0).overlay(overlay).light(light).normal(entry, 0f, 0f, -1f)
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
        val INSTANCE: EntangledBucketItemRenderer by lazy { EntangledBucketItemRenderer() }
        private val BACKGROUND_ID = ModIdentifier.of("item/entangled_bucket_background")
        private val FOREGROUND_ID = ModIdentifier.of("item/entangled_bucket_foreground")
        private val DIAMOND_CORE_ID = ModIdentifier.of("item/entangled_bucket_diamond_core")
        private val GOLD_CORE_ID = ModIdentifier.of("item/entangled_bucket_gold_core")
        private val RING_ID = ModIdentifier.of("item/entangled_ring")
    }

}
