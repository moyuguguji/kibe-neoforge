package io.github.lucaargolo.kibe.client.model

import io.github.lucaargolo.kibe.block.BlockCompendium
import net.minecraft.block.BlockState
import net.minecraft.client.render.OverlayTexture
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.model.BakedModel
import net.minecraft.client.render.model.BakedQuad
import net.minecraft.client.texture.Sprite
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.random.Random
import net.minecraft.world.BlockRenderView
import net.neoforged.neoforge.client.ChunkRenderTypeSet
import net.neoforged.neoforge.client.model.BakedModelWrapper
import net.neoforged.neoforge.client.model.data.ModelData
import net.neoforged.neoforge.client.model.data.ModelProperty
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer
import java.util.concurrent.ConcurrentHashMap

class TankCustomModel(originalModel: BakedModel) : BakedModelWrapper<BakedModel>(originalModel) {

    private val quadCache = ConcurrentHashMap<Int, List<BakedQuad>>()

    override fun getModelData(
        level: BlockRenderView,
        pos: BlockPos,
        state: BlockState,
        modelData: ModelData
    ): ModelData {
        var mask = 0
        val mutable = BlockPos.Mutable()
        var bit = 0
        for (dx in -1..1) {
            for (dy in -1..1) {
                for (dz in -1..1) {
                    if (dx == 0 && dy == 0 && dz == 0) continue
                    mutable.set(pos.x + dx, pos.y + dy, pos.z + dz)
                    if (level.getBlockState(mutable).block == BlockCompendium.TANK) {
                        mask = mask or (1 shl bit)
                    }
                    bit++
                }
            }
        }
        return modelData.derive().with(CONNECTED_MASK, mask).build()
    }

    override fun getQuads(
        state: BlockState?,
        side: Direction?,
        rand: Random,
        extraData: ModelData,
        renderType: RenderLayer?
    ): List<BakedQuad> {
        if (side == null) return emptyList()
        if (renderType != null && renderType != RenderLayer.getCutoutMipped()) return emptyList()
        val mask = extraData.get(CONNECTED_MASK) ?: 0
        if (isTankAt(mask, side.offsetX, side.offsetY, side.offsetZ)) {
            return emptyList()
        }
        val up = side.getUp()
        val down = side.getDown()
        val left = side.getLeft()
        val right = side.getRight()

        val bl1 = !isTankAt(mask, up.offsetX, up.offsetY, up.offsetZ)
        val bl2 = !isTankAt(mask, down.offsetX, down.offsetY, down.offsetZ)
        val bl3 = !isTankAt(mask, left.offsetX, left.offsetY, left.offsetZ)
        val bl4 = !isTankAt(mask, right.offsetX, right.offsetY, right.offsetZ)

        val bl5 = !isTankAt(mask, up.offsetX + left.offsetX, up.offsetY + left.offsetY, up.offsetZ + left.offsetZ)
        val bl6 = !isTankAt(mask, up.offsetX + right.offsetX, up.offsetY + right.offsetY, up.offsetZ + right.offsetZ)
        val bl7 = !isTankAt(mask, down.offsetX + left.offsetX, down.offsetY + left.offsetY, down.offsetZ + left.offsetZ)
        val bl8 = !isTankAt(mask, down.offsetX + right.offsetX, down.offsetY + right.offsetY, down.offsetZ + right.offsetZ)

        var edgeMask = 0
        if (bl1) edgeMask = edgeMask or 1
        if (bl2) edgeMask = edgeMask or 2
        if (bl3) edgeMask = edgeMask or 4
        if (bl4) edgeMask = edgeMask or 8
        if (bl5) edgeMask = edgeMask or 16
        if (bl6) edgeMask = edgeMask or 32
        if (bl7) edgeMask = edgeMask or 64
        if (bl8) edgeMask = edgeMask or 128

        val cacheKey = (side.ordinal shl 8) or edgeMask
        return quadCache.computeIfAbsent(cacheKey) {
            buildSideQuads(side, particleSprite, bl1, bl2, bl3, bl4, bl5, bl6, bl7, bl8)
        }
    }

    override fun getRenderTypes(state: BlockState, rand: Random, data: ModelData): ChunkRenderTypeSet {
        return ChunkRenderTypeSet.of(RenderLayer.getCutoutMipped())
    }

    override fun useAmbientOcclusion(): Boolean = false
    override fun isSideLit(): Boolean = false

    override fun getQuads(state: BlockState?, side: Direction?, rand: Random): List<BakedQuad> {
        return getQuads(state, side, rand, ModelData.EMPTY, null)
    }

    fun getFullFrameQuads(): List<BakedQuad> {
        val result = ArrayList<BakedQuad>(48)
        for (side in Direction.entries) {
            val cacheKey = (side.ordinal shl 8) or 0xFF
            result.addAll(
                quadCache.computeIfAbsent(cacheKey) {
                    buildSideQuads(side, particleSprite, true, true, true, true, true, true, true, true)
                }
            )
        }
        return result
    }

