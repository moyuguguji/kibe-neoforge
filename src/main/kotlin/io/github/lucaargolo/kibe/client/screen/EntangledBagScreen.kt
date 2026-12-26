package io.github.lucaargolo.kibe.client.screen

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import io.github.lucaargolo.kibe.menu.EntangledBagScreenHandler
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.ingame.HandledScreen
import net.minecraft.entity.player.PlayerInventory
import net.minecraft.text.Text
import net.minecraft.util.DyeColor
import net.minecraft.util.Identifier

class EntangledBagScreen(screenHandler: EntangledBagScreenHandler, inventory: PlayerInventory, title: Text): HandledScreen<EntangledBagScreenHandler>(screenHandler, inventory, title) {

    private val texture = Identifier.of("kibe:textures/gui/entangled_chest.png")

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        super.render(context, mouseX, mouseY, delta)
        drawRunes(context)
        drawMouseoverTooltip(context, mouseX, mouseY)
    }

    private fun drawRunes(context: DrawContext) {
        (handler.stack.get(ComponentTypeCompendium.RUNE_SET) ?: KibeMod.DEFAULT_RUNE_SET).forEachIndexed { idx, col ->
            context.drawTexture(texture, x + 91 + idx * 10, y + 5, col.id * 8, 167, 8, 10)
        }
    }

    override fun drawForeground(context: DrawContext, mouseX: Int, mouseY: Int) {
        context.drawText(textRenderer, title, 8, 6, 0xFFFFFF, false)
        context.drawText(textRenderer, playerInventoryTitle, 8, backgroundHeight - 96 + 4, 0xFFFFFF, false)
    }

    override fun drawBackground(context: DrawContext, delta: Float, mouseX: Int, mouseY: Int) {
        context.drawTexture(texture, x, y, 0, 0, 176, 166)
    }

    fun hasSameColors(array: Array<DyeColor>): Boolean {
        val runeSet = handler.stack.get(ComponentTypeCompendium.RUNE_SET) ?: KibeMod.DEFAULT_RUNE_SET
        if (array.size != runeSet.size) return false
        array.forEachIndexed { idx, col ->
            if (col != runeSet[idx]) return false
        }
        return true
    }

}
