package io.github.lucaargolo.kibe.data.state

import io.github.lucaargolo.kibe.block.ChunkLoader
import io.github.lucaargolo.kibe.blockentity.ChunkLoaderBlockEntity
import net.minecraft.nbt.NbtCompound
import net.minecraft.registry.RegistryKey
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.RegistryWrapper
import net.minecraft.server.MinecraftServer
import net.minecraft.server.world.ServerWorld
import net.minecraft.util.Identifier
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.ChunkPos
import net.minecraft.world.PersistentState
import net.minecraft.world.World
import java.util.*

class ChunkLoaderState(val server: MinecraftServer): PersistentState() {

    private var chunkReferenceMap: MutableMap<RegistryKey<World>, MutableMap<ChunkPos, MutableSet<BlockPos>>> = mutableMapOf()

    var loadedChunkMap: MutableMap<RegistryKey<World>, MutableList<BlockPos>> = mutableMapOf()
    var loadersPerUUID: MutableMap<String, Int> = mutableMapOf()

    fun getLoaded(uuid: UUID) = loadersPerUUID.getOrDefault(uuid.toString(), 0)

    fun isLoaderActive(world: ServerWorld, pos: BlockPos): Boolean {
        return loadedChunkMap[world.registryKey]?.contains(pos) == true
    }

    fun isItBeingChunkLoaded(world: ServerWorld, chunkPos: ChunkPos): Boolean {
        val refs = chunkReferenceMap[world.registryKey]?.get(chunkPos)
        return refs != null && refs.isNotEmpty()
    }

    private fun setChunksForced(world: ServerWorld, blockEntity: ChunkLoaderBlockEntity, bool: Boolean) {
        if (bool) {
            loadersPerUUID[blockEntity.ownerUUID] = loadersPerUUID.getOrDefault(blockEntity.ownerUUID, 0) + 1
        } else {
            val current = loadersPerUUID.getOrDefault(blockEntity.ownerUUID, 0)
            loadersPerUUID[blockEntity.ownerUUID] = (current - 1).coerceAtLeast(0)
        }
        val centerChunkPos = ChunkPos(blockEntity.pos)
        val worldChunkReferenceMap = chunkReferenceMap.getOrPut(world.registryKey) { mutableMapOf() }
        blockEntity.enabledChunks.forEach { chunkOffset ->
            if (chunkOffset.first !in -2..2 || chunkOffset.second !in -2..2) return@forEach
            val chunkPos = ChunkPos(centerChunkPos.x + chunkOffset.first, centerChunkPos.z + chunkOffset.second)
            if (bool) {
                val chunkReference = worldChunkReferenceMap.getOrPut(chunkPos) { linkedSetOf() }
                chunkReference.add(blockEntity.pos)
                world.chunkManager.setChunkForced(chunkPos, true)
            } else {
                val chunkReference = worldChunkReferenceMap[chunkPos]
                if (chunkReference != null) {
                    chunkReference.remove(blockEntity.pos)
                    val chunkReferenceIterator = chunkReference.iterator()
                    var foundOtherLoader = false
                    while (chunkReferenceIterator.hasNext()) {
                        val referencePos = chunkReferenceIterator.next()
                        val referenceBlockEntity = world.getBlockEntity(referencePos) as? ChunkLoaderBlockEntity
                        if (referenceBlockEntity != null && !referenceBlockEntity.isRemoved && referenceBlockEntity != blockEntity) {
                            foundOtherLoader = true
                        } else {
                            chunkReferenceIterator.remove()
                        }
                    }
                    if (!foundOtherLoader) {
                        worldChunkReferenceMap.remove(chunkPos)
                        world.chunkManager.setChunkForced(chunkPos, false)
                    }
                } else {
                    world.chunkManager.setChunkForced(chunkPos, false)
                }
            }
        }
    }

    fun removePos(pos: BlockPos, world: ServerWorld) {
        val blockEntity = world.getBlockEntity(pos) as? ChunkLoaderBlockEntity
        loadedChunkMap[world.registryKey]?.let { list ->
            if (list.remove(pos)) {
                if (blockEntity != null) {
                    setChunksForced(world, blockEntity, false)
                } else {
                    // Fallback cleanup if BE is already gone
                    val worldRefs = chunkReferenceMap[world.registryKey]
                    val iter = worldRefs?.entries?.iterator()
                    while (iter != null && iter.hasNext()) {
                        val entry = iter.next()
                        if (entry.value.remove(pos) && entry.value.isEmpty()) {
                            iter.remove()
                            world.chunkManager.setChunkForced(entry.key, false)
                        }
                    }
                }
                markDirty()
            }
        }
    }

    fun addPos(pos: BlockPos, world: ServerWorld) {
        val blockEntity = world.getBlockEntity(pos) as? ChunkLoaderBlockEntity ?: return
        val list = loadedChunkMap.getOrPut(world.registryKey) { mutableListOf() }
        if (!list.contains(pos)) {
            list.add(pos)
            setChunksForced(world, blockEntity, true)
            markDirty()
        }
    }

    override fun writeNbt(tag: NbtCompound, registryLookup: RegistryWrapper.WrapperLookup?): NbtCompound {
        loadedChunkMap.keys.forEach { dim ->
            val positions = loadedChunkMap[dim] ?: return@forEach
            val longArray = LongArray(positions.size)
            positions.forEachIndexed { idx, pos ->
                longArray[idx] = pos.asLong()
            }
            tag.putLongArray(dim.value.toString(), longArray)
        }
        return tag
    }

    companion object {

        const val NAME = "kibe_chunk_loaders"

        fun getPersistentState(server: MinecraftServer): ChunkLoaderState {
            return server.overworld.persistentStateManager.getOrCreate(getPersistentStateType(server), NAME)
        }

        fun getPersistentStateType(server: MinecraftServer): Type<ChunkLoaderState> {
            return Type(
                { ChunkLoaderState(server) },
                { tag, _ ->
                    val state = ChunkLoaderState(server)
                    state.loadedChunkMap = mutableMapOf()
                    tag.keys.forEach { key ->
                        val registryKey = RegistryKey.of(RegistryKeys.WORLD, Identifier.of(key))
                        val world = server.getWorld(registryKey)
                        world?.let { _ ->
                            val list = mutableListOf<BlockPos>()
                            state.loadedChunkMap[registryKey] = list
                            val nbtList = tag.getLongArray(key)
                            nbtList.forEach { packed ->
                                val blockPos = BlockPos.fromLong(packed)
                                val blockState = world.getBlockState(blockPos)
                                if (blockState.block is ChunkLoader) {
                                    list.add(blockPos)
                                    val blockEntity = world.getBlockEntity(blockPos) as? ChunkLoaderBlockEntity
                                    blockEntity?.let { state.setChunksForced(world, it, true) }
                                }
                            }
                        }
                    }
                    return@Type state
                },
                null
            )
        }
    }

}
