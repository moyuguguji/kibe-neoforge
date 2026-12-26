package io.github.lucaargolo.kibe.client.screen

import io.github.lucaargolo.kibe.blockentity.ChunkLoaderBlockEntity
import io.github.lucaargolo.kibe.network.ChunkMapClickPacket
import io.github.lucaargolo.kibe.network.ChunkPlayerCheckPacket
import net.minecraft.block.MapColor
import net.minecraft.client.MinecraftClient
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.Screen
import net.minecraft.client.texture.NativeImage
import net.minecraft.client.texture.NativeImageBackedTexture
import net.minecraft.text.Text
import net.minecraft.util.Identifier
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.ChunkPos
import net.minecraft.world.Heightmap
import net.neoforged.neoforge.network.PacketDistributor

class ChunkLoaderScreen(be: ChunkLoaderBlockEntity): Screen(Text.translatable("screen.kibe.chunk_loader")) {

    private val chunkPos = ChunkPos(be.pos)
    val world = be.world!!
    val entity = be

    var identifier: Identifier? = null
    var notOwner = false

    private fun createImage() {
        val image = NativeImage(NativeImage.Format.RGBA, 256, 256, false)
        val mutablePos = BlockPos.Mutable()
        val minY = world.bottomY
        for (x in (chunkPos.startX - 32)..(chunkPos.endX + 32)) {
            for (z in (chunkPos.startZ - 32)..(chunkPos.endZ + 32)) {
                var color = MapColor.WHITE
                if (world.isChunkLoaded(x shr 4, z shr 4)) {
                    val topY = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1
                    if (topY >= minY) {
                        mutablePos.set(x, topY, z)
                        val state = world.getBlockState(mutablePos)
                        if (!state.isAir) {
                            color = state.getMapColor(world, mutablePos)
                        }
                    }
                }
                val red: Int = color.color shr 16 and 0xFF
                val green: Int = color.color shr 8 and 0xFF
                val blue: Int = color.color and 0xFF
                val out = (255 shl 24) or (blue shl 16) or (green shl 8) or red
                image.setColor(x - chunkPos.startX + 32, z - chunkPos.startZ + 32, out)
            }
        }

        val mc = MinecraftClient.getInstance()
        val texture = NativeImageBackedTexture(image)
        identifier = mc.textureManager.registerDynamicTexture("chunk_loader_minimap", texture)
    }

    private fun releaseTexture() {
        identifier?.let {
            (client ?: MinecraftClient.getInstance()).textureManager.destroyTexture(it)
            identifier = null
        }
    }

    override fun shouldPause() = false

    private val backgroundHeight = 116
    private val backgroundWidth = 94

    var x = 0
    var y = 0

    override fun close() {
        releaseTexture()
        super.close()
    }

    override fun removed() {
        releaseTexture()
        super.removed()
    }

    override fun init() {
        super.init()
        x = (width - backgroundWidth) / 2
        y = (height - backgroundHeight) / 2
    }

    private val texture = Identifier.of("kibe:textures/gui/chunk_loader.png")

    override fun renderBackground(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        this.renderInGameBackground(context)
        context.drawTexture(texture, x, y, 0, 0, backgroundWidth, backgroundHeight)
    }

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        super.render(context, mouseX, mouseY, delta)
        if (identifier == null) createImage()
        identifier?.let {
            context.drawTexture(it, x + 7, y + 28, 0, 0, 80, 80)
        }
        entity.enabledChunks.forEach {
            if (it.first in -2..2 && it.second in -2..2) {
                context.fill(x + 7 + ((it.first + 2) * 16), y + 28 + ((it.second + 2) * 16), x + 7 + ((it.first + 2) * 16) + 16, y + 28 + ((it.second + 2) * 16) + 16, -2147418368)
            }
        }
        if (entity.checkForOwner) {
            context.drawTexture(texture, x + 7, y + 18, 94, 0, 7, 7)
        }
        if (mouseX in (x + 7 until x + 87) && mouseY in (y + 28 until y + 108)) {
            val chunkX = (mouseX - (x + 7)) / 16
            val chunkZ = (mouseY - (y + 28)) / 16
            context.fill(x + 7 + (chunkX * 16), y + 28 + (chunkZ * 16), x + 7 + (chunkX * 16) + 16, y + 28 + (chunkZ * 16) + 16, -2130706433)
            val tooltip = mutableListOf<Text>()
            tooltip.add(Text.translatable("tooltip.kibe.chunk_at").append(Text.literal("${chunkPos.x + chunkX - 2}, ${chunkPos.z + chunkZ - 2}")))
            tooltip.add(Text.translatable("tooltip.kibe.forced").append(Text.translatable(if (entity.enabledChunks.contains(Pair(chunkX - 2, chunkZ - 2))) "tooltip.kibe.enabled" else "tooltip.kibe.disabled")))
            context.drawTooltip(textRenderer, tooltip, mouseX, mouseY)
        } else if (mouseX in (x + 7 until x + 14) && mouseY in (y + 18 until y + 25)) {
            context.fill(x + 7, y + 18, x + 14, y + 25, -2130706433)
            val tooltip = mutableListOf<Text>()
            tooltip.add(Text.translatable("tooltip.kibe.check_for_owner_status", if (entity.checkForOwner) Text.translatable("tooltip.kibe.enabled") else Text.translatable("tooltip.kibe.disabled")))
            if (notOwner) {
                tooltip.add(Text.translatable("tooltip.kibe.lore.not_owner"))
            } else {
                tooltip.add(Text.translatable("tooltip.kibe.lore.check_for_owner"))
            }
            context.drawTooltip(textRenderer, tooltip, mouseX, mouseY)
        } else {
            notOwner = false
        }
        context.drawText(textRenderer, title, x + 47 - textRenderer.getWidth(title) / 2, y + 6, 4210752, false)
        val toggle = Text.translatable("tooltip.kibe.check_for_owner")
        context.matrices.push()
        context.matrices.scale(0.5f, 0.5f, 0.5f)
        context.drawText(textRenderer, toggle, (x + 16) * 2, (y + 20) * 2, 4210752, false)
        context.matrices.pop()
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (mouseX.toInt() in (x + 7 until x + 87) && mouseY.toInt() in (y + 28 until y + 108)) {
            val cx = ((mouseX.toInt() - (x + 7)) / 16) - 2
            val cz = ((mouseY.toInt() - (y + 28)) / 16) - 2
            PacketDistributor.sendToServer(ChunkMapClickPacket(cx, cz, entity.pos))
            return true
        }
        if (mouseX.toInt() in (x + 7 until x + 14) && mouseY.toInt() in (y + 18 until y + 25)) {
            if (client?.player?.uuidAsString != entity.ownerUUID) {
                notOwner = true
            } else {
                PacketDistributor.sendToServer(ChunkPlayerCheckPacket(entity.pos))
            }
            return true
        }
        return super.mouseClicked(mouseX, mouseY, button)
    }

}
