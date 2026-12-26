package io.github.lucaargolo.kibe.block

import com.mojang.serialization.MapCodec
import io.github.lucaargolo.kibe.blockentity.BlockEntityCompendium
import io.github.lucaargolo.kibe.blockentity.FluidHopperBlockEntity
import io.github.lucaargolo.kibe.utils.helper.FluidHelper
import net.minecraft.block.BlockState
import net.minecraft.block.HopperBlock
import net.minecraft.block.entity.BlockEntity
import net.minecraft.block.entity.BlockEntityTicker
import net.minecraft.block.entity.BlockEntityType
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.util.ActionResult
import net.minecraft.util.Hand
import net.minecraft.util.hit.BlockHitResult
import net.minecraft.util.math.BlockPos
import net.minecraft.world.World
import net.neoforged.neoforge.fluids.FluidUtil

class FluidHopper(settings: Settings): HopperBlock(settings) {

    override fun createBlockEntity(blockPos: BlockPos, blockState: BlockState): BlockEntity {
        return FluidHopperBlockEntity(blockPos, blockState)
    }

    override fun <T : BlockEntity?> getTicker(world: World, blockState: BlockState?, blockEntityType: BlockEntityType<T>?): BlockEntityTicker<T>? {
        return if (!world.isClient) validateTicker(
            blockEntityType,
            BlockEntityCompendium.FLUID_HOPPER,
            FluidHopperBlockEntity::serverTick
        ) else null
    }

    override fun hasComparatorOutput(state: BlockState?) = true

    override fun getComparatorOutput(state: BlockState?, world: World, pos: BlockPos): Int {
        return FluidHelper.calculateComparatorOutput((world.getBlockEntity(pos) as? FluidHopperBlockEntity)?.tank)
    }

    override fun onUse(
        state: BlockState?,
        world: World?,
        pos: BlockPos?,
        player: PlayerEntity?,
        hit: BlockHitResult?
    ): ActionResult {
        if (pos == null || world == null || player == null) return ActionResult.PASS
        val tank = (world.getBlockEntity(pos) as? FluidHopperBlockEntity)?.tank ?: return ActionResult.PASS
        return if (FluidUtil.interactWithFluidHandler(player, Hand.MAIN_HAND, tank)) {
            ActionResult.success(world.isClient)
        } else {
            ActionResult.PASS
        }
    }

    override fun onStateReplaced(state: BlockState, world: World, pos: BlockPos, newState: BlockState, moved: Boolean) {
        if (!state.isOf(newState.block)) {
            (world.getBlockEntity(pos) as? FluidHopperBlockEntity)?.let {
                world.updateComparators(pos, this)
            }
            super.onStateReplaced(state, world, pos, newState, moved)
        }
    }

    @Suppress("UNCHECKED_CAST")
    override fun getCodec() = CODEC as MapCodec<HopperBlock>

    companion object {
        private val CODEC: MapCodec<FluidHopper> = createCodec(::FluidHopper)
    }

}
