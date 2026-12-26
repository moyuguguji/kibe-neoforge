package io.github.lucaargolo.kibe.data.state

import io.github.lucaargolo.kibe.utils.helper.FluidHelper
import net.minecraft.nbt.NbtCompound
import net.minecraft.registry.RegistryWrapper
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.server.world.ServerWorld
import net.minecraft.world.PersistentState
import net.neoforged.neoforge.fluids.FluidType
import net.neoforged.neoforge.fluids.capability.templates.FluidTank

class EntangledTankState(val world: ServerWorld?, val key: String): PersistentState() {

    var dirtyColors = linkedSetOf<String>()
    var fluidInvMap = mutableMapOf<String, FluidTank>()

    init {
        if (world != null) {
            SERVER_STATES[key] = this
        }
    }

    fun markDirty(colorCode: String) {
        if (world != null) {
            dirtyColors.add(colorCode)
            super.markDirty()
        }
    }

    fun getOrCreateInventory(colorCode: String): FluidTank {
        return fluidInvMap.computeIfAbsent(colorCode) {
            object : FluidTank(CAPACITY_MB) {
                override fun onContentsChanged() {
                    markDirty(colorCode)
                }
            }
        }
    }

    override fun writeNbt(tag: NbtCompound, registryLookup: RegistryWrapper.WrapperLookup): NbtCompound {
        fluidInvMap.forEach { (colorCode, tank) ->
            tag.put(colorCode, FluidHelper.writeTank(NbtCompound(), tank, registryLookup))
        }
        return tag
    }

    companion object {

        const val CAPACITY_MB = FluidType.BUCKET_VOLUME * 16

        val SERVER_STATES = linkedMapOf<String, EntangledTankState>()
        val CLIENT_STATES = linkedMapOf<String, EntangledTankState>()

        val ALL_TIME_PLAYER_REQUESTS = linkedMapOf<ServerPlayerEntity, LinkedHashSet<Pair<String, String>>>()
        val SERVER_PLAYER_REQUESTS = linkedMapOf<ServerPlayerEntity, LinkedHashSet<Pair<String, String>>>()

        var PAST_CLIENT_PLAYER_REQUESTS = linkedSetOf<Pair<String, String>>()
        var CURRENT_CLIENT_PLAYER_REQUESTS = linkedSetOf<Pair<String, String>>()

        fun getOrCreateClientState(key: String): EntangledTankState {
            CLIENT_STATES[key]?.let { return it }
            return EntangledTankState(null, key).also { CLIENT_STATES[key] = it }
        }

        fun getExistingPersistentState(world: ServerWorld, key: String): EntangledTankState? {
            return world.server.overworld.persistentStateManager.get(getPersistentStateType(world, key), key)
        }

        fun getPersistentState(world: ServerWorld, key: String): EntangledTankState {
            return world.server.overworld.persistentStateManager.getOrCreate(getPersistentStateType(world, key), key)
        }

        fun getPersistentStateType(world: ServerWorld?, key: String): Type<EntangledTankState> {
            return Type(
                { EntangledTankState(world, key) },
                { tag, lookup ->
                    val state = EntangledTankState(world, key)
                    tag.keys.forEach {
                        FluidHelper.readTank(tag.getCompound(it), state.getOrCreateInventory(it), lookup)
                    }
                    state
                },
                null
            )
        }

    }

}
