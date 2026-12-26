package io.github.lucaargolo.kibe.item

import io.github.lucaargolo.kibe.utils.FakeClientPlayerEntity
import io.github.lucaargolo.kibe.utils.KibeFakePlayer
import net.minecraft.advancement.criterion.Criteria
import net.minecraft.block.FluidDrainable
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.fluid.Fluids
import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraft.item.Items
import net.minecraft.registry.tag.FluidTags
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.server.world.ServerWorld
import net.minecraft.sound.SoundEvents
import net.minecraft.stat.Stats
import net.minecraft.util.Hand
import net.minecraft.util.TypedActionResult
import net.minecraft.util.hit.BlockHitResult
import net.minecraft.util.hit.HitResult
import net.minecraft.util.math.BlockPos
import net.minecraft.world.RaycastContext
import net.minecraft.world.World

class VoidBucket(settings: Settings): Item(settings) {

    override fun use(world: World, user: PlayerEntity, hand: Hand?): TypedActionResult<ItemStack> {
        val itemStack = user.getStackInHand(hand)
        val hitResult: HitResult = raycast(world, user, RaycastContext.FluidHandling.SOURCE_ONLY)
        if (hitResult.type != HitResult.Type.BLOCK) {
            return TypedActionResult.pass(itemStack)
        }

        return (hitResult as? BlockHitResult)?.let { blockHitResult ->
            val dir = blockHitResult.side
            val pos = blockHitResult.blockPos
            val offsetPos = pos.offset(dir)

            if (world.canPlayerModifyAt(user, pos) && user.canPlaceOn(offsetPos, dir, itemStack)) {
                if (fakeInteraction(world, pos, blockHitResult)) {
                    return TypedActionResult.success(itemStack)
                }

                val blockState = world.getBlockState(pos)
                if (blockState.block is FluidDrainable) {
                    val targetFluid = world.getFluidState(pos).fluid
                    val fluid = (blockState.block as FluidDrainable).tryDrainFluid(user, world, pos, blockState)
                    if (!fluid.isEmpty && fluid.item != Fluids.EMPTY.bucketItem) {
                        user.incrementStat(Stats.USED.getOrCreateStat(this))
                        user.playSound(if (targetFluid.isIn(FluidTags.LAVA)) SoundEvents.ITEM_BUCKET_FILL_LAVA else SoundEvents.ITEM_BUCKET_FILL, 1.0f, 1.0f)
                        if (!world.isClient) {
                            Criteria.FILLED_BUCKET.trigger(user as ServerPlayerEntity, ItemStack(ItemCompendium.VOID_BUCKET))
                        }
                        return TypedActionResult.success(itemStack)
                    }
                }
            }

            TypedActionResult.fail(itemStack)

        } ?: TypedActionResult.pass(itemStack)
    }

    private fun fakeInteraction(world: World, pos: BlockPos, blockHitResult: BlockHitResult): Boolean {
        val fakePlayer = if (world is ServerWorld) KibeFakePlayer.get(world) else FakeClientPlayerEntity(world)
        val bucketStack = ItemStack(Items.BUCKET)
        fakePlayer.setStackInHand(Hand.MAIN_HAND, bucketStack)
        return try {
            val blockState = world.getBlockState(pos)
            blockState.onUseWithItem(bucketStack, world, fakePlayer, Hand.MAIN_HAND, blockHitResult)
            val resultStack = fakePlayer.getStackInHand(Hand.MAIN_HAND)
            val resultItem = resultStack.item
            resultItem != Items.BUCKET
        } finally {
            fakePlayer.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY)
        }
    }

}
