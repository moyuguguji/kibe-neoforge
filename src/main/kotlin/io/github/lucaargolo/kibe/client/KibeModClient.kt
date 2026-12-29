@file:Suppress("unused")

package io.github.lucaargolo.kibe.client

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.client.screen.ChunkLoaderScreen
import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import io.github.lucaargolo.kibe.effect.EffectCompendium
import io.github.lucaargolo.kibe.fluid.FluidCompendium
import io.github.lucaargolo.kibe.item.MeasuringTape
import io.github.lucaargolo.kibe.recipes.RecipeSerializerCompendium
import io.github.lucaargolo.kibe.recipes.RecipeTypeCompendium
import io.github.lucaargolo.kibe.utils.ClientHooks
import net.minecraft.client.MinecraftClient
import net.minecraft.client.render.*
import net.minecraft.client.render.model.BakedModel
import net.minecraft.client.util.BufferAllocator
import net.minecraft.client.util.ModelIdentifier
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.util.Identifier
import net.minecraft.util.hit.BlockHitResult
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Box
import net.minecraft.util.math.Direction
import net.neoforged.api.distmarker.Dist
import net.neoforged.fml.ModLoadingContext
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.client.gui.ConfigurationScreen
import net.neoforged.neoforge.client.gui.IConfigScreenFactory

@Mod(value = KibeMod.MOD_ID, dist = [Dist.CLIENT])
object KibeModClient {

    var immediate = VertexConsumerProvider.immediate(BufferAllocator(1024))
    private val WHITE_CONCRETE_TEXTURE = Identifier.ofVanilla("textures/block/white_concrete.png")
    private val NORMAL_SOUTH = Direction.SOUTH.unitVector
    private val NORMAL_NORTH = Direction.NORTH.unitVector
    private val NORMAL_WEST = Direction.WEST.unitVector
    private val NORMAL_EAST = Direction.EAST.unitVector
    private val NORMAL_UP = Direction.UP.unitVector
    private val NORMAL_DOWN = Direction.DOWN.unitVector

    init {
        initClientHooks()
        RecipeSerializerCompendium.initializeClient()
        RecipeTypeCompendium.initializeClient()
        FluidCompendium.initializeClient()
        ComponentTypeCompendium.initializeClient()
        EffectCompendium.initializeClient()
        KibeClientRegistry.initialize()
        KibeClientEvents.initialize()
        ModLoadingContext.get().registerExtensionPoint(IConfigScreenFactory::class.java) {
            IConfigScreenFactory { container, parent -> ConfigurationScreen(container, parent) }
        }
    }

    private fun initClientHooks() {
        ClientHooks.openChunkLoaderScreen = { be ->
            MinecraftClient.getInstance().setScreen(ChunkLoaderScreen(be))
        }
        ClientHooks.requestBlockRenderUpdate = { world, pos, state ->
            MinecraftClient.getInstance().worldRenderer.updateBlock(world, pos, state, state, 0)
        }
        ClientHooks.tickMeasuringTape = { stack ->
            val client = MinecraftClient.getInstance()
            val player = client.player
            val pos = (client.crosshairTarget as? BlockHitResult)?.blockPos
            if (player != null && pos != null) {
                val measuringFrom = MeasuringTape.measuringFrom(stack)
                val measuringTo = MeasuringTape.measuringTo(stack)
                if (measuringFrom != null) {
                    MeasuringTape.finishMeasuring(measuringFrom, measuringTo, player, pos, null)
                }
            }
        }
        ClientHooks.isClientMainThread = {
            MinecraftClient.getInstance().isOnThread
        }
        ClientHooks.isIntegratedServerMainThread = {
            val client = MinecraftClient.getInstance()
            client.isIntegratedServerRunning && client.server?.isOnThread == true
        }
        ClientHooks.getIntegratedServerOverworld = {
            MinecraftClient.getInstance().server?.overworld
        }
    }

