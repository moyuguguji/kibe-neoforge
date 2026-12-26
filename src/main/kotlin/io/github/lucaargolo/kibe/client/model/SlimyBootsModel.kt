package io.github.lucaargolo.kibe.client.model

import io.github.lucaargolo.kibe.client.KibeModClient
import io.github.lucaargolo.kibe.enchantment.EnchantmentCompendium
import io.github.lucaargolo.kibe.utils.ModIdentifier
import net.minecraft.client.render.model.BakedModel
import net.minecraft.item.ItemStack
import net.neoforged.neoforge.client.model.BakedModelWrapper
import kotlin.jvm.optionals.getOrNull

class SlimyBootsModel(wrapped: BakedModel): BakedModelWrapper<BakedModel>(wrapped) {

    override fun getRenderPasses(itemStack: ItemStack, fabulous: Boolean): List<BakedModel> {
        val isSlimy = itemStack.enchantments.enchantments.any {
            it.key?.getOrNull() == EnchantmentCompendium.SLIMY
        }
        if (isSlimy) {
            val overlay = KibeModClient.bakedModel(SLIMY_OVERLAY_ID)
            if (overlay != null) {
                return listOf(originalModel, overlay)
            }
        }
        return listOf(originalModel)
    }

    companion object {
        private val SLIMY_OVERLAY_ID = ModIdentifier.of("item/slimy_boots_overlay")
    }

}
