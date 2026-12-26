package io.github.lucaargolo.kibe.block

import com.mojang.serialization.MapCodec
import io.github.lucaargolo.kibe.blockentity.BreakerBlockEntity
import io.github.lucaargolo.kibe.menu.BreakerScreenHandler
import io.github.lucaargolo.kibe.utils.KibeFakePlayer
import io.github.lucaargolo.kibe.utils.menu.BlockScreenHandlerFactory
import net.minecraft.block.*
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.inventory.Inventory
import net.minecraft.item.ItemPlacementContext
import net.minecraft.item.ItemStack
import net.minecraft.item.Items
import net.minecraft.registry.tag.BlockTags
import net.minecraft.screen.ScreenHandler
import net.minecraft.server.world.ServerWorld
import net.minecraft.state.StateManager
import net.minecraft.state.property.Properties
import net.minecraft.util.ActionResult
import net.minecraft.util.BlockMirror
import net.minecraft.util.BlockRotation
import net.minecraft.util.ItemScatterer
import net.minecraft.util.hit.BlockHitResult
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.random.Random
import net.minecraft.world.World
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.level.BlockEvent

class Breaker(settings: Settings): BlockWithEntity(settings) {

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
            world.scheduleBlockTick(pos, this, 4)
            world.setBlockState(pos, state.with(DispenserBlock.TRIGGERED, true) as BlockState, 4)
        } else if (!isReceivingPower && triggered) {
            world.setBlockState(pos, state.with(DispenserBlock.TRIGGERED, false) as BlockState, 4)
        }
    }
    override fun scheduledTick(state: BlockState, world: ServerWorld, pos: BlockPos, random: Random) {
        val facing = state[Properties.FACING]
        val facingPos = pos.offset(facing)
        if (!world.isChunkLoaded(facingPos)) return
        val facingState = world.getBlockState(facingPos)
        if (facingState.isAir || !facingState.fluidState.isEmpty || facingState.getHardness(world, facingPos) < 0f) return
        val fakePlayer = KibeFakePlayer.get(world)
        val breakEvent = BlockEvent.BreakEvent(world, facingPos, facingState, fakePlayer)
        if (NeoForge.EVENT_BUS.post(breakEvent).isCanceled) return

        (world.getBlockEntity(pos) as? BreakerBlockEntity)?.let { be ->
            val tool = when {
                facingState.isIn(BlockTags.PICKAXE_MINEABLE) -> Items.NETHERITE_PICKAXE.defaultStack
                facingState.isIn(BlockTags.AXE_MINEABLE) -> Items.NETHERITE_AXE.defaultStack
                facingState.isIn(BlockTags.SHOVEL_MINEABLE) -> Items.NETHERITE_SHOVEL.defaultStack
                facingState.isIn(BlockTags.HOE_MINEABLE) -> Items.NETHERITE_HOE.defaultStack
                else -> Items.NETHERITE_PICKAXE.defaultStack
            }
            val stackList = Block.getDroppedStacks(facingState, world, facingPos, world.getBlockEntity(facingPos), fakePlayer, tool)
            val stackIterator = stackList.iterator()
            while (stackIterator.hasNext()) {
                val stack = stackIterator.next()
                (0 until be.size()).forEach { slot ->
                    if (!stack.isEmpty) {
                        val stk = be.getStack(slot)
                        if (stk.isEmpty) {
                            be.setStack(slot, stack.copy())
                            stack.decrement(stack.count)
                        } else if (ItemStack.areItemsAndComponentsEqual(stack, stk)) {
                            val space = stk.maxCount - stk.count
                            if (space > 0) {
                                val transfer = minOf(space, stack.count)
                                stk.increment(transfer)
                                stack.decrement(transfer)
                            }
                        }
                    }
                }
                if (!stack.isEmpty) {
                    ItemScatterer.spawn(world, pos.x + facing.offsetX + 0.5, pos.y + facing.offsetY + 0.5, pos.z + facing.offsetZ + 0.5, stack)
                }
            }
            world.breakBlock(facingPos, false)
            be.markDirty()
        }
    }

    override fun createBlockEntity(pos: BlockPos, state: BlockState) = BreakerBlockEntity(pos, state)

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
        BlockScreenHandlerFactory.open(player, this, pos, ::BreakerScreenHandler)
        return ActionResult.SUCCESS
    }

    override fun getRenderType(state: BlockState?) = BlockRenderType.MODEL

    override fun getCodec(): MapCodec<Breaker> = CODEC

    companion object {
        private val CODEC: MapCodec<Breaker> = createCodec(::Breaker)
    }

}