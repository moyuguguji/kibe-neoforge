package io.github.lucaargolo.kibe.item

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.block.BlockCompendium
import io.github.lucaargolo.kibe.compat.CurioCoolerBlockItem
import io.github.lucaargolo.kibe.menu.CoolerBlockItemScreenHandler
import io.github.lucaargolo.kibe.utils.menu.ItemScreenHandlerFactory
import net.minecraft.component.DataComponentTypes
import net.minecraft.component.type.BundleContentsComponent
import net.minecraft.component.type.ContainerComponent
import net.minecraft.entity.Entity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.item.BlockItem
import net.minecraft.item.ItemStack
import net.minecraft.item.ItemUsageContext
import net.minecraft.item.tooltip.TooltipData
import net.minecraft.util.ActionResult
import net.minecraft.util.Hand
import net.minecraft.util.TypedActionResult
import net.minecraft.util.collection.DefaultedList
import net.minecraft.world.World
import net.neoforged.neoforge.event.EventHooks
import java.util.*

open class CoolerBlockItem(settings: Settings): BlockItem(BlockCompendium.COOLER, settings) {

    override fun inventoryTick(stack: ItemStack, world: World, entity: Entity, slot: Int, selected: Boolean) {
        if (!world.isClient && entity is PlayerEntity && entity.currentScreenHandler !is CoolerBlockItemScreenHandler && !entity.isCreative && !entity.isSpectator && !entity.isInvulnerable && !entity.abilities.invulnerable && entity.canConsume(false)) {
            val container = stack.get(DataComponentTypes.CONTAINER)
            if (container != null) {
                val rawInventory = DefaultedList.ofSize(1, ItemStack.EMPTY)
                container.copyTo(rawInventory)
                val foodStack = rawInventory[0]
                if (!foodStack.isEmpty && foodStack.getFoodProperties(entity) != null && !entity.itemCooldownManager.isCoolingDown(foodStack.item)) {
                    val beforeCopy = foodStack.copy()
                    var remainder = foodStack.finishUsing(world, entity)
                    remainder = EventHooks.onItemUseFinish(entity, beforeCopy, 0, remainder)
                    if (!remainder.isEmpty && remainder.getFoodProperties(entity) == null) {
                        // Return bowls/bottles to player inventory instead of jamming the cooler slot
                        rawInventory[0] = ItemStack.EMPTY
                        if (!entity.inventory.insertStack(remainder)) {
                            entity.dropItem(remainder, false)
                        }
                    } else {
                        rawInventory[0] = remainder
                    }
                    stack.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(rawInventory))
                }
            }
        }
        super.inventoryTick(stack, world, entity, slot, selected)
    }

    override fun useOnBlock(context: ItemUsageContext): ActionResult {
        if(context.player?.isSneaking == true)
            return use(context.world, context.player, context.hand).result
        return super.useOnBlock(context)
    }

    override fun use(world: World, player: PlayerEntity?, hand: Hand): TypedActionResult<ItemStack> {
        if(!world.isClient) player?.let {
            val stack = player.getStackInHand(hand)
            ItemScreenHandlerFactory.open(player, this, hand, stack, ::CoolerBlockItemScreenHandler)
            return TypedActionResult.success(stack)
        }
        return super.use(world, player, hand)
    }


    override fun getTooltipData(stack: ItemStack): Optional<TooltipData> {
        val container = stack.get(DataComponentTypes.CONTAINER) ?: return Optional.empty()
        val rawInventory = DefaultedList.ofSize(1, ItemStack.EMPTY)
        container.copyTo(rawInventory)
        return if (!rawInventory[0].isEmpty) {
            Optional.of(CoolerTooltipData(BundleContentsComponent(rawInventory)))
        } else {
            Optional.empty()
        }
    }

    data class CoolerTooltipData(val contents: BundleContentsComponent) : TooltipData

    companion object {
        fun create(settings: Settings): CoolerBlockItem = if (KibeMod.TRINKET) CurioCoolerBlockItem(settings) else CoolerBlockItem(settings)
    }

}