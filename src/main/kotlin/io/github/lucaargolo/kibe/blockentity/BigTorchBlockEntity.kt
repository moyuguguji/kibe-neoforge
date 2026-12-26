package io.github.lucaargolo.kibe.blockentity

import io.github.lucaargolo.kibe.block.BlockCompendium
import io.github.lucaargolo.kibe.utils.SyncableBlockEntity
import net.minecraft.block.BlockState
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.inventory.Inventories
import net.minecraft.inventory.SidedInventory
import net.minecraft.item.ItemStack
import net.minecraft.item.Items
import net.minecraft.nbt.NbtCompound
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryWrapper.WrapperLookup
import net.minecraft.server.world.ServerWorld
import net.minecraft.state.property.Properties
import net.minecraft.util.collection.DefaultedList
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.ChunkPos
import net.minecraft.util.math.Direction
import net.minecraft.world.World
import kotlin.math.min
import kotlin.math.sqrt

class BigTorchBlockEntity(pos: BlockPos, state: BlockState): SyncableBlockEntity(BlockEntityCompendium.BIG_TORCH, pos, state), SidedInventory {

    var inventory: DefaultedList<ItemStack> = DefaultedList.ofSize(9, ItemStack.EMPTY)

    var torchPercentage = 0.0
    var chunkRadius = 0

    private var lastRegisteredChunks: Set<ChunkPos> = emptySet()
    var count = 0
    private var needsUpdate = true

    fun updateValues() {
        val currentWorld = world ?: return
        val state = currentWorld.getBlockState(pos)
        if (state.block != BlockCompendium.BIG_TORCH) return
        var torchQuantity = 0.0
        inventory.forEach { torchQuantity += it.count }
        torchPercentage = torchQuantity / (inventory.size * 64.0)
        val newRadius = min(sqrt(torchQuantity / 9).toInt(), 8)
        chunkRadius = newRadius
        if (currentWorld is ServerWorld) {
            val newChunks = computeSuppressedChunks(state)
            if (newChunks != lastRegisteredChunks) {
                if (lastRegisteredChunks.isNotEmpty()) {
                    removeSuppressedChunks(currentWorld.registryKey, pos, lastRegisteredChunks)
                }
                if (newChunks.isNotEmpty()) {
                    addSuppressedChunks(currentWorld.registryKey, pos, newChunks)
                }
                lastRegisteredChunks = newChunks
            }
        }
        if (state[Properties.LEVEL_8] != chunkRadius) {
            currentWorld.setBlockState(pos, state.with(Properties.LEVEL_8, chunkRadius))
        }
        needsUpdate = false
    }

    override fun markDirty() {
        needsUpdate = true
        super.markDirty()
    }

    override fun markRemoved() {
        (world as? ServerWorld)?.let {
            if (lastRegisteredChunks.isNotEmpty()) {
                removeSuppressedChunks(it.registryKey, pos, lastRegisteredChunks)
                lastRegisteredChunks = emptySet()
            }
        }
        super.markRemoved()
    }

