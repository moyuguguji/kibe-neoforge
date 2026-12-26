package io.github.lucaargolo.kibe.client.item

import io.github.lucaargolo.kibe.block.BlockCompendium
import io.github.lucaargolo.kibe.blockentity.TankBlockEntity
import io.github.lucaargolo.kibe.client.ClientFluidHelper
import io.github.lucaargolo.kibe.client.model.TankCustomModel
import io.github.lucaargolo.kibe.item.TankBlockItem
import net.minecraft.client.MinecraftClient
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.RenderLayers
import net.minecraft.client.render.VertexConsumer
import net.minecraft.client.render.VertexConsumerProvider
import net.minecraft.client.render.item.BuiltinModelItemRenderer
import net.minecraft.client.render.model.json.ModelTransformationMode
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.item.ItemStack
import net.minecraft.screen.PlayerScreenHandler
import net.minecraft.util.math.Direction
import net.minecraft.util.math.MathHelper
import org.joml.Vector3f

class TankBlockItemDynamicRenderer : BuiltinModelItemRenderer(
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
        val client = MinecraftClient.getInstance()
        val entry = matrixStack.peek()

        // 1. Render tank outer frame quads
        val blockModel = client.bakedModelManager.blockModels.getModel(BlockCompendium.TANK.defaultState)
        val cutoutBuffer = vertexConsumerProvider.getBuffer(RenderLayer.getEntityCutout(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE))
        if (blockModel is TankCustomModel) {
            for (quad in blockModel.getFullFrameQuads()) {
                cutoutBuffer.quad(entry, quad, 1f, 1f, 1f, 1f, lightmap, overlay)
            }
        }

        // 2. Render fluid volume inside the tank item
        val fluidStack = TankBlockItem.getFluidStack(stack)
        if (fluidStack.isEmpty) return

        val player = client.player
        val sprite = ClientFluidHelper.getStillSprite(fluidStack, player?.world, player?.blockPos) ?: return
        val fluidColor = ClientFluidHelper.getTintColor(fluidStack, player?.world, player?.blockPos)
        val r = ((fluidColor shr 16) and 0xFF) / 255f
        val g = ((fluidColor shr 8) and 0xFF) / 255f
        val b = (fluidColor and 0xFF) / 255f

        val fillRatio = (fluidStack.amount / TankBlockEntity.CAPACITY_MB.toFloat()).coerceIn(0f, 1f)
        if (fillRatio <= 0f) return

        val topY = MathHelper.clamp(fillRatio, 0.002f, 0.998f)
        val minU = sprite.minU
        val maxU = sprite.maxU
        val minV = sprite.minV
        val maxV = sprite.maxV
        val partMaxV = maxV - (maxV - minV) * (1f - fillRatio)

        val fluidBuffer = vertexConsumerProvider.getBuffer(RenderLayers.getFluidLayer(fluidStack.fluid.defaultState))
        renderQuad(fluidBuffer, entry, NORMAL_SOUTH, r, g, b, overlay, lightmap, minU, minV, maxU, partMaxV, 0.002f, 0.998f, 0.002f, topY, 0.998f, 0.998f, 0.998f, 0.998f)
        renderQuad(fluidBuffer, entry, NORMAL_NORTH, r, g, b, overlay, lightmap, minU, minV, maxU, partMaxV, 0.002f, 0.998f, topY, 0.002f, 0.002f, 0.002f, 0.002f, 0.002f)
        renderQuad(fluidBuffer, entry, NORMAL_EAST, r, g, b, overlay, lightmap, minU, minV, maxU, partMaxV, 0.998f, 0.998f, topY, 0.002f, 0.002f, 0.998f, 0.998f, 0.002f)
        renderQuad(fluidBuffer, entry, NORMAL_WEST, r, g, b, overlay, lightmap, minU, minV, maxU, partMaxV, 0.002f, 0.002f, 0.002f, topY, 0.002f, 0.998f, 0.998f, 0.002f)
        renderQuad(fluidBuffer, entry, NORMAL_DOWN, r, g, b, overlay, lightmap, minU, minV, maxU, maxV, 0.002f, 0.998f, 0.002f, 0.002f, 0.002f, 0.002f, 0.998f, 0.998f)
        renderQuad(fluidBuffer, entry, NORMAL_UP, r, g, b, overlay, lightmap, minU, minV, maxU, maxV, 0.002f, 0.998f, topY, topY, 0.998f, 0.998f, 0.002f, 0.002f)
    }

    private fun renderQuad(
        bb: VertexConsumer,
        entry: MatrixStack.Entry,
        normal: Vector3f,
        r: Float, g: Float, b: Float,
        overlay: Int, light: Int,
        minU: Float, minV: Float, maxU: Float, maxV: Float,
        x0: Float, x1: Float, y0: Float, y1: Float,
        z0: Float, z1: Float, z2: Float, z3: Float
    ) {
        bb.vertex(entry.positionMatrix, x0, y0, z0).color(r, g, b, 1f).texture(maxU, minV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
        bb.vertex(entry.positionMatrix, x1, y0, z1).color(r, g, b, 1f).texture(minU, minV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
        bb.vertex(entry.positionMatrix, x1, y1, z2).color(r, g, b, 1f).texture(minU, maxV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
        bb.vertex(entry.positionMatrix, x0, y1, z3).color(r, g, b, 1f).texture(maxU, maxV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
    }

    companion object {
        val INSTANCE: TankBlockItemDynamicRenderer by lazy { TankBlockItemDynamicRenderer() }
        private val NORMAL_SOUTH = Direction.SOUTH.unitVector
        private val NORMAL_NORTH = Direction.NORTH.unitVector
        private val NORMAL_EAST = Direction.EAST.unitVector
        private val NORMAL_WEST = Direction.WEST.unitVector
        private val NORMAL_DOWN = Direction.DOWN.unitVector
        private val NORMAL_UP = Direction.UP.unitVector
    }

}
