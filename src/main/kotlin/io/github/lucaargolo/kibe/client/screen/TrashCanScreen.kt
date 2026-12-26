package io.github.lucaargolo.kibe.client.screen

import io.github.lucaargolo.kibe.menu.TrashCanScreenHandler
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.ingame.HandledScreen
import net.minecraft.entity.player.PlayerInventory
import net.minecraft.text.Text
import net.minecraft.util.Identifier

class TrashCanScreen(screenHandler: TrashCanScreenHandler, inventory: PlayerInventory, title: Text): HandledScreen<TrashCanScreenHandler>(screenHandler, inventory, title) {

    private val texture = Identifier.of("kibe:textures/gui/trash_can.png")

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        super.render(context, mouseX, mouseY, delta)
        drawMouseoverTooltip(context, mouseX, mouseY)
    }

    override fun drawForeground(context: DrawContext, mouseX: Int, mouseY: Int) {
        context.drawCenteredTextWithShadow(textRenderer, title.string, backgroundWidth / 2, 6, 0xFFFFFF)
        context.drawText(textRenderer, playerInventoryTitle, 8, backgroundHeight - 96 + 4, 0xFFFFFF, false)
    }

    override fun drawBackground(context: DrawContext, delta: Float, mouseX: Int, mouseY: Int) {
        context.drawTexture(texture, x, y, 0, 0, 176, 166)
    }

}
