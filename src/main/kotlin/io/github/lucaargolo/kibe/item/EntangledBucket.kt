package io.github.lucaargolo.kibe.item

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.block.EntangledTank
import io.github.lucaargolo.kibe.blockentity.EntangledTankEntity
import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import io.github.lucaargolo.kibe.data.state.EntangledTankState
import io.github.lucaargolo.kibe.mixin.BucketItemAccessor
import io.github.lucaargolo.kibe.utils.FakeClientPlayerEntity
import io.github.lucaargolo.kibe.utils.KibeFakePlayer
import io.github.lucaargolo.kibe.utils.helper.FluidHelper
import net.minecraft.advancement.criterion.Criteria
import net.minecraft.block.FluidDrainable
import net.minecraft.block.FluidFillable
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.fluid.Fluid
import net.minecraft.fluid.Fluids
import net.minecraft.item.*
import net.minecraft.item.tooltip.TooltipType
import net.minecraft.nbt.NbtCompound
import net.minecraft.registry.tag.FluidTags
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.server.world.ServerWorld
import net.minecraft.sound.SoundCategory
import net.minecraft.sound.SoundEvents
import net.minecraft.stat.Stats
import net.minecraft.state.property.Properties
import net.minecraft.text.Text
import net.minecraft.text.TextColor
import net.minecraft.util.*
import net.minecraft.util.hit.BlockHitResult
import net.minecraft.util.hit.HitResult
import net.minecraft.util.math.BlockPos
import net.minecraft.world.RaycastContext
import net.minecraft.world.World
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.FluidType
import net.neoforged.neoforge.fluids.FluidUtil
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.fluids.capability.templates.FluidTank

class EntangledBucket(settings: Settings): Item(settings) {

    override fun appendTooltip(stack: ItemStack, context: TooltipContext?, tooltip: MutableList<Text>, type: TooltipType?) {
        super.appendTooltip(stack, context, tooltip, type)
        val ownerText = Text.translatable("tooltip.kibe.owner")
        val key = stack.get(ComponentTypeCompendium.ENTANGLED_KEY) ?: EntangledTank.DEFAULT_KEY
        if (key != EntangledTank.DEFAULT_KEY && stack.contains(ComponentTypeCompendium.OWNER)) {
            tooltip.add(ownerText.append(Text.literal(stack.get(ComponentTypeCompendium.OWNER)).formatted(Formatting.GRAY)))
        }
        val color = Text.translatable("tooltip.kibe.color")
        val runeColors = stack.get(ComponentTypeCompendium.RUNE_SET) ?: KibeMod.DEFAULT_RUNE_SET
        runeColors.forEach { dc ->
            val text = Text.literal("■")
            text.style = text.style.withColor(TextColor.fromRgb(dc.mapColor.color))
            color.append(text)
        }
        tooltip.add(color)
        val colorCode = runeColors.map(DyeColor::getId).joinToString(separator = "", transform = Integer::toHexString)
        val fluidInv = getFluidInv(null, key, colorCode)
        val fluidStack = fluidInv.fluid
        if (!fluidStack.isEmpty) {
            tooltip.add(
                fluidStack.hoverName
                    .copyContentOnly()
                    .append(Text.literal(": ${Formatting.GRAY}${FluidHelper.getMb(fluidStack.amount)}mB"))
            )
        }
    }

