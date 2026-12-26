package io.github.lucaargolo.kibe.client.screen

import com.mojang.blaze3d.systems.RenderSystem
import io.github.lucaargolo.kibe.client.ClientFluidHelper
import io.github.lucaargolo.kibe.menu.VacuumHopperScreenHandler
import io.github.lucaargolo.kibe.utils.helper.FluidHelper
import net.minecraft.client.MinecraftClient
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.ingame.HandledScreen
import net.minecraft.client.render.*
import net.minecraft.entity.player.PlayerInventory
import net.minecraft.screen.PlayerScreenHandler
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import net.minecraft.util.Identifier
import net.minecraft.util.math.BlockPos

class VacuumHopperScreen(screenHandler: VacuumHopperScreenHandler, inventory: PlayerInventory, title: Text): HandledScreen<VacuumHopperScreenHandler>(screenHandler, inventory, title) {

    private val texture = Identifier.of("kibe:textures/gui/vacuum_hopper.png")

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        super.render(context, mouseX, mouseY, delta)
        val total = handler.totalProcessingTicks
        val p = if (total > 0) ((handler.processingTicks / total.toFloat()) * 14f).toInt().coerceIn(0, 14) else 0
        if (p > 0) {
            context.drawTexture(texture, x + 120, y + 37, 184, 0, 8, p)
        }
        drawMouseoverTooltip(context, mouseX, mouseY)
        if (mouseX in (x + 100..x + 112) && mouseY in (y + 18..y + 70)) {
            val tank = handler.entity.tank
            val fluidStack = tank.fluid
            val stored = tank.fluidAmount
            val capacity = tank.capacity
            context.drawTooltip(
                textRenderer,
                listOf(
                    if (fluidStack.isEmpty) Text.translatable("tooltip.kibe.empty") else fluidStack.hoverName,
                    Text.literal("${FluidHelper.getMb(stored)} / $capacity mB").formatted(Formatting.GRAY)
                ),
                mouseX,
                mouseY
            )
        }
    }

    override fun drawForeground(context: DrawContext, mouseX: Int, mouseY: Int) {
        context.drawCenteredTextWithShadow(textRenderer, title.string, backgroundWidth / 2, 6, 0xFFFFFF)
        context.drawText(textRenderer, playerInventoryTitle, 8, backgroundHeight - 96 + 4, 0xFFFFFF, false)
    }

    override fun drawBackground(context: DrawContext, delta: Float, mouseX: Int, mouseY: Int) {
        context.drawTexture(texture, x, y, 0, 0, 176, 166)

        val tank = handler.entity.tank
        val fluidStack = tank.fluid
        val capacity = tank.capacity
        if (!fluidStack.isEmpty && capacity > 0) {
            context.draw()
            val oldShader = RenderSystem.getShader()
            RenderSystem.setShaderTexture(0, PlayerScreenHandler.BLOCK_ATLAS_TEXTURE)
            RenderSystem.setShader(GameRenderer::getPositionTexColorProgram)
            val mc = MinecraftClient.getInstance()
            val fluidPos = mc.player?.blockPos ?: BlockPos.ORIGIN
            val sprite = ClientFluidHelper.getStillSprite(fluidStack, mc.world, fluidPos)
            if (sprite != null) {
                val dv = sprite.maxV - sprite.minV
                if (dv > 0f) {
                    val fluidColor = ClientFluidHelper.getTintColor(fluidStack, mc.world, fluidPos)
                    val atlasHeight = sprite.contents.height / dv
                    val r = (fluidColor shr 16 and 255) / 255f
                    val g = (fluidColor shr 8 and 255) / 255f
                    val b = (fluidColor and 255) / 255f

                    val matrix = context.matrices.peek().positionMatrix
                    var remaining = ((fluidStack.amount / capacity.toFloat()) * 52f).coerceIn(0f, 52f)
                    val bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR)
                    var index = 0
                    while (remaining > 0.01f) {
                        val p = if (remaining > 16f) 16f else remaining
                        val bottomY = y + 70f - (index * 16f)
                        val topY = bottomY - p
                        val topV = sprite.maxV - ((sprite.contents.height - p) / atlasHeight)
                        bb.vertex(matrix, x + 100f, bottomY, 0f).texture(sprite.maxU, sprite.minV).color(r, g, b, 1f)
                        bb.vertex(matrix, x + 112f, bottomY, 0f).texture(sprite.minU, sprite.minV).color(r, g, b, 1f)
                        bb.vertex(matrix, x + 112f, topY, 0f).texture(sprite.minU, topV).color(r, g, b, 1f)
                        bb.vertex(matrix, x + 100f, topY, 0f).texture(sprite.maxU, topV).color(r, g, b, 1f)
                        remaining -= p
                        index++
                    }
                    val built = bb.endNullable()
                    if (built != null) {
                        BufferRenderer.drawWithGlobalProgram(built)
                    }
                }
            }
            RenderSystem.setShader { oldShader }
        }
        context.drawTexture(texture, x + 100, y + 18, 172, 0, 12, 52)
    }

}
