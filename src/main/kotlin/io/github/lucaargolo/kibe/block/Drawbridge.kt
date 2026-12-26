package io.github.lucaargolo.kibe.block

import com.mojang.serialization.MapCodec
import io.github.lucaargolo.kibe.blockentity.DrawbridgeBlockEntity
import io.github.lucaargolo.kibe.menu.DrawbridgeScreenHandler
import io.github.lucaargolo.kibe.utils.KibeFakePlayer
import io.github.lucaargolo.kibe.utils.menu.BlockScreenHandlerFactory
import net.minecraft.block.*
import net.minecraft.enchantment.Enchantments
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.inventory.Inventory
import net.minecraft.item.*
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.tag.BlockTags
import net.minecraft.screen.ScreenHandler
import net.minecraft.server.world.ServerWorld
import net.minecraft.sound.SoundCategory
import net.minecraft.sound.SoundEvents
import net.minecraft.state.StateManager
import net.minecraft.state.property.Properties
import net.minecraft.util.*
import net.minecraft.util.hit.BlockHitResult
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.Vec3d
import net.minecraft.util.math.random.Random
import net.minecraft.world.World
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.level.BlockEvent

class Drawbridge(settings: Settings): BlockWithEntity(settings) {

    init {
        defaultState = stateManager.defaultState.with(Properties.FACING, Direction.NORTH).with(Properties.TRIGGERED, false)
    }

    override fun appendProperties(stateManager: StateManager.Builder<Block?, BlockState?>) {
        stateManager.add(Properties.FACING)
        stateManager.add(Properties.TRIGGERED)
    }

    override fun getPlacementState(ctx: ItemPlacementContext): BlockState? {
        return defaultState.with(Properties.FACING, ctx.playerLookDirection.opposite)
    }

    override fun rotate(state: BlockState, rotation: BlockRotation): BlockState {
        return state.with(DispenserBlock.FACING, rotation.rotate(state[DispenserBlock.FACING]))
    }

    override fun mirror(state: BlockState, mirror: BlockMirror): BlockState {
        return state.rotate(mirror.getRotation(state[DispenserBlock.FACING]))
    }

    override fun neighborUpdate(state: BlockState, world: World, pos: BlockPos, block: Block?, fromPos: BlockPos?, notify: Boolean) {
        val isReceivingPower = world.isReceivingRedstonePower(pos) || world.isReceivingRedstonePower(pos.up())
        val triggered = state[DispenserBlock.TRIGGERED]
        if (isReceivingPower && !triggered) {
            world.scheduleBlockTick(pos, this, 8)
            world.setBlockState(pos, state.with(DispenserBlock.TRIGGERED, true), 4)
        } else if (!isReceivingPower && triggered) {
            world.scheduleBlockTick(pos, this, 8)
            world.setBlockState(pos, state.with(DispenserBlock.TRIGGERED, false), 4)
        }
    }

    override fun scheduledTick(state: BlockState, world: ServerWorld, pos: BlockPos, random: Random) {
        val facing = state[Properties.FACING]
        val triggered = state[DispenserBlock.TRIGGERED]
        (world.getBlockEntity(pos) as? DrawbridgeBlockEntity)?.let { be ->
            if (triggered) {
                val stack = be.getStack(0)
                if (stack.isEmpty) return
                val frontPos = pos.offset(facing)
                val front = world.getBlockState(frontPos)
                if (front.isAir || isSameBlock(stack, world, frontPos, front)) {
                    val distance = sameBlockDistance(stack, world, pos, facing)
                    if (distance < stack.maxCount) {
                        val targetPos = pos.offset(facing, distance + 1)
                        if (placeBlock(stack, world, targetPos, facing, be)) {
                            be.markDirty()
                            world.playSound(null, pos, SoundEvents.BLOCK_PISTON_EXTEND, SoundCategory.BLOCKS, 1f, world.random.nextFloat() * 0.25f + 0.6f)
                            if (!be.getStack(0).isEmpty && distance + 1 < stack.maxCount) {
                                world.scheduleBlockTick(pos, this, 8)
                            }
                        }
                    }
                }
            } else {
                val slotEmpty = be.getStack(0).isEmpty
                val stack = if (slotEmpty) {
                    stackFromBlock(world, pos.offset(facing))
                } else {
                    be.getStack(0)
                }
                if (stack.isEmpty) return
                val distance = sameBlockDistance(stack, world, pos, facing)
                val canStore = slotEmpty || stack.count < stack.maxCount
                if (distance > 0 && canStore) {
                    val targetPos = pos.offset(facing, distance)
                    if (breakBlock(stack, slotEmpty, world, targetPos, be)) {
                        be.markDirty()
                        world.playSound(null, pos, SoundEvents.BLOCK_PISTON_CONTRACT, SoundCategory.BLOCKS, 1f, world.random.nextFloat() * 0.25f + 0.6f)
                        if (distance > 1) {
                            world.scheduleBlockTick(pos, this, 8)
                        }
                    }
                }
            }
        }
    }

    override fun createBlockEntity(pos: BlockPos, state: BlockState) = DrawbridgeBlockEntity(pos, state)

    override fun hasComparatorOutput(state: BlockState?) = true

    override fun getComparatorOutput(state: BlockState, world: World, pos: BlockPos): Int {
        return ScreenHandler.calculateComparatorOutput(world.getBlockEntity(pos))
    }

