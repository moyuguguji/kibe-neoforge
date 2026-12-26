package io.github.lucaargolo.kibe.entity

import net.minecraft.entity.EntityType
import net.minecraft.entity.LivingEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.entity.projectile.thrown.ThrownItemEntity
import net.minecraft.item.*
import net.minecraft.util.Hand
import net.minecraft.util.ItemScatterer
import net.minecraft.util.hit.BlockHitResult
import net.minecraft.util.hit.EntityHitResult
import net.minecraft.util.hit.HitResult
import net.minecraft.world.World

class ThrownTorchEntity: ThrownItemEntity {

    constructor(entityType: EntityType<ThrownTorchEntity>, world: World): super(entityType, world)

    constructor(world: World, owner: LivingEntity): super(EntityCompendium.THROWN_TORCH, owner, world)

    constructor(world: World, x: Double, y: Double, z: Double): super(EntityCompendium.THROWN_TORCH, x, y, z, world)

    override fun getDefaultItem(): Item = Items.TORCH

    override fun onEntityHit(entityHitResult: EntityHitResult) {
        if (!world.isClient) {
            val finalPos = entityHitResult.pos
            ItemScatterer.spawn(world, finalPos.x, finalPos.y, finalPos.z, ItemStack(stack.item))
        }
        super.onEntityHit(entityHitResult)
    }

    override fun onBlockHit(blockHitResult: BlockHitResult) {
        if (!world.isClient) {
            val hitPos = blockHitResult.blockPos
            val hitSide = blockHitResult.side
            val finalPos = hitPos.add(hitSide.vector)
            val playerEntity = owner as? PlayerEntity

            val placed = if (playerEntity != null && world.canPlayerModifyAt(playerEntity, finalPos) && playerEntity.canPlaceOn(finalPos, hitSide, stack)) {
                (stack.item as? BlockItem)?.place(ItemPlacementContext(playerEntity, Hand.MAIN_HAND, stack.copy(), blockHitResult))?.isAccepted == true
            } else {
                false
            }
            if (!placed) {
                ItemScatterer.spawn(world, finalPos.x + 0.5, finalPos.y + 0.5, finalPos.z + 0.5, ItemStack(stack.item))
            }
        }
        super.onBlockHit(blockHitResult)
    }

    override fun onCollision(hitResult: HitResult?) {
        super.onCollision(hitResult)
        if (!world.isClient) {
            this.remove(RemovalReason.KILLED)
        }
    }

}