    override fun use(world: World, user: PlayerEntity, hand: Hand?): TypedActionResult<ItemStack> {
        val stack = user.getStackInHand(hand)

        val key = stack.get(ComponentTypeCompendium.ENTANGLED_KEY) ?: EntangledTank.DEFAULT_KEY
        val colorCode = (stack.get(ComponentTypeCompendium.RUNE_SET) ?: KibeMod.DEFAULT_RUNE_SET).map(DyeColor::getId).joinToString(separator = "", transform = Integer::toHexString)

        val fluidInv = getFluidInv(world, key, colorCode)
        val fluid = if (fluidInv.isEmpty) Fluids.EMPTY else fluidInv.fluid.fluid
        val hasSpace = (fluidInv.fluidAmount + FluidType.BUCKET_VOLUME) <= fluidInv.capacity
        val hasBucket = fluidInv.fluidAmount >= FluidType.BUCKET_VOLUME

        val blockHitResult = raycast(world, user, if (hasSpace) RaycastContext.FluidHandling.SOURCE_ONLY else RaycastContext.FluidHandling.NONE)

        return if (blockHitResult.type == HitResult.Type.BLOCK) {
            val dir = blockHitResult.side
            val pos = blockHitResult.blockPos
            val offsetPos = pos.offset(dir)

            if (world.canPlayerModifyAt(user, pos) && user.canPlaceOn(offsetPos, dir, stack)) {
                var fakeBucketItem = fluid.bucketItem as? BucketItem ?: Items.BUCKET as BucketItem
                if (user.isSneaking) fakeBucketItem = Items.BUCKET as BucketItem

                if (fakeBucketItem == Items.BUCKET && hasSpace) {
                    val interact = fakeInteraction(fakeBucketItem, world, pos, blockHitResult)
                    if (interact != null && (fluid == Fluids.EMPTY || fluid == interact)) {
                        var insertedOk = true
                        if (world is ServerWorld) {
                            val state = EntangledTankState.getPersistentState(world, key)
                            val stateInv = state.getOrCreateInventory(colorCode)
                            val toFill = FluidStack(interact, FluidType.BUCKET_VOLUME)
                            insertedOk = if (stateInv.fill(toFill, IFluidHandler.FluidAction.SIMULATE) == FluidType.BUCKET_VOLUME) {
                                stateInv.fill(toFill, IFluidHandler.FluidAction.EXECUTE) == FluidType.BUCKET_VOLUME
                            } else false
                            if (insertedOk) state.markDirty(colorCode)
                        }
                        if (insertedOk) {
                            user.playSound(if (interact.isIn(FluidTags.LAVA)) SoundEvents.ITEM_BUCKET_FILL_LAVA else SoundEvents.ITEM_BUCKET_FILL, 1.0f, 1.0f)
                            return TypedActionResult.success(stack)
                        }
                    }
                } else if (fakeBucketItem != Items.BUCKET && hasBucket) {
                    val interact = fakeInteraction(fakeBucketItem, world, pos, blockHitResult)
                    if (interact != null) {
                        var extractedOk = true
                        if (world is ServerWorld) {
                            val state = EntangledTankState.getPersistentState(world, key)
                            val stateInv = state.getOrCreateInventory(colorCode)
                            val toDrain = FluidStack(fluid, FluidType.BUCKET_VOLUME)
                            extractedOk = if (stateInv.drain(toDrain, IFluidHandler.FluidAction.SIMULATE).amount == FluidType.BUCKET_VOLUME) {
                                stateInv.drain(toDrain, IFluidHandler.FluidAction.EXECUTE).amount == FluidType.BUCKET_VOLUME
                            } else false
                            if (extractedOk) state.markDirty(colorCode)
                        }
                        if (extractedOk) {
                            val soundEvent = if (fluid.isIn(FluidTags.LAVA)) SoundEvents.ITEM_BUCKET_EMPTY_LAVA else SoundEvents.ITEM_BUCKET_EMPTY
                            world.playSound(user, pos, soundEvent, SoundCategory.BLOCKS, 1.0f, 1.0f)
                            return TypedActionResult.success(stack)
                        }
                    }
                }

                val blockState = world.getBlockState(pos)
                if (blockState.block is FluidDrainable && hasSpace) {
                    val targetFluidState = world.getFluidState(pos)
                    val targetFluid = targetFluidState.fluid
                    val canMatch = !targetFluidState.isEmpty && targetFluidState.isStill && (fluid == Fluids.EMPTY || fluid == targetFluid)
                    if (canMatch) {
                        val drainedFluid = (blockState.block as FluidDrainable).tryDrainFluid(user, world, pos, blockState)
                        if (!drainedFluid.isEmpty && ((fluid != Fluids.EMPTY && drainedFluid.item == fluid.bucketItem) || (fluid == Fluids.EMPTY && drainedFluid.item != Fluids.EMPTY.bucketItem))) {
                            user.incrementStat(Stats.USED.getOrCreateStat(this))
                            user.playSound(if (targetFluid.isIn(FluidTags.LAVA)) SoundEvents.ITEM_BUCKET_FILL_LAVA else SoundEvents.ITEM_BUCKET_FILL, 1.0f, 1.0f)
                            if (world is ServerWorld) {
                                val state = EntangledTankState.getPersistentState(world, key)
                                val stateInv = state.getOrCreateInventory(colorCode)
                                val contained = FluidUtil.getFluidContained(drainedFluid).orElse(FluidStack(targetFluid, FluidType.BUCKET_VOLUME))
                                if (!contained.isEmpty && stateInv.fill(contained, IFluidHandler.FluidAction.EXECUTE) > 0) {
                                    state.markDirty(colorCode)
                                }
                                Criteria.FILLED_BUCKET.trigger(user as ServerPlayerEntity, ItemStack(ItemCompendium.ENTANGLED_BUCKET))
                            }
                            return TypedActionResult.success(stack)
                        }
                    }
                }
                val interactablePos = if (blockState.block is FluidFillable && fluid == Fluids.WATER) pos else offsetPos
                val interactableBlockState = world.getBlockState(interactablePos)
                if (hasBucket && (interactableBlockState.block !is FluidDrainable || interactableBlockState.block is FluidFillable || (interactableBlockState.contains(Properties.LEVEL_15) && interactableBlockState[Properties.LEVEL_15] != 0))) {
                    val bucketItem = fluid.bucketItem as? BucketItem ?: return TypedActionResult.fail(stack)
                    if (bucketItem.placeFluid(user, world, interactablePos, blockHitResult)) {
                        bucketItem.onEmptied(null, world, stack, interactablePos)
                        if (world is ServerWorld) {
                            val state = EntangledTankState.getPersistentState(world, key)
                            val stateInv = state.getOrCreateInventory(colorCode)
                            if (stateInv.drain(FluidStack(fluid, FluidType.BUCKET_VOLUME), IFluidHandler.FluidAction.EXECUTE).amount == FluidType.BUCKET_VOLUME) {
                                state.markDirty(colorCode)
                            }
                            Criteria.PLACED_BLOCK.trigger(user as ServerPlayerEntity, interactablePos, stack)
                        }
                        user.incrementStat(Stats.USED.getOrCreateStat(this))
                        return TypedActionResult.success(stack)
                    }
                }
            }
            TypedActionResult.fail(stack)
        } else TypedActionResult.pass(stack)
    }

