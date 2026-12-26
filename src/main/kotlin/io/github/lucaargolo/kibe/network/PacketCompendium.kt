package io.github.lucaargolo.kibe.network

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.block.EntangledTank
import io.github.lucaargolo.kibe.blockentity.ChunkLoaderBlockEntity
import io.github.lucaargolo.kibe.data.state.ChunkLoaderState
import io.github.lucaargolo.kibe.data.state.EntangledTankState
import io.github.lucaargolo.kibe.utils.EntangledChestAnimationState
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.state.property.Properties
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import net.neoforged.neoforge.network.handling.IPayloadContext
import thedarkcolour.kotlinforforge.neoforge.forge.MOD_BUS

object PacketCompendium {

    private const val MAX_INTERACT_DISTANCE_SQ = 64.0
    private const val MAX_ENABLED_CHUNKS = 25

    private fun isValidColorCode(colorCode: String): Boolean {
        if (colorCode.length != 8) return false
        return colorCode.all { it in '0'..'9' || it in 'a'..'f' }
    }

    fun initialize() {
        MOD_BUS.addListener(::onRegisterPayloads)
    }

    private fun onRegisterPayloads(event: RegisterPayloadHandlersEvent) {
        val registrar = event.registrar(KibeMod.MOD_ID).versioned("2")
        registrar.playToServer(ChunkPlayerCheckPacket.ID, ChunkPlayerCheckPacket.PACKET_CODEC, ::handleChunkPlayerCheck)
        registrar.playToServer(ChunkMapClickPacket.ID, ChunkMapClickPacket.PACKET_CODEC, ::handleChunkMapClick)
        registrar.playToServer(RequestDirtyTankStatesPacket.ID, RequestDirtyTankStatesPacket.PACKET_CODEC, ::handleRequestDirtyTankStates)
        registrar.playToClient(SynchronizeDirtyTankStatesPacket.ID, SynchronizeDirtyTankStatesPacket.PACKET_CODEC, ::handleSyncDirtyTankStates)
        registrar.playToClient(EntangledChestAnimationStatePacket.ID, EntangledChestAnimationStatePacket.PACKET_CODEC, ::handleChestAnimationState)
    }

    private fun handleChunkPlayerCheck(data: ChunkPlayerCheckPacket, context: IPayloadContext) {
        context.enqueueWork {
            val player = context.player() as? ServerPlayerEntity ?: return@enqueueWork
            val world = player.serverWorld
            if (!world.isChunkLoaded(data.pos) || player.squaredDistanceTo(data.pos.x + 0.5, data.pos.y + 0.5, data.pos.z + 0.5) > MAX_INTERACT_DISTANCE_SQ) {
                return@enqueueWork
            }
            val be = world.getBlockEntity(data.pos) as? ChunkLoaderBlockEntity ?: return@enqueueWork
            if (player.uuidAsString == be.ownerUUID || player.hasPermissionLevel(2)) {
                be.checkForOwner = !be.checkForOwner
                be.markDirtyAndSync()
            }
        }
    }

    private fun handleChunkMapClick(data: ChunkMapClickPacket, context: IPayloadContext) {
        if (data.x !in (-2..2) || data.z !in (-2..2)) return
        context.enqueueWork {
            val player = context.player() as? ServerPlayerEntity ?: return@enqueueWork
            val world = player.serverWorld
            if (!world.isChunkLoaded(data.pos) || player.squaredDistanceTo(data.pos.x + 0.5, data.pos.y + 0.5, data.pos.z + 0.5) > MAX_INTERACT_DISTANCE_SQ) {
                return@enqueueWork
            }
            val be = world.getBlockEntity(data.pos) as? ChunkLoaderBlockEntity ?: return@enqueueWork
            if (be.ownerUUID.isNotEmpty() && player.uuidAsString != be.ownerUUID && !player.hasPermissionLevel(2)) {
                return@enqueueWork
            }
            val chunkLoaderState = ChunkLoaderState.getPersistentState(player.server)
            val wasLoaded = chunkLoaderState.isLoaderActive(world, be.pos)
            if (wasLoaded) {
                chunkLoaderState.removePos(be.pos, world)
            }
            val target = Pair(data.x, data.z)
            if (be.enabledChunks.contains(target)) {
                be.enabledChunks.remove(target)
            } else if (be.enabledChunks.size < MAX_ENABLED_CHUNKS) {
                be.enabledChunks.add(target)
            }
            val state = world.getBlockState(be.pos)
            if (wasLoaded && state.contains(Properties.ENABLED) && state[Properties.ENABLED]) {
                chunkLoaderState.addPos(be.pos, world)
            }
            be.markDirtyAndSync()
        }
    }

    private fun handleRequestDirtyTankStates(data: RequestDirtyTankStatesPacket, context: IPayloadContext) {
        context.enqueueWork {
            val player = context.player() as? ServerPlayerEntity ?: return@enqueueWork
            val personalKey = "entangledtank-${player.uuid}"
            val filtered = LinkedHashSet<Pair<String, String>>()
            for (pair in data.set) {
                if (filtered.size >= RequestDirtyTankStatesPacket.MAX_REQUESTS) break
                val key = pair.first
                val colorCode = pair.second
                if ((key == EntangledTank.DEFAULT_KEY || key == personalKey) && isValidColorCode(colorCode)) {
                    filtered.add(pair)
                }
            }
            EntangledTankState.SERVER_PLAYER_REQUESTS[player] = filtered
        }
    }

    private fun handleSyncDirtyTankStates(data: SynchronizeDirtyTankStatesPacket, context: IPayloadContext) {
        context.enqueueWork {
            data.map.forEach { (key, map) ->
                val state = EntangledTankState.getOrCreateClientState(key)
                map.forEach { (colorCode, fluidStack) ->
                    state.getOrCreateInventory(colorCode).fluid = fluidStack.copy()
                }
            }
        }
    }

    private fun handleChestAnimationState(data: EntangledChestAnimationStatePacket, context: IPayloadContext) {
        context.enqueueWork {
            EntangledChestAnimationState.update(data.opened)
        }
    }

}
