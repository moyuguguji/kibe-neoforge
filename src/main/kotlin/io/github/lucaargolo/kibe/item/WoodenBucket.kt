package io.github.lucaargolo.kibe.item

import net.minecraft.advancement.criterion.Criteria
import net.minecraft.block.FluidDrainable
import net.minecraft.block.FluidFillable
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.fluid.Fluid
import net.minecraft.fluid.Fluids
import net.minecraft.item.*
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.sound.SoundEvents
import net.minecraft.stat.Stats
import net.minecraft.util.Hand
import net.minecraft.util.TypedActionResult
import net.minecraft.util.hit.BlockHitResult
import net.minecraft.util.hit.HitResult
import net.minecraft.world.RaycastContext
import net.minecraft.world.World

open class WoodenBucket(val fluid: Fluid, settings: Settings): Item(settings) {

    override fun use(world: World, user: PlayerEntity, hand: Hand?): TypedActionResult<ItemStack>? {
        val itemStack = user.getStackInHand(hand)
        val hitResult: HitResult = raycast(
            world, user,
            if (this.fluid === Fluids.EMPTY) RaycastContext.FluidHandling.SOURCE_ONLY else RaycastContext.FluidHandling.NONE
        )

        return (hitResult as? BlockHitResult)?.let { blockHitResult ->
            val dir = blockHitResult.side
            val pos = blockHitResult.blockPos
            val offsetPos = pos.offset(dir)

            if (hitResult.type == HitResult.Type.MISS) {
                return TypedActionResult.pass(itemStack)
            } else if (hitResult.type != HitResult.Type.BLOCK) {
                return TypedActionResult.pass(itemStack)
            }

            if (world.canPlayerModifyAt(user, pos) && user.canPlaceOn(offsetPos, dir, itemStack)) {
                val blockState = world.getBlockState(pos)
                if (this.fluid == Fluids.EMPTY) {
                    if (blockState.block is FluidDrainable && world.getFluidState(pos).isOf(Fluids.WATER)) {
                        val drained = (blockState.block as FluidDrainable).tryDrainFluid(user, world, pos, blockState)
                        if (drained.item == Fluids.WATER.bucketItem) {
                            user.incrementStat(Stats.USED.getOrCreateStat(this))
                            user.playSound(SoundEvents.ITEM_BUCKET_FILL, 1.0f, 1.0f)
                            val itemStack2 = ItemUsage.exchangeStack(itemStack, user, ItemStack(ItemCompendium.WOODEN_WATER_BUCKET))
                            if (!world.isClient) {
                                Criteria.FILLED_BUCKET.trigger(user as ServerPlayerEntity, ItemStack(ItemCompendium.WOODEN_WATER_BUCKET))
                            }
                            return TypedActionResult.success(itemStack2, world.isClient())
                        }
                    }
                } else {
                    val interactablePos = if (blockState.block is FluidFillable && this.fluid === Fluids.WATER) pos else offsetPos
                    if (bucketItem.placeFluid(user, world, interactablePos, blockHitResult)) {
                        bucketItem.onEmptied(null, world, itemStack, interactablePos)
                        if (user is ServerPlayerEntity) {
                            Criteria.PLACED_BLOCK.trigger(user, interactablePos, itemStack)
                        }
                        user.incrementStat(Stats.USED.getOrCreateStat(this))
                        return TypedActionResult.success(this.getEmptiedStack(itemStack, user), world.isClient())
                    }
                }
            }
            TypedActionResult.fail(itemStack)

        } ?: TypedActionResult.pass(itemStack)

    }

    private val bucketItem: BucketItem
        get() = (if(fluid == Fluids.WATER) Items.WATER_BUCKET else Items.BUCKET) as BucketItem

    private fun getEmptiedStack(stack: ItemStack, player: PlayerEntity): ItemStack {
        return ItemUsage.exchangeStack(stack, player, ItemStack(ItemCompendium.WOODEN_BUCKET))
    }

    class Empty(settings: Settings): WoodenBucket(Fluids.EMPTY, settings)
    class Water(settings: Settings): WoodenBucket(Fluids.WATER, settings)

}