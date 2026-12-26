package io.github.lucaargolo.kibe.utils.helper

import net.minecraft.entity.player.PlayerEntity
import java.util.Collections
import java.util.WeakHashMap

object GliderHelper {

    private val serverGliderSet: MutableSet<PlayerEntity> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))
    private val clientGliderSet: MutableSet<PlayerEntity> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))
    private val playerRenderPopSet: MutableSet<PlayerEntity> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

    fun isPlayerGliding(playerEntity: PlayerEntity): Boolean {
        val set = if (playerEntity.world.isClient) clientGliderSet else serverGliderSet
        return set.contains(playerEntity)
    }

    fun setPlayerGliding(playerEntity: PlayerEntity, boolean: Boolean) {
        val set = if (playerEntity.world.isClient) clientGliderSet else serverGliderSet
        if (boolean) set.add(playerEntity) else set.remove(playerEntity)
    }

    fun needsPlayerRenderPopping(playerEntity: PlayerEntity) = playerRenderPopSet.contains(playerEntity)

    fun setPlayerRenderPoppingNeeds(playerEntity: PlayerEntity, boolean: Boolean) {
        if (boolean) playerRenderPopSet.add(playerEntity) else playerRenderPopSet.remove(playerEntity)
    }

    fun clearServer() {
        serverGliderSet.clear()
    }

    fun clearClient() {
        clientGliderSet.clear()
        playerRenderPopSet.clear()
    }

    fun removePlayer(player: PlayerEntity) {
        serverGliderSet.remove(player)
        clientGliderSet.remove(player)
        playerRenderPopSet.remove(player)
    }

}