    fun bakedModel(identifier: Identifier): BakedModel? {
        val modelId = ModelIdentifier.standalone(identifier)
        val manager = MinecraftClient.getInstance().bakedModelManager
        val model = manager.getModel(modelId)
        return if (model != manager.missingModel) model else null
    }

    fun drawMeasuringTapeOverlay(matrixStack: MatrixStack): Boolean {
        val client = MinecraftClient.getInstance()
        val player = client.player ?: return false
        val camera = client.gameRenderer.camera
        if (!camera.isReady) return false
        val target = client.crosshairTarget as? BlockHitResult
        val world = player.world
        var drewAny = false
        for (stack in arrayOf(player.mainHandStack, player.offHandStack)) {
            val measuringFrom = MeasuringTape.measuringFrom(stack)
            val measuringTo = MeasuringTape.measuringTo(stack)
            if (measuringFrom != null && world.registryKey.value == measuringFrom.first) {
                val fromPos = measuringFrom.second
                val toPos = measuringTo?.second ?: target?.blockPos ?: continue
                val color = if (measuringTo?.second == null) 0x0000FF else 0xFFFF00
                val box = getDrawBox(fromPos, toPos)
                val r = ((color shr 16) and 0xFF) / 255f
                val g = ((color shr 8) and 0xFF) / 255f
                val b = (color and 0xFF) / 255f
                matrixStack.push()
                matrixStack.translate(fromPos.x - camera.pos.x, fromPos.y - camera.pos.y, fromPos.z - camera.pos.z)
                WorldRenderer.drawBox(matrixStack, immediate.getBuffer(RenderLayer.getLines()), box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, r, g, b, 1f)
                drawBox(immediate.getBuffer(RenderLayer.getEntityTranslucent(WHITE_CONCRETE_TEXTURE)), matrixStack, box.minX.toFloat(), box.minY.toFloat(), box.minZ.toFloat(), box.maxX.toFloat(), box.maxY.toFloat(), box.maxZ.toFloat(), r, g, b, 0.3f)
                matrixStack.pop()
                drewAny = true
            }
        }
        return drewAny
    }

    fun getDrawBox(fromPos: BlockPos, toPos: BlockPos): Box {
        var startX = 0.0
        var startY = 0.0
        var startZ = 0.0
        var sizeX = 1.0 - (fromPos.x - toPos.x)
        var sizeY = 1.0 - (fromPos.y - toPos.y)
        var sizeZ = 1.0 - (fromPos.z - toPos.z)
        if (sizeX < 1.0) {
            startX = 1.0
            sizeX -= 1.0
        }
        if (sizeY < 1.0) {
            startY = 1.0
            sizeY -= 1.0
        }
        if (sizeZ < 1.0) {
            startZ = 1.0
            sizeZ -= 1.0
        }

        return Box(startX, startY, startZ, sizeX, sizeY, sizeZ).expand(0.01)
    }

