package io.github.lucaargolo.kibe.utils

import net.minecraft.entity.Entity
import net.minecraft.entity.LivingEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.server.network.ServerPlayerEntity
import java.util.Collections
import java.util.WeakHashMap

/*
    Code adapted from Tinkers Construct
    Available at: https://github.com/SlimeKnights/TinkersConstruct/blob/c01173c0408352c50a2e8c5017552323ce42f5b4/src/main/java/slimeknights/tconstruct/library/SlimeBounceHandler.java
    Licensed under the MIT license available at: https://tldrlegal.com/license/mit-license
*/
class SlimeBounceHandler(playerEntity: PlayerEntity, var bounce: Double) {

    var timer = 0
    var wasInAir = false
    var bounceTick = if (bounce != 0.0) playerEntity.age else 0

    init {
        if (playerEntity is ServerPlayerEntity) {
            serverBouncingEntities[playerEntity] = this
        } else {
            clientBouncingEntities[playerEntity] = this
        }
    }

    var lastMovX: Double = 0.0
    var lastMovZ: Double = 0.0

    companion object {

        val serverBouncingEntities: MutableMap<Entity, SlimeBounceHandler> = Collections.synchronizedMap(WeakHashMap())
        val clientBouncingEntities: MutableMap<Entity, SlimeBounceHandler> = Collections.synchronizedMap(WeakHashMap())

        fun clearServer() {
            serverBouncingEntities.clear()
        }

        fun clearClient() {
            clientBouncingEntities.clear()
        }

        fun removeEntity(entity: Entity) {
            if (entity is ServerPlayerEntity) {
                serverBouncingEntities.remove(entity)
            } else {
                clientBouncingEntities.remove(entity)
            }
        }

        fun addBounceHandler(entity: LivingEntity, bounce: Double) {
            if (entity !is PlayerEntity) {
                return
            }
            val map = if (entity is ServerPlayerEntity) serverBouncingEntities else clientBouncingEntities
            val existing = map[entity]
            if (existing == null) {
                SlimeBounceHandler(entity, bounce)
            } else if (bounce != 0.0) {
                existing.bounce = bounce
                existing.bounceTick = entity.age
            }
        }

    }

}
