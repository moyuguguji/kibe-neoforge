package io.github.lucaargolo.kibe.blockentity

import net.minecraft.block.BlockState
import net.minecraft.block.entity.BlockEntity
import net.minecraft.registry.RegistryKey
import net.minecraft.state.property.Properties
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.ChunkPos
import net.minecraft.world.World

class DehumidifierBlockEntity(pos: BlockPos, state: BlockState): BlockEntity(BlockEntityCompendium.DEHUMIDIFIER, pos, state) {

    override fun setWorld(world: World) {
        super.setWorld(world)
        if (world.isClient) {
            setupDehumidifier(world.registryKey, ChunkPos(pos), this)
        }
    }

    override fun markRemoved() {
        world?.let { w ->
            if (w.isClient) {
                removeDehumidifier(w.registryKey, ChunkPos(pos), this)
            }
        }
        super.markRemoved()
    }

    companion object {

        private val activeDehumidifiers = linkedMapOf<RegistryKey<World>, LinkedHashMap<Long, LinkedHashSet<DehumidifierBlockEntity>>>()

        fun clearAll() {
            activeDehumidifiers.clear()
        }

        fun clearWorld(registryKey: RegistryKey<World>) {
            activeDehumidifiers.remove(registryKey)
        }

        fun setupDehumidifier(registryKey: RegistryKey<World>, center: ChunkPos, dehumidifier: DehumidifierBlockEntity) {
            val worldMap = activeDehumidifiers.getOrPut(registryKey) { linkedMapOf() }
            for (dx in -1..1) {
                for (dz in -1..1) {
                    worldMap.getOrPut(ChunkPos.toLong(center.x + dx, center.z + dz)) { linkedSetOf() }.add(dehumidifier)
                }
            }
        }

        fun removeDehumidifier(registryKey: RegistryKey<World>, center: ChunkPos, dehumidifier: DehumidifierBlockEntity) {
            val worldMap = activeDehumidifiers[registryKey] ?: return
            for (dx in -1..1) {
                for (dz in -1..1) {
                    val key = ChunkPos.toLong(center.x + dx, center.z + dz)
                    val set = worldMap[key] ?: continue
                    set.remove(dehumidifier)
                    if (set.isEmpty()) {
                        worldMap.remove(key)
                    }
                }
            }
            if (worldMap.isEmpty()) {
                activeDehumidifiers.remove(registryKey)
            }
        }

        fun isBeingDehumidified(registryKey: RegistryKey<World>, chunkX: Int, chunkZ: Int): Boolean {
            val worldMap = activeDehumidifiers[registryKey] ?: return false
            if (worldMap.isEmpty()) return false
            val key = ChunkPos.toLong(chunkX, chunkZ)
            val set = worldMap[key] ?: return false
            val iter = set.iterator()
            while (iter.hasNext()) {
                val dehumidifier = iter.next()
                if (!dehumidifier.isRemoved) {
                    if (dehumidifier.cachedState[Properties.ENABLED]) {
                        return true
                    }
                } else {
                    iter.remove()
                }
            }
            if (set.isEmpty()) {
                worldMap.remove(key)
            }
            return false
        }

        fun isBeingDehumidified(chunkPos: ChunkPos): Boolean {
            if (activeDehumidifiers.isEmpty()) return false
            for (worldMap in activeDehumidifiers.values) {
                val set = worldMap[chunkPos.toLong()] ?: continue
                if (set.any { !it.isRemoved && it.cachedState[Properties.ENABLED] }) {
                    return true
                }
            }
            return false
        }

    }

}
