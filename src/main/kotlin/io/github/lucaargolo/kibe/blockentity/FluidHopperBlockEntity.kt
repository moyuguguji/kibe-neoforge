package io.github.lucaargolo.kibe.blockentity

import io.github.lucaargolo.kibe.utils.SyncableBlockEntity
import io.github.lucaargolo.kibe.utils.helper.FluidHelper
import net.minecraft.block.BlockState
import net.minecraft.block.HopperBlock
import net.minecraft.block.entity.BlockEntity
import net.minecraft.nbt.NbtCompound
import net.minecraft.registry.RegistryWrapper.WrapperLookup
import net.minecraft.server.world.ServerWorld
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.world.World
import net.neoforged.neoforge.capabilities.BlockCapabilityCache
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.fluids.FluidType
import net.neoforged.neoforge.fluids.FluidUtil
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.fluids.capability.templates.FluidTank
import kotlin.math.min

class FluidHopperBlockEntity(pos: BlockPos, state: BlockState): SyncableBlockEntity(BlockEntityCompendium.FLUID_HOPPER, pos, state) {

    private var topContainerFinder: BlockCapabilityCache<IFluidHandler, Direction?>? = null
    private var toContainerFinder: BlockCapabilityCache<IFluidHandler, Direction?>? = null
    private var cachedDirection: Direction? = null

    private var extractionBump = CAPACITY
    private var insertionBump = CAPACITY

    val tank = object : FluidTank(CAPACITY) {
        override fun onContentsChanged() {
            markDirty()
        }
    }

    fun markDirtyAndSync() {
        markDirty()
        if (world?.isClient == false) {
            sync()
        }
    }

    override fun writeNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        super.writeNbt(tag, registryLookup)
        FluidHelper.writeTank(tag, tank, registryLookup)
    }

    override fun readNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        super.readNbt(tag, registryLookup)
        FluidHelper.readTank(tag, tank, registryLookup)
    }

    override fun writeClientNbt(tag: NbtCompound, registryLookup: WrapperLookup) = tag.also { writeNbt(it, registryLookup) }

    override fun readClientNbt(tag: NbtCompound, registryLookup: WrapperLookup) = readNbt(tag, registryLookup)

    private fun tick(world: ServerWorld, pos: BlockPos, state: BlockState) {
        if (!state[HopperBlock.ENABLED]) return

        if (tank.fluidAmount < tank.capacity) {
            if (topContainerFinder == null) {
                topContainerFinder = BlockCapabilityCache.create(Capabilities.FluidHandler.BLOCK, world, pos.up(), Direction.DOWN)
            }
            topContainerFinder?.capability?.let { extractable ->
                val moved = FluidUtil.tryFluidTransfer(tank, extractable, extractionBump, true).amount
                extractionBump = min(extractionBump - moved + TRANSFER_RATE, CAPACITY)
            }
        }

        if (!tank.isEmpty) {
            val direction = state[HopperBlock.FACING]
            if (toContainerFinder == null || direction != cachedDirection) {
                toContainerFinder = BlockCapabilityCache.create(Capabilities.FluidHandler.BLOCK, world, pos.offset(direction), direction.opposite)
                cachedDirection = direction
            }
            toContainerFinder?.capability?.let { insertable ->
                val moved = FluidUtil.tryFluidTransfer(insertable, tank, insertionBump, true).amount
                insertionBump = min(insertionBump - moved + TRANSFER_RATE, CAPACITY)
            }
        }
    }

    companion object {
        private const val CAPACITY = FluidType.BUCKET_VOLUME
        private const val TRANSFER_RATE = CAPACITY / 20

        fun serverTick(world: World, pos: BlockPos, state: BlockState, blockEntity: BlockEntity) {
            (blockEntity as FluidHopperBlockEntity).tick(world as ServerWorld, pos, state)
        }
    }

}