    override fun onStateReplaced(state: BlockState, world: World, pos: BlockPos?, newState: BlockState, notify: Boolean) {
        if (!state.isOf(newState.block)) {
            (world.getBlockEntity(pos) as? Inventory)?.let {
                ItemScatterer.spawn(world, pos, it)
                world.updateComparators(pos, this)
            }
            super.onStateReplaced(state, world, pos, newState, notify)
        }
    }

    override fun onUse(state: BlockState?, world: World, pos: BlockPos, player: PlayerEntity, hit: BlockHitResult?): ActionResult {
        BlockScreenHandlerFactory.open(player, this, pos, ::DrawbridgeScreenHandler)
        return ActionResult.SUCCESS
    }

    override fun getRenderType(state: BlockState?) = BlockRenderType.MODEL

    override fun getCodec(): MapCodec<Drawbridge> = CODEC

    companion object {
        private val CODEC: MapCodec<Drawbridge> = createCodec(::Drawbridge)

        private fun placeBlock(stack: ItemStack, world: ServerWorld, pos: BlockPos, facing: Direction, blockEntity: DrawbridgeBlockEntity): Boolean {
            if (!world.isChunkLoaded(pos) || !world.getBlockState(pos).isReplaceable) return false
            val blockItem = stack.item as? BlockItem ?: return false
            val fakePlayer = KibeFakePlayer.get(world)
            fakePlayer.setStackInHand(Hand.MAIN_HAND, stack)
            return try {
                val fakeHitPos = Vec3d(pos.x + 0.5, pos.y + 0.0, pos.z + 0.5)
                val result = blockItem.useOnBlock(ItemUsageContext(fakePlayer, Hand.MAIN_HAND, BlockHitResult(fakeHitPos, facing.opposite, pos, false)))
                val afterStack = fakePlayer.getStackInHand(Hand.MAIN_HAND)
                if (afterStack !== stack) {
                    blockEntity.setStack(0, afterStack)
                }
                result.isAccepted
            } finally {
                fakePlayer.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY)
            }
        }

        private fun breakBlock(stack: ItemStack, wasSlotEmpty: Boolean, world: ServerWorld, pos: BlockPos, blockEntity: DrawbridgeBlockEntity): Boolean {
            if (!world.isChunkLoaded(pos)) return false
            val targetState = world.getBlockState(pos)
            if (targetState.isAir || targetState.getHardness(world, pos) < 0f) return false
            val fakePlayer = KibeFakePlayer.get(world)
            val breakEvent = BlockEvent.BreakEvent(world, pos, targetState, fakePlayer)
            if (NeoForge.EVENT_BUS.post(breakEvent).isCanceled) return false
            if (!world.breakBlock(pos, false)) return false
            if (!wasSlotEmpty && stack === blockEntity.getStack(0)) {
                stack.increment(1)
            } else {
                blockEntity.setStack(0, stack.copy())
            }
            return true
        }

        private fun sameBlockDistance(stack: ItemStack, world: ServerWorld, pos: BlockPos, facing: Direction): Int {
            var distance = 0
            while (distance < stack.maxCount && isSameBlock(stack, world, pos.offset(facing, distance + 1))) {
                distance++
            }
            return distance
        }

        private fun isSameBlock(stack: ItemStack, world: ServerWorld, pos: BlockPos): Boolean {
            if (!world.isChunkLoaded(pos)) return false
            return ItemStack.areItemsAndComponentsEqual(stack, stackFromBlock(world, pos))
        }

        private fun isSameBlock(stack: ItemStack, world: ServerWorld, pos: BlockPos, state: BlockState): Boolean {
            return ItemStack.areItemsAndComponentsEqual(stack, stackFromBlock(world, pos, state))
        }

        private fun stackFromBlock(world: ServerWorld, pos: BlockPos): ItemStack {
            val state = world.getBlockState(pos)
            return stackFromBlock(world, pos, state)
        }

        private fun stackFromBlock(world: ServerWorld, pos: BlockPos, state: BlockState): ItemStack {
            if (state.isAir || state.getHardness(world, pos) < 0f) return ItemStack.EMPTY
            val entity = world.getBlockEntity(pos)
            val list = getDroppedStacks(state, world, pos, entity, null, silkTouchStack(world, state))
            if (list.size == 1) {
                val stack = list.first()
                if (stack.count == 1 && stack.item is BlockItem) {
                    return stack
                }
            }
            return ItemStack.EMPTY
        }

        private fun silkTouchStack(world: World, state: BlockState): ItemStack {
            val item = when {
                state.isIn(BlockTags.PICKAXE_MINEABLE) -> Items.NETHERITE_PICKAXE
                state.isIn(BlockTags.AXE_MINEABLE) -> Items.NETHERITE_AXE
                state.isIn(BlockTags.SHOVEL_MINEABLE) -> Items.NETHERITE_SHOVEL
                state.isIn(BlockTags.HOE_MINEABLE) -> Items.NETHERITE_HOE
                else -> Items.NETHERITE_PICKAXE
            }
            return item.defaultStack.also {
                val ench = world.registryManager.get(RegistryKeys.ENCHANTMENT).getEntry(Enchantments.SILK_TOUCH)
                if (ench.isPresent) {
                    it.addEnchantment(ench.get(), 1)
                }
            }
        }

    }

}
