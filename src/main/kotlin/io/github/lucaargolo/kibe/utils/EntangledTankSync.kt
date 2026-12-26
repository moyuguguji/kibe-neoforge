package io.github.lucaargolo.kibe.utils

import io.github.lucaargolo.kibe.data.state.EntangledTankState
import io.github.lucaargolo.kibe.network.SynchronizeDirtyTankStatesPacket
import net.minecraft.server.network.ServerPlayerEntity
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.event.server.ServerStoppedEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.network.PacketDistributor

object EntangledTankSync {

    fun initialize() {
        NeoForge.EVENT_BUS.addListener { _: ServerStoppedEvent ->
            EntangledTankState.SERVER_STATES.clear()
            EntangledTankState.ALL_TIME_PLAYER_REQUESTS.clear()
            EntangledTankState.SERVER_PLAYER_REQUESTS.clear()
        }
        NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerLoggedOutEvent ->
            val player = event.entity as? ServerPlayerEntity ?: return@addListener
            EntangledTankState.ALL_TIME_PLAYER_REQUESTS.remove(player)
            EntangledTankState.SERVER_PLAYER_REQUESTS.remove(player)
        }
        NeoForge.EVENT_BUS.addListener { event: ServerTickEvent.Post ->
            val server = event.server
            val iterator = EntangledTankState.SERVER_PLAYER_REQUESTS.entries.iterator()
            while (iterator.hasNext()) {
                val (player, requests) = iterator.next()
                if (player.isDisconnected) {
                    iterator.remove()
                    EntangledTankState.ALL_TIME_PLAYER_REQUESTS.remove(player)
                    continue
                }
                val finalMap = mutableMapOf<String, MutableMap<String, FluidStack>>()
                requests.forEach { pair ->
                    val key = pair.first
                    val colorCode = pair.second

                    val state = EntangledTankState.getExistingPersistentState(server.overworld, key)
                    val allTimeRequests = EntangledTankState.ALL_TIME_PLAYER_REQUESTS.getOrPut(player) { linkedSetOf() }
                    val isDirty = state != null && state.dirtyColors.contains(colorCode)
                    if (!allTimeRequests.contains(pair) || isDirty) {
                        allTimeRequests.add(pair)
                        val tank = state?.fluidInvMap?.get(colorCode)
                        val fluidStack = tank?.fluid?.copy() ?: FluidStack.EMPTY

                        val secondMap = finalMap.getOrPut(key) { mutableMapOf() }
                        secondMap[colorCode] = fluidStack
                    }
                }
                if (finalMap.isNotEmpty()) {
                    PacketDistributor.sendToPlayer(player, SynchronizeDirtyTankStatesPacket(finalMap))
                }
            }
            EntangledTankState.SERVER_STATES.values.forEach { it.dirtyColors.clear() }
        }
    }

}
