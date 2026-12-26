package io.github.lucaargolo.kibe.client.blockentity

import io.github.lucaargolo.kibe.block.EntangledChest
import io.github.lucaargolo.kibe.blockentity.EntangledChestEntity
import io.github.lucaargolo.kibe.client.EntangledRenderer
import io.github.lucaargolo.kibe.utils.EntangledChestAnimationState
import net.minecraft.client.MinecraftClient
import net.minecraft.client.model.ModelPart
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.VertexConsumer
import net.minecraft.client.render.VertexConsumerProvider
import net.minecraft.client.render.WorldRenderer
import net.minecraft.client.render.block.entity.BlockEntityRenderer
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory
import net.minecraft.client.render.entity.model.EntityModelLayer
import net.minecraft.client.util.SpriteIdentifier
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.item.DyeItem
import net.minecraft.screen.PlayerScreenHandler
import net.minecraft.util.Hand
import net.minecraft.util.Identifier
import net.minecraft.util.Util
import net.minecraft.util.hit.BlockHitResult
import net.minecraft.util.hit.HitResult
import net.minecraft.util.math.RotationAxis
import org.joml.Matrix4f
import java.util.function.Function

class EntangledChestEntityRenderer(private val arg: BlockEntityRendererFactory.Context): BlockEntityRenderer<EntangledChestEntity> {

    companion object {
        val helper = EntangledRenderer("entangled_chest")
        private val CHEST_SPRITE = SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, Identifier.of("kibe:block/entangled_chest"))
        private val RUNES_SPRITE = SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, Identifier.of("kibe:block/entangled_chest_runes"))
    }

    private val bottomModel = arg.getLayerModelPart(helper.bottomModelLayer)
    private val topModel = arg.getLayerModelPart(helper.topModelLayer)
    private val coreModelGold = arg.getLayerModelPart(helper.coreModelLayerGold)
    private val coreModelDiamond = arg.getLayerModelPart(helper.coreModelLayerDiamond)
    private val runeModels: Function<EntityModelLayer, ModelPart> = Util.memoize { arg.getLayerModelPart(it) }

    override fun render(entity: EntangledChestEntity, tickDelta: Float, matrices: MatrixStack, vertexConsumers: VertexConsumerProvider, light: Int, overlay: Int) {
        matrices.push()

        val chestConsumer = CHEST_SPRITE.getVertexConsumer(vertexConsumers, RenderLayer::getEntityCutout)
        val runesConsumer = RUNES_SPRITE.getVertexConsumer(vertexConsumers, RenderLayer::getEntityCutout)

        val lightAbove = entity.world?.let { WorldRenderer.getLightmapCoordinates(it, entity.pos) } ?: light
        bottomModel.render(matrices, chestConsumer, lightAbove, overlay)

        val a = if (entity.world != null) {
            EntangledChestAnimationState.interpolatedState(Pair(entity.key, entity.colorCode), tickDelta)
        } else {
            0f
        }

        if (a > 0.01f) {
            renderMiddleDownPart(matrices.peek().positionMatrix, vertexConsumers.getBuffer(RenderLayer.getEndPortal()))
        }

        matrices.translate(0.5, 0.0, 0.5)

        if (a > 0f && entity.world != null && EntangledChest.canOpen(entity.world, entity.pos)) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(a * 9f))
            matrices.translate(0f, a / 30f, 0f)
        }

        matrices.translate(-0.5f, 0f, -0.5f)

        val client = MinecraftClient.getInstance()
        val hit = client.crosshairTarget
        val player = client.player
        val popup = if (
            entity.world != null &&
            hit != null && hit.type == HitResult.Type.BLOCK &&
            (hit as BlockHitResult).blockPos == entity.pos &&
            player != null && player.getStackInHand(Hand.MAIN_HAND).item is DyeItem
        ) 0.0625 else 0.0

        if (popup != 0.0) matrices.translate(0.0, popup, 0.0)
        entity.runeColors.forEachIndexed { idx, col ->
            val runeModelLayer = helper.getRuneLayer(idx, col)
            runeModelLayer?.let {
                runeModels.apply(it).render(matrices, runesConsumer, lightAbove, overlay)
            }
        }
        if (popup != 0.0) matrices.translate(0.0, -popup, 0.0)

        val coreModel = if (entity.key != EntangledChest.DEFAULT_KEY) coreModelDiamond else coreModelGold
        coreModel.render(matrices, chestConsumer, lightAbove, overlay)
        topModel.render(matrices, chestConsumer, lightAbove, overlay)

        renderMiddlePart(matrices.peek().positionMatrix, vertexConsumers.getBuffer(RenderLayer.getEndPortal()))

        matrices.pop()
    }

    private fun renderMiddleDownPart(matrix4f: Matrix4f, vertexConsumer: VertexConsumer) {
        renderVertices(matrix4f, vertexConsumer, 0.125f, 0.875f, 0.626f, 0.626f, 0.875f, 0.875f, 0.125f, 0.125f)
    }

    private fun renderMiddlePart(matrix4f: Matrix4f, vertexConsumer: VertexConsumer) {
        renderVertices(matrix4f, vertexConsumer, 0.125f, 0.875f, 0.625f, 0.875f, 0.875f, 0.875f, 0.875f, 0.875f) // SOUTH
        renderVertices(matrix4f, vertexConsumer, 0.125f, 0.875f, 0.875f, 0.625f, 0.125f, 0.125f, 0.125f, 0.125f) // NORTH
        renderVertices(matrix4f, vertexConsumer, 0.875f, 0.875f, 0.875f, 0.625f, 0.125f, 0.875f, 0.875f, 0.125f) // EAST
        renderVertices(matrix4f, vertexConsumer, 0.125f, 0.125f, 0.625f, 0.875f, 0.125f, 0.875f, 0.875f, 0.125f) // WEST
        renderVertices(matrix4f, vertexConsumer, 0.125f, 0.875f, 0.625f, 0.625f, 0.125f, 0.125f, 0.875f, 0.875f) // DOWN
        renderVertices(matrix4f, vertexConsumer, 0.125f, 0.875f, 0.875f, 0.875f, 0.875f, 0.875f, 0.125f, 0.125f) // UP
    }

    private fun renderVertices(matrix4f: Matrix4f, vertexConsumer: VertexConsumer, f: Float, g: Float, h: Float, i: Float, j: Float, k: Float, l: Float, m: Float) {
        vertexConsumer.vertex(matrix4f, f, h, j)
        vertexConsumer.vertex(matrix4f, g, h, k)
        vertexConsumer.vertex(matrix4f, g, i, l)
        vertexConsumer.vertex(matrix4f, f, i, m)
    }

}
