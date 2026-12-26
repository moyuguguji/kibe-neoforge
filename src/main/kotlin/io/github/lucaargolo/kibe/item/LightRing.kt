package io.github.lucaargolo.kibe.item

import io.github.lucaargolo.kibe.block.BlockCompendium
import net.minecraft.item.BlockItem
import net.minecraft.item.ItemPlacementContext
import net.minecraft.item.ItemStack
import net.minecraft.item.ItemUsageContext
import net.minecraft.util.ActionResult
import net.minecraft.util.hit.BlockHitResult

class LightRing(settings: Settings): BlockItem(BlockCompendium.LIGHT_SOURCE, settings) {

    override fun useOnBlock(context: ItemUsageContext): ActionResult {
        val hitResult = BlockHitResult(context.hitPos, context.side, context.blockPos, context.hitsInsideBlock())
        val dummyContext = ItemPlacementContext(context.world, context.player, context.hand, ItemStack(this), hitResult)
        return this.place(dummyContext)
    }

    override fun getTranslationKey() = this.orCreateTranslationKey

}
