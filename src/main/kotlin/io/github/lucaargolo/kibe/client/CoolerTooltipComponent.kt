package io.github.lucaargolo.kibe.client

import net.minecraft.client.font.TextRenderer
import net.minecraft.client.gui.tooltip.BundleTooltipComponent
import net.minecraft.component.type.BundleContentsComponent

class CoolerTooltipComponent(contents: BundleContentsComponent) : BundleTooltipComponent(contents) {

    override fun getWidth(textRenderer: TextRenderer?): Int {
        return 20
    }

    override fun getHeight(): Int {
        return 26
    }

}
