package io.github.lucaargolo.kibe.utils

import io.github.lucaargolo.kibe.block.EntangledChest
import io.github.lucaargolo.kibe.menu.EntangledBagScreenHandler
import io.github.lucaargolo.kibe.menu.EntangledChestScreenHandler
import io.github.lucaargolo.kibe.network.EntangledChestAnimationStatePacket
import net.minecraft.server.MinecraftServer
import net.minecraft.server.network.ServerPlayerEntity
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.event.server.ServerStoppedEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import net.neoforged.neoforge.network.PacketDistributor
import java.util.*

object EntangledChestOpenState {

    private val map = mutableMapOf<Pair<String, String>, MutableSet<UUID>>()

    fun clearAll() {
        map.clear()
    }

    fun open(player: ServerPlayerEntity, key: String, colorCode: String) {
        map.getOrPut(Pair(key, colorCode)) { mutableSetOf() }.add(player.uuid)
        syncAll(player.server)
    }

    fun close(player: ServerPlayerEntity, key: String, colorCode: String) {
        val pair = Pair(key, colorCode)
        val set = map[pair] ?: return
        if (set.remove(player.uuid)) {
            if (set.isEmpty()) {
                map.remove(pair)
            }
            syncAll(player.server)
        }
    }

    fun initialize() {
        NeoForge.EVENT_BUS.addListener { _: ServerStoppedEvent ->
            map.clear()
        }
        NeoForge.EVENT_BUS.addListener { event: ServerTickEvent.Post ->
            tick(event.server)
        }
        NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerLoggedInEvent ->
            val player = event.entity as? ServerPlayerEntity ?: return@addListener
            sendFiltered(player)
        }
    }

    private fun sendFiltered(player: ServerPlayerEntity) {
        val personalKey = "entangledchest-${player.uuid}"
        val visible = map.keys.filterTo(linkedSetOf()) { (key, _) ->
            key == EntangledChest.DEFAULT_KEY || key == personalKey
        }
        PacketDistributor.sendToPlayer(player, EntangledChestAnimationStatePacket(visible))
    }

    private fun syncAll(server: MinecraftServer) {
        server.playerManager.playerList.forEach { player ->
            sendFiltered(player)
        }
    }

    private fun tick(server: MinecraftServer) {
        val iterator = map.iterator()
        var isDirty = false
        while (iterator.hasNext()) {
            val next = iterator.next()
            var isValid = false
            next.value.removeIf { uuid ->
                val player = server.playerManager.getPlayer(uuid)
                if (player == null) {
                    true
                } else {
                    val menu = player.currentScreenHandler
                    val active = (menu is EntangledChestScreenHandler && menu.entity.key == next.key.first && menu.entity.colorCode == next.key.second) ||
                        (menu is EntangledBagScreenHandler && menu.key == next.key.first && menu.colorCode == next.key.second)
                    if (active) {
                        isValid = true
                        false
                    } else {
                        true
                    }
                }
            }
            if (!isValid || next.value.isEmpty()) {
                iterator.remove()
                isDirty = true
            }
        }
        if (isDirty) {
            syncAll(server)
        }
    }

}