    fun drawBox(vertexConsumer: VertexConsumer?, matrixStack: MatrixStack, x1: Float, y1: Float, z1: Float, x2: Float, y2: Float, z2: Float, red: Float, green: Float, blue: Float, alpha: Float) {
        if (vertexConsumer == null) return
        val entry = matrixStack.peek()
        val pose = entry.positionMatrix

        // South (+Z)
        vertexConsumer.vertex(pose, x2, y1, z2).color(red, green, blue, alpha).texture(1f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_SOUTH.x, NORMAL_SOUTH.y, NORMAL_SOUTH.z)
        vertexConsumer.vertex(pose, x2, y2, z2).color(red, green, blue, alpha).texture(1f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_SOUTH.x, NORMAL_SOUTH.y, NORMAL_SOUTH.z)
        vertexConsumer.vertex(pose, x1, y2, z2).color(red, green, blue, alpha).texture(0f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_SOUTH.x, NORMAL_SOUTH.y, NORMAL_SOUTH.z)
        vertexConsumer.vertex(pose, x1, y1, z2).color(red, green, blue, alpha).texture(0f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_SOUTH.x, NORMAL_SOUTH.y, NORMAL_SOUTH.z)

        // North (-Z)
        vertexConsumer.vertex(pose, x1, y1, z1).color(red, green, blue, alpha).texture(0f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_NORTH.x, NORMAL_NORTH.y, NORMAL_NORTH.z)
        vertexConsumer.vertex(pose, x1, y2, z1).color(red, green, blue, alpha).texture(0f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_NORTH.x, NORMAL_NORTH.y, NORMAL_NORTH.z)
        vertexConsumer.vertex(pose, x2, y2, z1).color(red, green, blue, alpha).texture(1f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_NORTH.x, NORMAL_NORTH.y, NORMAL_NORTH.z)
        vertexConsumer.vertex(pose, x2, y1, z1).color(red, green, blue, alpha).texture(1f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_NORTH.x, NORMAL_NORTH.y, NORMAL_NORTH.z)

        // West (-X)
        vertexConsumer.vertex(pose, x1, y1, z2).color(red, green, blue, alpha).texture(0f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_WEST.x, NORMAL_WEST.y, NORMAL_WEST.z)
        vertexConsumer.vertex(pose, x1, y2, z2).color(red, green, blue, alpha).texture(0f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_WEST.x, NORMAL_WEST.y, NORMAL_WEST.z)
        vertexConsumer.vertex(pose, x1, y2, z1).color(red, green, blue, alpha).texture(1f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_WEST.x, NORMAL_WEST.y, NORMAL_WEST.z)
        vertexConsumer.vertex(pose, x1, y1, z1).color(red, green, blue, alpha).texture(1f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_WEST.x, NORMAL_WEST.y, NORMAL_WEST.z)

        // East (+X)
        vertexConsumer.vertex(pose, x2, y2, z1).color(red, green, blue, alpha).texture(0f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_EAST.x, NORMAL_EAST.y, NORMAL_EAST.z)
        vertexConsumer.vertex(pose, x2, y2, z2).color(red, green, blue, alpha).texture(0f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_EAST.x, NORMAL_EAST.y, NORMAL_EAST.z)
        vertexConsumer.vertex(pose, x2, y1, z2).color(red, green, blue, alpha).texture(1f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_EAST.x, NORMAL_EAST.y, NORMAL_EAST.z)
        vertexConsumer.vertex(pose, x2, y1, z1).color(red, green, blue, alpha).texture(1f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_EAST.x, NORMAL_EAST.y, NORMAL_EAST.z)

        // Up (+Y)
        vertexConsumer.vertex(pose, x1, y2, z2).color(red, green, blue, alpha).texture(0f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_UP.x, NORMAL_UP.y, NORMAL_UP.z)
        vertexConsumer.vertex(pose, x2, y2, z2).color(red, green, blue, alpha).texture(0f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_UP.x, NORMAL_UP.y, NORMAL_UP.z)
        vertexConsumer.vertex(pose, x2, y2, z1).color(red, green, blue, alpha).texture(1f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_UP.x, NORMAL_UP.y, NORMAL_UP.z)
        vertexConsumer.vertex(pose, x1, y2, z1).color(red, green, blue, alpha).texture(1f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_UP.x, NORMAL_UP.y, NORMAL_UP.z)

        // Down (-Y)
        vertexConsumer.vertex(pose, x1, y1, z2).color(red, green, blue, alpha).texture(0f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_DOWN.x, NORMAL_DOWN.y, NORMAL_DOWN.z)
        vertexConsumer.vertex(pose, x1, y1, z1).color(red, green, blue, alpha).texture(0f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_DOWN.x, NORMAL_DOWN.y, NORMAL_DOWN.z)
        vertexConsumer.vertex(pose, x2, y1, z1).color(red, green, blue, alpha).texture(1f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_DOWN.x, NORMAL_DOWN.y, NORMAL_DOWN.z)
        vertexConsumer.vertex(pose, x2, y1, z2).color(red, green, blue, alpha).texture(1f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, NORMAL_DOWN.x, NORMAL_DOWN.y, NORMAL_DOWN.z)
    }

}
