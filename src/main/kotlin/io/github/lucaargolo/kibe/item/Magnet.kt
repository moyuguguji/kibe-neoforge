package io.github.lucaargolo.kibe.item

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.compat.CurioMagnet
import io.github.lucaargolo.kibe.utils.ModIdentifier
import net.minecraft.entity.Entity
import net.minecraft.entity.ExperienceOrbEntity
import net.minecraft.entity.ItemEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.ItemStack
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.tag.TagKey
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Box
import net.minecraft.util.math.MathHelper
import net.minecraft.util.math.Vec3d
import net.minecraft.world.World
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

open class Magnet(settings: Settings) : BooleanItem(settings) {

    override fun inventoryTick(stack: ItemStack, world: World, entity: Entity, slot: Int, selected: Boolean) {
        val player = entity as? PlayerEntity ?: return
        if (!isEnabled(stack) || world.isClient || player.isSpectator) return

        val gameTime = world.time
        val playerId = player.uuid
        // Deduplicate multiple active magnets in the same player's inventory per tick
        if (lastPullTick[playerId] == gameTime) return
        lastPullTick[playerId] = gameTime

        val pos = player.blockPos
        val target = Vec3d(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5)
        val range = KibeMod.CONFIG.miscellaneousModule.magnetRange
        val areaOfEffect = Box.from(target).expand(range)

        // Check entities FIRST so idle players perform zero block scans
        val entities = world.getOtherEntities(player, areaOfEffect) {
            (it is ItemEntity && !it.cannotPickup() && !it.persistentData.getBoolean("PreventRemoteMovement")) ||
                it is ExperienceOrbEntity
        }
        if (entities.isEmpty()) return

        // Cache inhibitor scan per player every 10 ticks to avoid scanning thousands of blocks every tick
        val cachedInhibitor = inhibitorCache[playerId]
        val inhibited = if (cachedInhibitor != null && gameTime - cachedInhibitor.first < INHIBITOR_SCAN_INTERVAL && cachedInhibitor.second == pos) {
            cachedInhibitor.third
        } else {
            val found = hasInhibitorInBox(world, areaOfEffect)
            inhibitorCache[playerId] = Triple(gameTime, pos, found)
            found
        }
        if (inhibited) return

        entities.forEach {
            val vel = it.pos.relativize(target).normalize().multiply(0.1)
            it.addVelocity(vel.x, vel.y, vel.z)
        }
    }

    @Suppress("DEPRECATION")
    private fun hasInhibitorInBox(world: World, box: Box): Boolean {
        val minX = MathHelper.floor(box.minX)
        val maxX = MathHelper.floor(box.maxX)
        val minY = MathHelper.floor(box.minY).coerceAtLeast(world.bottomY)
        val maxY = MathHelper.floor(box.maxY).coerceAtMost(world.topY - 1)
        val minZ = MathHelper.floor(box.minZ)
        val maxZ = MathHelper.floor(box.maxZ)
        val mutable = BlockPos.Mutable()
        for (x in minX..maxX) {
            for (z in minZ..maxZ) {
                if (!world.isChunkLoaded(x shr 4, z shr 4)) continue
                for (y in minY..maxY) {
                    mutable.set(x, y, z)
                    if (world.getBlockState(mutable).isIn(MAGNET_INHIBITOR_TAG)) {
                        return true
                    }
                }
            }
        }
        return false
    }

    companion object {
        private const val INHIBITOR_SCAN_INTERVAL = 10L
        private val lastPullTick = ConcurrentHashMap<UUID, Long>()
        private val inhibitorCache = ConcurrentHashMap<UUID, Triple<Long, BlockPos, Boolean>>()

        val MAGNET_INHIBITOR_TAG = TagKey.of(RegistryKeys.BLOCK, ModIdentifier.of("magnet_inhibitor"))

        fun clearCaches() {
            lastPullTick.clear()
            inhibitorCache.clear()
        }

        fun removePlayerCache(uuid: UUID) {
            lastPullTick.remove(uuid)
            inhibitorCache.remove(uuid)
        }

        fun create(settings: Settings): Magnet = if (KibeMod.TRINKET) CurioMagnet(settings) else Magnet(settings)
    }
}
