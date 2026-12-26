package io.github.lucaargolo.kibe.utils.helper

import io.github.lucaargolo.kibe.block.Spikes
import net.minecraft.entity.LivingEntity
import java.util.Collections
import java.util.IdentityHashMap

object SpikeHelper {

    private val set: MutableSet<LivingEntity> = Collections.newSetFromMap(IdentityHashMap())

    fun shouldCancelLootDrop(entity: LivingEntity) = set.contains(entity)

    fun setSpike(entity: LivingEntity, type: Spikes.Type?) {
        if (type == Spikes.Type.STONE || type == Spikes.Type.GOLD) {
            set.add(entity)
        } else {
            set.remove(entity)
        }
    }

}
