package io.github.lucaargolo.kibe.compat

import io.github.lucaargolo.kibe.item.CoolerBlockItem
import net.minecraft.item.ItemStack
import top.theillusivec4.curios.api.CuriosApi
import top.theillusivec4.curios.api.SlotContext
import top.theillusivec4.curios.api.type.capability.ICurioItem

class CurioCoolerBlockItem(settings: Settings) : CoolerBlockItem(settings), ICurioItem {

    init {
        CuriosApi.registerCurio(this, this)
    }

    override fun curioTick(slotContext: SlotContext, stack: ItemStack) {
        val entity = slotContext.entity()
        inventoryTick(stack, entity.world, entity, slotContext.index(), false)
    }

}
