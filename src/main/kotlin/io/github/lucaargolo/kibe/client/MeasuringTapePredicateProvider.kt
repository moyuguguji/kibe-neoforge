package io.github.lucaargolo.kibe.client

import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import net.minecraft.client.item.ClampedModelPredicateProvider
import net.minecraft.client.world.ClientWorld
import net.minecraft.entity.LivingEntity
import net.minecraft.item.ItemStack

class MeasuringTapePredicateProvider : ClampedModelPredicateProvider {

    override fun unclampedCall(stack: ItemStack, world: ClientWorld?, entity: LivingEntity?, seed: Int): Float {
        return if (stack.contains(ComponentTypeCompendium.MEASURING_FROM)) 1f else 0f
    }

}
