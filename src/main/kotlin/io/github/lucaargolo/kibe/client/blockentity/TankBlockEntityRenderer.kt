package io.github.lucaargolo.kibe.client.blockentity

import io.github.lucaargolo.kibe.blockentity.TankBlockEntity
import io.github.lucaargolo.kibe.client.ClientFluidHelper
import net.minecraft.client.render.RenderLayers
import net.minecraft.client.render.VertexConsumer
import net.minecraft.client.render.VertexConsumerProvider
import net.minecraft.client.render.block.entity.BlockEntityRenderer
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.util.math.Direction
import net.minecraft.util.math.MathHelper
import org.joml.Vector3f

class TankBlockEntityRenderer(private val arg: BlockEntityRendererFactory.Context): BlockEntityRenderer<TankBlockEntity> {

    override fun render(entity: TankBlockEntity, tickDelta: Float, matrices: MatrixStack, vertexConsumers: VertexConsumerProvider, light: Int, overlay: Int) {
        val fluidStack = entity.tank.fluid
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
        p = MathHelper.clamp(p / 16f, 0.001f, 0.999f)

        val world = entity.world
        val pos = entity.pos
        fun isSameFullFluid(dir: Direction): Boolean {
            if (world == null) return false
            val other = world.getBlockEntity(pos.offset(dir)) as? TankBlockEntity ?: return false
            return !other.tank.isEmpty && other.tank.fluid.fluid == fluidStack.fluid && other.tank.fluidAmount >= fluidStack.amount
        }

        if (!isSameFullFluid(Direction.SOUTH)) {
            renderVertices(bb, entry, NORMAL_SOUTH, r, g, b, overlay, light, minU, minV, maxU, partMaxV, 0.001f, 0.999f, 0.001f, p, 0.999f, 0.999f, 0.999f, 0.999f)
        }
        if (!isSameFullFluid(Direction.NORTH)) {
            renderVertices(bb, entry, NORMAL_NORTH, r, g, b, overlay, light, minU, minV, maxU, partMaxV, 0.001f, 0.999f, p, 0.001f, 0.001f, 0.001f, 0.001f, 0.001f)
        }
        if (!isSameFullFluid(Direction.EAST)) {
            renderVertices(bb, entry, NORMAL_EAST, r, g, b, overlay, light, minU, minV, maxU, partMaxV, 0.999f, 0.999f, p, 0.001f, 0.001f, 0.999f, 0.999f, 0.001f)
        }
        if (!isSameFullFluid(Direction.WEST)) {
            renderVertices(bb, entry, NORMAL_WEST, r, g, b, overlay, light, minU, minV, maxU, partMaxV, 0.001f, 0.001f, 0.001f, p, 0.001f, 0.999f, 0.999f, 0.001f)
        }

        val hideDown = world != null && (world.getBlockEntity(pos.down()) as? TankBlockEntity)?.let {
            !it.tank.isEmpty && it.tank.fluid.fluid == fluidStack.fluid && it.tank.fluidAmount >= it.tank.capacity
        } == true
        if (!hideDown) {
            renderVertices(bb, entry, NORMAL_DOWN, r, g, b, overlay, light, minU, minV, maxU, maxV, 0.001f, 0.999f, 0.001f, 0.001f, 0.001f, 0.001f, 0.999f, 0.999f)
        }
        val hideUp = p >= 0.998f && world != null && (world.getBlockEntity(pos.up()) as? TankBlockEntity)?.let {
            !it.tank.isEmpty && it.tank.fluid.fluid == fluidStack.fluid
        } == true
        if (!hideUp) {
            renderVertices(bb, entry, NORMAL_UP, r, g, b, overlay, light, minU, minV, maxU, maxV, 0.001f, 0.999f, p, p, 0.999f, 0.999f, 0.001f, 0.001f)
        }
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
        bb.vertex(entry, f, h, j).color(r, g, b, 1f).texture(maxU, minV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
        bb.vertex(entry, gX, h, k).color(r, g, b, 1f).texture(minU, minV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
        bb.vertex(entry, gX, i, l).color(r, g, b, 1f).texture(minU, maxV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
        bb.vertex(entry, f, i, m).color(r, g, b, 1f).texture(maxU, maxV).overlay(overlay).light(light).normal(entry, normal.x, normal.y, normal.z)
    }

    companion object {
        private val NORMAL_SOUTH = Direction.SOUTH.unitVector
        private val NORMAL_NORTH = Direction.NORTH.unitVector
        private val NORMAL_EAST = Direction.EAST.unitVector
        private val NORMAL_WEST = Direction.WEST.unitVector
        private val NORMAL_DOWN = Direction.DOWN.unitVector
        private val NORMAL_UP = Direction.UP.unitVector
    }

}