    private fun fakeInteraction(bucketItem: BucketItem, world: World, pos: BlockPos, blockHitResult: BlockHitResult): Fluid? {
        val fakePlayer = if (world is ServerWorld) KibeFakePlayer.get(world) else FakeClientPlayerEntity(world)
        val bucketStack = ItemStack(bucketItem)
        fakePlayer.setStackInHand(Hand.MAIN_HAND, bucketStack)
        return try {
            val blockState = world.getBlockState(pos)
            blockState.onUseWithItem(bucketStack, world, fakePlayer, Hand.MAIN_HAND, blockHitResult)
            val resultStack = fakePlayer.getStackInHand(Hand.MAIN_HAND)
            val resultItem = resultStack.item
            val success = resultItem is BucketItem && ((bucketItem == Items.BUCKET && resultItem != Items.BUCKET) || (bucketItem != Items.BUCKET && resultItem == Items.BUCKET))
            if (success) (resultItem as BucketItemAccessor).fluid else null
        } finally {
            fakePlayer.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY)
        }
    }

    override fun useOnBlock(context: ItemUsageContext): ActionResult {
        val player = context.player
        if (player != null && player.isSneaking) {
            (context.world.getBlockEntity(context.blockPos) as? EntangledTankEntity)?.let { blockEntity ->
                val blockEntityTag = blockEntity.writeClientNbt(NbtCompound(), context.world.registryManager)
                val targetKey = blockEntityTag.getString("key")
                val personalKey = "entangledtank-${player.uuid}"
                if (targetKey != EntangledTank.DEFAULT_KEY && targetKey != personalKey && !player.hasPermissionLevel(2)) {
                    return ActionResult.FAIL
                }
                val runeSet = mutableListOf<DyeColor>()
                (1..8).forEach {
                    runeSet.add(DyeColor.byName(blockEntityTag.getString("rune$it"), DyeColor.WHITE) ?: DyeColor.WHITE)
                }
                context.stack.set(ComponentTypeCompendium.ENTANGLED_KEY, targetKey)
                context.stack.set(ComponentTypeCompendium.OWNER, blockEntityTag.getString("owner"))
                context.stack.set(ComponentTypeCompendium.RUNE_SET, runeSet)
                if (!context.world.isClient) player.sendMessage(Text.translatable("chat.kibe.entangled_bucket.success"), true)
                return ActionResult.SUCCESS
            }
        }
        return ActionResult.PASS
    }

    companion object {
        val EMPTY_TANK: FluidTank = FluidTank(0)

        fun getFluidInv(world: World?, key: String, colorCode: String): FluidTank {
            return if (world is ServerWorld) {
                val state = EntangledTankState.getPersistentState(world, key)
                state.getOrCreateInventory(colorCode)
            } else {
                EntangledTankState.CURRENT_CLIENT_PLAYER_REQUESTS.add(key to colorCode)
                EntangledTankState.CLIENT_STATES[key]?.fluidInvMap?.get(colorCode) ?: EMPTY_TANK
            }
        }
    }

}