    companion object {
        val CONNECTED_MASK: ModelProperty<Int> = ModelProperty()

        private fun bitIndex(dx: Int, dy: Int, dz: Int): Int {
            var raw = (dx + 1) * 9 + (dy + 1) * 3 + (dz + 1)
            if (raw > 13) raw -= 1
            return raw
        }

        private fun isTankAt(mask: Int, dx: Int, dy: Int, dz: Int): Boolean {
            if (dx == 0 && dy == 0 && dz == 0) return true
            return ((mask ushr bitIndex(dx, dy, dz)) and 1) != 0
        }

        private fun Direction.getLeft(): Direction = when (this) {
            Direction.NORTH -> Direction.WEST
            Direction.SOUTH -> Direction.EAST
            Direction.EAST -> Direction.NORTH
            Direction.WEST -> Direction.SOUTH
            Direction.UP, Direction.DOWN -> Direction.EAST
        }

        private fun Direction.getRight(): Direction = when (this) {
            Direction.NORTH -> Direction.EAST
            Direction.SOUTH -> Direction.WEST
            Direction.EAST -> Direction.SOUTH
            Direction.WEST -> Direction.NORTH
            Direction.UP, Direction.DOWN -> Direction.WEST
        }

        private fun Direction.getUp(): Direction = when (this) {
            Direction.UP -> Direction.NORTH
            Direction.DOWN -> Direction.SOUTH
            else -> Direction.UP
        }

        private fun Direction.getDown(): Direction = when (this) {
            Direction.UP -> Direction.SOUTH
            Direction.DOWN -> Direction.NORTH
            else -> Direction.DOWN
        }

        private fun buildSideQuads(
            side: Direction,
            sprite: Sprite,
            bl1: Boolean, bl2: Boolean, bl3: Boolean, bl4: Boolean,
            bl5: Boolean, bl6: Boolean, bl7: Boolean, bl8: Boolean
        ): List<BakedQuad> {
            val quads = ArrayList<BakedQuad>(8)
            val px = 1f / 16f
            val inv = 15f / 16f

            if (bl1) quads.add(bakeRect(side, sprite, px, inv, inv, 1f))   // UP bar
            if (bl2) quads.add(bakeRect(side, sprite, px, 0f, inv, px))    // DOWN bar
            if (bl3) quads.add(bakeRect(side, sprite, 0f, px, px, inv))    // LEFT bar
            if (bl4) quads.add(bakeRect(side, sprite, inv, px, 1f, inv))   // RIGHT bar

            if (bl1 || bl3 || bl5) quads.add(bakeRect(side, sprite, 0f, inv, px, 1f))   // UP_LEFT corner
            if (bl1 || bl4 || bl6) quads.add(bakeRect(side, sprite, inv, inv, 1f, 1f))  // UP_RIGHT corner
            if (bl2 || bl3 || bl7) quads.add(bakeRect(side, sprite, 0f, 0f, px, px))    // DOWN_LEFT corner
            if (bl2 || bl4 || bl8) quads.add(bakeRect(side, sprite, inv, 0f, 1f, px))   // DOWN_RIGHT corner

            return quads
        }

        /**
         * Bakes a unit-cube face rectangle on [side] where (u0, v0)..(u1, v1) are in [0, 1] face space:
         * u goes from left -> right, v goes from bottom -> top.
         */
        private fun bakeRect(
            side: Direction,
            sprite: Sprite,
            u0: Float,
            v0: Float,
            u1: Float,
            v1: Float
        ): BakedQuad {
            val baker = QuadBakingVertexConsumer()
            baker.setSprite(sprite)
            baker.setDirection(side)
            baker.setTintIndex(-1)
            baker.setShade(false)
            baker.setHasAmbientOcclusion(false)

            val normal = side.unitVector
            val su0 = sprite.getFrameU(u0)
            val su1 = sprite.getFrameU(u1)
            val sv0 = sprite.getFrameV(1f - v1)
            val sv1 = sprite.getFrameV(1f - v0)

            fun emitVertex(u: Float, v: Float, texU: Float, texV: Float) {
                val x: Float
                val y: Float
                val z: Float
                when (side) {
                    Direction.NORTH -> { x = 1f - u; y = v; z = 0f }
                    Direction.SOUTH -> { x = u; y = v; z = 1f }
                    Direction.WEST -> { x = 0f; y = v; z = u }
                    Direction.EAST -> { x = 1f; y = v; z = 1f - u }
                    Direction.UP -> { x = 1f - u; y = 1f; z = 1f - v }
                    Direction.DOWN -> { x = 1f - u; y = 0f; z = v }
                }
                baker.vertex(x, y, z)
                    .color(255, 255, 255, 255)
                    .texture(texU, texV)
                    .overlay(OverlayTexture.DEFAULT_UV)
                    .light(0)
                    .normal(normal.x, normal.y, normal.z)
            }

            // Counter-clockwise winding viewed from outside the face
            emitVertex(u0, v1, su0, sv0)
            emitVertex(u0, v0, su0, sv1)
            emitVertex(u1, v0, su1, sv1)
            emitVertex(u1, v1, su1, sv0)

            return baker.bakeQuad()
        }
    }

}