    override fun writeNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        Inventories.writeNbt(tag, inventory, registryLookup)
    }

    override fun readNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        super.readNbt(tag, registryLookup)
        Inventories.readNbt(tag, inventory, registryLookup)
        needsUpdate = true
    }

    override fun writeClientNbt(tag: NbtCompound, registryLookup: WrapperLookup): NbtCompound {
        return tag.also { writeNbt(it, registryLookup) }
    }

    override fun readClientNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        readNbt(tag, registryLookup)
    }

    override fun size() = inventory.size

    override fun isEmpty() = inventory.all { it.isEmpty }

    override fun getStack(slot: Int) = inventory[slot]

    override fun removeStack(slot: Int, amount: Int): ItemStack {
        val result = Inventories.splitStack(inventory, slot, amount)
        if (!result.isEmpty) markDirty()
        return result
    }

    override fun removeStack(slot: Int): ItemStack {
        val result = Inventories.removeStack(this.inventory, slot)
        if (!result.isEmpty) markDirty()
        return result
    }

    override fun setStack(slot: Int, stack: ItemStack?) {
        val safe = stack ?: ItemStack.EMPTY
        inventory[slot] = safe
        if (safe.count > maxCountPerStack) {
            safe.count = maxCountPerStack
        }
        markDirty()
    }

    override fun clear() {
        inventory.clear()
        markDirty()
    }

    override fun canPlayerUse(player: PlayerEntity?): Boolean {
        return if (world?.getBlockEntity(pos) != this) {
            false
        } else {
            player != null && player.squaredDistanceTo(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5) <= 64.0
        }
    }

    override fun getAvailableSlots(side: Direction?) = SLOTS

    override fun canInsert(slot: Int, stack: ItemStack, dir: Direction?) = stack.item == Items.TORCH

    override fun canExtract(slot: Int, stack: ItemStack?, dir: Direction?) = true

    private fun computeSuppressedChunks(state: BlockState): Set<ChunkPos> {
        if (!state[Properties.ENABLED] || chunkRadius <= 0) return emptySet()
        val chunks = linkedSetOf<ChunkPos>()
        val centerChunk = ChunkPos(pos)
        // Inclusive range so radius >= 1 always protects the torch's own chunk symmetrically
        for (x in (centerChunk.x - chunkRadius)..(centerChunk.x + chunkRadius)) {
            for (z in (centerChunk.z - chunkRadius)..(centerChunk.z + chunkRadius)) {
                chunks.add(ChunkPos(x, z))
            }
        }
        return chunks
    }

    companion object {
        private val SLOTS = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8)
        // Reference-counted chunk suppression map so overlapping torches never erase each other
        private val suppressedChunkMap = linkedMapOf<RegistryKey<World>, MutableMap<ChunkPos, MutableSet<BlockPos>>>()
        @Volatile
        private var isException = false
        @Volatile
        var testingThread: Thread? = null
        @Volatile
        var isTesting = false

        fun tick(world: World, pos: BlockPos, state: BlockState, blockEntity: BigTorchBlockEntity) {
            if (world.isClient) return
            if (blockEntity.needsUpdate || blockEntity.count-- <= 0) {
                blockEntity.count = 40
                blockEntity.updateValues()
            }
        }

        fun setException(boolean: Boolean) {
            isException = boolean
        }

        fun clearAll() {
            suppressedChunkMap.clear()
            isException = false
            isTesting = false
            testingThread = null
        }

        fun clearWorld(registryKey: RegistryKey<World>) {
            suppressedChunkMap.remove(registryKey)
        }

        fun addSuppressedChunks(registryKey: RegistryKey<World>, torchPos: BlockPos, chunks: Set<ChunkPos>) {
            val worldMap = suppressedChunkMap.getOrPut(registryKey) { hashMapOf() }
            for (chunk in chunks) {
                worldMap.getOrPut(chunk) { hashSetOf() }.add(torchPos)
            }
        }

        fun removeSuppressedChunks(registryKey: RegistryKey<World>, torchPos: BlockPos, chunks: Set<ChunkPos>) {
            val worldMap = suppressedChunkMap[registryKey] ?: return
            for (chunk in chunks) {
                val refs = worldMap[chunk] ?: continue
                refs.remove(torchPos)
                if (refs.isEmpty()) {
                    worldMap.remove(chunk)
                }
            }
            if (worldMap.isEmpty()) {
                suppressedChunkMap.remove(registryKey)
            }
        }

        fun isChunkSuppressed(registryKey: RegistryKey<World>, chunkPos: ChunkPos): Boolean {
            if (isException) return false
            val worldMap = suppressedChunkMap[registryKey] ?: return false
            val refs = worldMap[chunkPos] ?: return false
            return refs.isNotEmpty()
        }
    }

}
