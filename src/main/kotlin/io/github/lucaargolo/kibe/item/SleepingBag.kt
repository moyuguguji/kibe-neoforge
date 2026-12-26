package io.github.lucaargolo.kibe.item

import com.mojang.datafixers.util.Either
import net.minecraft.entity.mob.HostileEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraft.server.world.ServerWorld
import net.minecraft.util.Hand
import net.minecraft.util.TypedActionResult
import net.minecraft.util.Unit
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Box
import net.minecraft.util.math.Direction
import net.minecraft.world.World
import java.util.Collections
import java.util.WeakHashMap

class SleepingBag(settings: Settings): Item(settings) {

    companion object {
        val playersSleeping: MutableSet<PlayerEntity> = Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

        fun clearAll() {
            playersSleeping.clear()
        }
    }

    override fun use(world: World, player: PlayerEntity, hand: Hand): TypedActionResult<ItemStack> {
        if (!world.isClient) {
            customTrySleep(player).ifLeft { sleepFailureReason ->
                if (sleepFailureReason != null) {
                    player.sendMessage(sleepFailureReason.message, true)
                }
            }
        }
        return TypedActionResult.success(player.getStackInHand(hand))
    }

    private fun isSleepingBagObstructed(world: World, pos: BlockPos, direction: Direction): Boolean {
        val headPos = pos.offset(direction.opposite)
        return world.getBlockState(pos).shouldSuffocate(world, pos) ||
            world.getBlockState(pos.up()).shouldSuffocate(world, pos.up()) ||
            world.getBlockState(headPos).shouldSuffocate(world, headPos) ||
            world.getBlockState(headPos.up()).shouldSuffocate(world, headPos.up())
    }

    private fun customTrySleep(player: PlayerEntity): Either<PlayerEntity.SleepFailureReason, Unit> {
        if (player.isSleeping || !player.isAlive) {
            return Either.left(PlayerEntity.SleepFailureReason.OTHER_PROBLEM)
        }
        if (!player.world.dimension.bedWorks()) {
            return Either.left(PlayerEntity.SleepFailureReason.NOT_POSSIBLE_HERE)
        }
        if (player.world.isDay && !player.world.isThundering) {
            return Either.left(PlayerEntity.SleepFailureReason.NOT_POSSIBLE_NOW)
        }
        if (!player.isOnGround) {
            return Either.left(PlayerEntity.SleepFailureReason.OBSTRUCTED)
        }
        val sleepingPos = player.blockPos
        if (isSleepingBagObstructed(player.world, sleepingPos, player.horizontalFacing)) {
            return Either.left(PlayerEntity.SleepFailureReason.OBSTRUCTED)
        }
        if (!player.isCreative) {
            val vec3d = player.pos
            val list = player.world.getEntitiesByClass(
                HostileEntity::class.java,
                Box(
                    vec3d.getX() - 8.0,
                    vec3d.getY() - 5.0,
                    vec3d.getZ() - 8.0,
                    vec3d.getX() + 8.0,
                    vec3d.getY() + 5.0,
                    vec3d.getZ() + 8.0
                )
            ) { hostileEntity: HostileEntity -> hostileEntity.isAngryAt(player) }
            if (list.isNotEmpty()) {
                return Either.left(PlayerEntity.SleepFailureReason.NOT_SAFE)
            }
        }

        if (player.hasVehicle()) {
            player.stopRiding()
        }
        playersSleeping.add(player)
        player.sleep(sleepingPos)
        (player.world as ServerWorld).updateSleepingPlayers()

        return Either.right(Unit.INSTANCE)
    }

}
