package io.github.lucaargolo.kibe.client.screen

import com.mojang.blaze3d.systems.RenderSystem
import io.github.lucaargolo.kibe.client.ClientFluidHelper
import io.github.lucaargolo.kibe.menu.BlockGeneratorScreenHandler
import net.minecraft.block.Block
import net.minecraft.block.Blocks
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.ingame.HandledScreen
import net.minecraft.client.render.*
import net.minecraft.client.texture.Sprite
import net.minecraft.client.util.SpriteIdentifier
import net.minecraft.entity.player.PlayerInventory
import net.minecraft.fluid.Fluid
import net.minecraft.fluid.Fluids
import net.minecraft.item.ItemStack
import net.minecraft.registry.Registries
import net.minecraft.screen.PlayerScreenHandler
import net.minecraft.text.Text
import net.minecraft.util.Identifier
import net.minecraft.util.math.MathHelper

class BlockGeneratorScreen(handler: BlockGeneratorScreenHandler, inventory: PlayerInventory, title: Text): HandledScreen<BlockGeneratorScreenHandler>(handler, inventory, title) {

    private val texture = Identifier.of("kibe:textures/gui/block_generator.png")
    private val atlas = PlayerScreenHandler.BLOCK_ATLAS_TEXTURE
    private val displayStack: ItemStack by lazy { ItemStack(handler.entity.block) }

    override fun init() {
        backgroundHeight = 186
        super.init()
    }

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        super.render(context, mouseX, mouseY, delta)
        drawMouseoverTooltip(context, mouseX, mouseY)
    }

    override fun drawForeground(context: DrawContext, mouseX: Int, mouseY: Int) {
        context.drawText(textRenderer, title, 8, 6, 4210752, false)
        context.drawText(textRenderer, playerInventoryTitle, 8, backgroundHeight - 96 + 4, 4210752, false)
    }

    override fun drawBackground(context: DrawContext, delta: Float, mouseX: Int, mouseY: Int) {
        context.drawTexture(texture, x, y, 0, 0, 176, 186)
        context.drawItem(displayStack, x + 80, y + 18)

        handler.entity.lastRenderProgress = MathHelper.lerp(delta, handler.entity.lastRenderProgress, handler.entity.renderProgress)
        val barWidth = handler.entity.lastRenderProgress * 70f % 70f
        if (barWidth <= 0.01f) return

        context.draw()
        RenderSystem.setShader(GameRenderer::getPositionTexColorProgram)
        RenderSystem.setShaderTexture(0, atlas)
        if (handler.entity.block == Blocks.BASALT) {
            drawBlockBar(context, barWidth, Blocks.BLUE_ICE, true)
        } else {
            drawFluidBar(context, barWidth, Fluids.WATER, true)
        }
        drawFluidBar(context, barWidth, Fluids.LAVA, false)
    }

    private fun drawBlockBar(context: DrawContext, barWidth: Float, block: Block, left: Boolean) {
        val blockId = Registries.BLOCK.getId(block)
        val sprite = SpriteIdentifier(atlas, Identifier.of(blockId.namespace, "block/${blockId.path}")).sprite
        drawBar(context, barWidth, sprite, -1, left)
    }

    private fun drawFluidBar(context: DrawContext, barWidth: Float, fluid: Fluid, left: Boolean) {
        val sprite = ClientFluidHelper.getStillSprite(fluid, handler.entity.world, handler.entity.pos) ?: return
        val color = ClientFluidHelper.getTintColor(fluid, handler.entity.world, handler.entity.pos)
        drawBar(context, barWidth, sprite, color, left)
    }

    private fun drawBar(context: DrawContext, initialBar: Float, sprite: Sprite, color: Int, left: Boolean) {
        val du = sprite.maxU - sprite.minU
        val dv = sprite.maxV - sprite.minV
        if (du <= 0f || dv <= 0f) return
        val atlasWidth = sprite.contents.width / du
        val atlasHeight = sprite.contents.height / dv

        val r = (color shr 16 and 255) / 255f
        val g = (color shr 8 and 255) / 255f
        val b = (color and 255) / 255f
        val matrix = context.matrices.peek().positionMatrix
        val bufferBuilder = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR)

        var off = 0
        var bar = initialBar
        val v1 = sprite.maxV - 2f / atlasHeight

        while (bar > sprite.contents.width) {
            val x0 = if (left) x + 8f + off else x + 168f - off - 16f
            val x1 = x0 + 16f
            addQuad(bufferBuilder, matrix, x0, x1, y + 19f, y + 33f, sprite.minU, sprite.maxU, sprite.minV, v1, r, g, b)
            off += 16
            bar -= 16f
        }
        if (bar > 0.01f) {
            if (left) {
                val u1 = sprite.maxU - (16f - bar) / atlasWidth
                addQuad(bufferBuilder, matrix, x + 8f + off, x + 8f + off + bar, y + 19f, y + 33f, sprite.minU, u1, sprite.minV, v1, r, g, b)
            } else {
                val u0 = sprite.minU + (16f - bar) / atlasWidth
                addQuad(bufferBuilder, matrix, x + 168f - off - bar, x + 168f - off, y + 19f, y + 33f, u0, sprite.maxU, sprite.minV, v1, r, g, b)
            }
        }
        val built = bufferBuilder.endNullable()
        if (built != null) {
            BufferRenderer.drawWithGlobalProgram(built)
        }
    }

    private fun addQuad(bb: BufferBuilder, matrix: org.joml.Matrix4f, x0: Float, x1: Float, y0: Float, y1: Float, u0: Float, u1: Float, v0: Float, v1: Float, r: Float, g: Float, b: Float) {
        bb.vertex(matrix, x0, y1, 0f).texture(u0, v1).color(r, g, b, 1.0f)
        bb.vertex(matrix, x1, y1, 0f).texture(u1, v1).color(r, g, b, 1.0f)
        bb.vertex(matrix, x1, y0, 0f).texture(u1, v0).color(r, g, b, 1.0f)
        bb.vertex(matrix, x0, y0, 0f).texture(u0, v0).color(r, g, b, 1.0f)
    }

}
