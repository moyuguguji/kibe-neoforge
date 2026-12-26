package io.github.lucaargolo.kibe.client.blockentity

import io.github.lucaargolo.kibe.block.EntangledTank
import io.github.lucaargolo.kibe.blockentity.EntangledTankEntity
import io.github.lucaargolo.kibe.client.ClientFluidHelper
import io.github.lucaargolo.kibe.client.EntangledRenderer
import io.github.lucaargolo.kibe.data.state.EntangledTankState
import net.minecraft.client.MinecraftClient
import net.minecraft.client.model.ModelPart
import net.minecraft.client.render.*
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
import net.minecraft.util.math.Direction
import net.minecraft.util.math.MathHelper
import org.joml.Vector3f
import java.util.function.Function

class EntangledTankEntityRenderer(private val arg: BlockEntityRendererFactory.Context): BlockEntityRenderer<EntangledTankEntity> {

    companion object {
        val helper = EntangledRenderer("entangled_tank")
        private val CHEST_SPRITE = SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, Identifier.of("kibe:block/entangled_chest"))
        private val RUNES_SPRITE = SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, Identifier.of("kibe:block/entangled_chest_runes"))
        private val NORMAL_SOUTH = Direction.SOUTH.unitVector
        private val NORMAL_NORTH = Direction.NORTH.unitVector
        private val NORMAL_EAST = Direction.EAST.unitVector
        private val NORMAL_WEST = Direction.WEST.unitVector
        private val NORMAL_DOWN = Direction.DOWN.unitVector
        private val NORMAL_UP = Direction.UP.unitVector
    }

    private val bottomModel = arg.getLayerModelPart(helper.bottomModelLayer)
    private val topModel = arg.getLayerModelPart(helper.topModelLayer)
    private val coreModelGold = arg.getLayerModelPart(helper.coreModelLayerGold)
    private val coreModelDiamond = arg.getLayerModelPart(helper.coreModelLayerDiamond)
    private val runeModels: Function<EntityModelLayer, ModelPart> = Util.memoize { arg.getLayerModelPart(it) }

    override fun render(entity: EntangledTankEntity, tickDelta: Float, matrices: MatrixStack, vertexConsumers: VertexConsumerProvider, light: Int, overlay: Int) {
        matrices.push()

        val chestConsumer = CHEST_SPRITE.getVertexConsumer(vertexConsumers, RenderLayer::getEntityCutout)
        val runesConsumer = RUNES_SPRITE.getVertexConsumer(vertexConsumers, RenderLayer::getEntityCutout)

        val lightAbove = entity.world?.let { WorldRenderer.getLightmapCoordinates(it, entity.pos) } ?: light
        bottomModel.render(matrices, chestConsumer, lightAbove, overlay)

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

        val coreModel = if (entity.key != EntangledTank.DEFAULT_KEY) coreModelDiamond else coreModelGold
        coreModel.render(matrices, chestConsumer, lightAbove, overlay)
        topModel.render(matrices, chestConsumer, lightAbove, overlay)

        matrices.pop()

        EntangledTankState.CURRENT_CLIENT_PLAYER_REQUESTS.add(Pair(entity.key, entity.colorCode))
        val tank = EntangledTankState.CLIENT_STATES[entity.key]?.fluidInvMap?.get(entity.colorCode) ?: return
        val fluidStack = tank.fluid
        if (fluidStack.isEmpty) {
            entity.lastRenderedFluid = 0f
            return
        }
        val fluidColor = ClientFluidHelper.getTintColor(fluidStack, entity.world, entity.pos)
        val sprite = ClientFluidHelper.getStillSprite(fluidStack, entity.world, entity.pos) ?: return
        val r = ((fluidColor shr 16) and 0xFF) / 255f
        val g = ((fluidColor shr 8) and 0xFF) / 255f
        val b = (fluidColor and 0xFF) / 255f

        val renderLayer = RenderLayers.getFluidLayer(fluidStack.fluid.defaultState)
        val bb = vertexConsumers.getBuffer(renderLayer)
        val entry = matrices.peek()

        val targetBuckets = (fluidStack.amount / 1000f).coerceIn(0f, 16f)
        val smoothStep = (tickDelta * 0.25f).coerceIn(0.05f, 1f)
        var p = MathHelper.lerp(smoothStep, entity.lastRenderedFluid, targetBuckets).coerceIn(0f, 16f)
        entity.lastRenderedFluid = p

        val minU = sprite.minU
        val maxU = sprite.maxU
        val minV = sprite.minV
        val maxV = sprite.maxV
        val partMaxV = maxV - (maxV - minV) * ((16f - p) / 16f)
        p = MathHelper.lerp((p / 16f).coerceIn(0f, 1f), 0.126f, 0.874f)

        renderVertices(bb, entry, NORMAL_SOUTH, r, g, b, overlay, light, minU, minV, maxU, partMaxV, 0.126f, 0.874f, 0.126f, p, 0.874f, 0.874f, 0.874f, 0.874f)
        renderVertices(bb, entry, NORMAL_NORTH, r, g, b, overlay, light, minU, minV, maxU, partMaxV, 0.126f, 0.874f, p, 0.126f, 0.126f, 0.126f, 0.126f, 0.126f)
        renderVertices(bb, entry, NORMAL_EAST, r, g, b, overlay, light, minU, minV, maxU, partMaxV, 0.874f, 0.874f, p, 0.126f, 0.126f, 0.874f, 0.874f, 0.126f)
        renderVertices(bb, entry, NORMAL_WEST, r, g, b, overlay, light, minU, minV, maxU, partMaxV, 0.126f, 0.126f, 0.126f, p, 0.126f, 0.874f, 0.874f, 0.126f)

        renderVertices(bb, entry, NORMAL_DOWN, r, g, b, overlay, light, minU, minV, maxU, maxV, 0.126f, 0.874f, 0.126f, 0.126f, 0.126f, 0.126f, 0.874f, 0.874f)
        renderVertices(bb, entry, NORMAL_UP, r, g, b, overlay, light, minU, minV, maxU, maxV, 0.126f, 0.874f, p, p, 0.874f, 0.874f, 0.126f, 0.126f)
    }

    private fun renderVertices(
        bb: VertexConsumer,
        entry: MatrixStack.Entry,
        normal: Vector3f,
        r: Float,
        g: Float,
        b: Float,
        overlay: Int,
        light: Int,
        minU: Float,
        minV: Float,
        maxU: Float,
        maxV: Float,
        f: Float,
        gX: Float,
        h: Float,
        i: Float,
        j: Float,
        k: Float,
        l: Float,
        m: Float
    ) {
        bb.vertex(entry.positionMatrix, f, h, j).color(r, g, b, 1f).texture(maxU, minV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
        bb.vertex(entry.positionMatrix, gX, h, k).color(r, g, b, 1f).texture(minU, minV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
        bb.vertex(entry.positionMatrix, gX, i, l).color(r, g, b, 1f).texture(minU, maxV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
        bb.vertex(entry.positionMatrix, f, i, m).color(r, g, b, 1f).texture(maxU, maxV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
    }

}
