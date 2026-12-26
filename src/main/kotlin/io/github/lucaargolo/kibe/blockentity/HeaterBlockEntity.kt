package io.github.lucaargolo.kibe.blockentity

import net.minecraft.block.*
import net.minecraft.block.entity.BlockEntity
import net.minecraft.registry.RegistryKey
import net.minecraft.server.world.ServerWorld
import net.minecraft.state.property.Properties
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.ChunkPos
import net.minecraft.world.World

class HeaterBlockEntity(pos: BlockPos, state: BlockState): BlockEntity(BlockEntityCompendium.HEATER, pos, state) {

    private var tickCounter = 0

    override fun setWorld(world: World) {
        super.setWorld(world)
        (world as? ServerWorld)?.let {
            setupHeater(it, ChunkPos(pos), this)
        }
    }

    override fun markRemoved() {
        (world as? ServerWorld)?.let {
            removeHeater(it.registryKey, ChunkPos(pos), this)
        }
        super.markRemoved()
    }

    companion object {

        private val globalActiveHeater = linkedMapOf<RegistryKey<World>, LinkedHashMap<ChunkPos, LinkedHashSet<HeaterBlockEntity>>>()

        fun clearAll() {
            globalActiveHeater.clear()
        }

        fun clearWorld(registryKey: RegistryKey<World>) {
            globalActiveHeater.remove(registryKey)
        }

        fun setupHeater(world: ServerWorld, center: ChunkPos, lamp: HeaterBlockEntity) {
            val activeLamps = globalActiveHeater.getOrPut(world.registryKey) { linkedMapOf() }
            for (dx in -1..1) {
                for (dz in -1..1) {
                    activeLamps.getOrPut(ChunkPos(center.x + dx, center.z + dz)) { linkedSetOf() }.add(lamp)
                }
            }
        }

        fun removeHeater(registryKey: RegistryKey<World>, center: ChunkPos, lamp: HeaterBlockEntity) {
            val activeLamps = globalActiveHeater[registryKey] ?: return
            for (dx in -1..1) {
                for (dz in -1..1) {
                    val key = ChunkPos(center.x + dx, center.z + dz)
                    val set = activeLamps[key] ?: continue
                    set.remove(lamp)
                    if (set.isEmpty()) {
                        activeLamps.remove(key)
                    }
                }
            }
            if (activeLamps.isEmpty()) {
                globalActiveHeater.remove(registryKey)
            }
        }

        fun isBeingHeated(world: ServerWorld, chunkPos: ChunkPos): Boolean {
            val activeLamps = globalActiveHeater[world.registryKey] ?: return false
            val lampSet = activeLamps[chunkPos] ?: return false
            val lampSetIterator = lampSet.iterator()
            while (lampSetIterator.hasNext()) {
                val lamp = lampSetIterator.next()
                if (!lamp.isRemoved) {
                    if (lamp.cachedState[Properties.ENABLED]) {
                        return true
                    }
                } else {
                    lampSetIterator.remove()
                }
            }
            if (lampSet.isEmpty()) {
                activeLamps.remove(chunkPos)
            }
            return false
        }

        @Suppress("UNUSED_PARAMETER")
        fun tick(world: World, pos: BlockPos, state: BlockState, entity: HeaterBlockEntity) {
            if (world.isClient || !state[Properties.ENABLED]) return
            if (entity.tickCounter++ % 10 != 0) return

            val center = ChunkPos(pos)
            val startX = center.startX - 16
            val startZ = center.startZ - 16
            val minY = (pos.y - 6).coerceAtLeast(world.bottomY)
            val maxY = (pos.y + 6).coerceAtMost(world.topY - 1)
            val ySpan = (maxY - minY + 1).coerceAtLeast(1)
            val random = world.random
            val meltPos = BlockPos.Mutable()

            repeat(16) {
                val x = startX + random.nextInt(48)
                val y = minY + random.nextInt(ySpan)
                val z = startZ + random.nextInt(48)
                if (!world.isChunkLoaded(x shr 4, z shr 4)) return@repeat
                meltPos.set(x, y, z)
                val meltBlockState = world.getBlockState(meltPos)
                val meltBlock = meltBlockState.block
                if (meltBlock is IceBlock) {
                    if (world.dimension.ultrawarm) {
                        world.removeBlock(meltPos, false)
                    } else {
                        world.setBlockState(meltPos, Blocks.WATER.defaultState)
                        world.updateNeighbor(meltPos, Blocks.WATER, meltPos)
                    }
                } else if (meltBlock is SnowBlock) {
                    Block.dropStacks(meltBlockState, world, meltPos)
                    world.removeBlock(meltPos, false)
                }
            }
        }

    }

}
