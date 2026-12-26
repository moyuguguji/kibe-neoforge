package io.github.lucaargolo.kibe.item

import io.github.lucaargolo.kibe.block.BlockCompendium
import net.minecraft.block.BlockState
import net.minecraft.block.Blocks
import net.minecraft.item.Item
import net.minecraft.item.ItemUsageContext
import net.minecraft.sound.SoundCategory
import net.minecraft.sound.SoundEvents
import net.minecraft.util.ActionResult

class CursedSeeds(settings: Settings): Item(settings) {

    override fun useOnBlock(context: ItemUsageContext): ActionResult {
        val player = context.player
        if (player != null && !context.world.canPlayerModifyAt(player, context.blockPos)) {
            return ActionResult.FAIL
        }
        val blockState = context.world.getBlockState(context.blockPos)
        if (isSpreadableInBlockState(blockState) && context.world.getLightLevel(context.blockPos.up()) <= 7) {
            if (!context.world.isClient) {
                context.world.setBlockState(context.blockPos, BlockCompendium.CURSED_DIRT.defaultState)
                context.world.playSound(null, context.blockPos, SoundEvents.BLOCK_GRASS_BREAK, SoundCategory.BLOCKS, 1f, 0.8f)
                context.stack.decrementUnlessCreative(1, player)
            }
            return ActionResult.success(context.world.isClient)
        }
        return super.useOnBlock(context)
    }

    private fun isSpreadableInBlockState(blockState: BlockState): Boolean {
        return blockState.block == Blocks.DIRT || blockState.block == Blocks.GRASS_BLOCK
    }

}
