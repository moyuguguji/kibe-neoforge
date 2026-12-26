package io.github.lucaargolo.kibe.menu

import io.github.lucaargolo.kibe.item.CoolerBlockItem
import net.minecraft.component.DataComponentTypes
import net.minecraft.component.type.ContainerComponent
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.entity.player.PlayerInventory
import net.minecraft.inventory.Inventories
import net.minecraft.inventory.Inventory
import net.minecraft.item.ItemStack
import net.minecraft.screen.ScreenHandler
import net.minecraft.screen.slot.Slot
import net.minecraft.screen.slot.SlotActionType
import net.minecraft.util.Hand
import net.minecraft.util.collection.DefaultedList
import net.minecraft.world.World

class CoolerBlockItemScreenHandler(syncId: Int, val playerInventory: PlayerInventory, val hand: Hand, val world: World, val stack: ItemStack): ScreenHandler(ScreenHandlerCompendium.COOLER_ITEM, syncId)  {

    val rawInventory = DefaultedList.ofSize(1, ItemStack.EMPTY)

    val inventory = object: Inventory {
        override fun markDirty() {}
        override fun clear() = rawInventory.clear()
        override fun getStack(slot: Int) = rawInventory[slot]
        override fun removeStack(slot: Int, amount: Int): ItemStack = Inventories.splitStack(rawInventory, slot, amount)
        override fun removeStack(slot: Int): ItemStack = Inventories.removeStack(rawInventory, slot)
        override fun setStack(slot: Int, stack: ItemStack?) {
            val safeStack = stack ?: ItemStack.EMPTY
            rawInventory[slot] = safeStack
            if (safeStack.count > maxCountPerStack) {
                safeStack.count = maxCountPerStack
            }
        }
        override fun isEmpty() = rawInventory[0].isEmpty
        override fun canPlayerUse(player: PlayerEntity?) = player != null && canUse(player)
        override fun size() = 1
    }

    init {
        stack.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).copyTo(rawInventory)
        checkSize(inventory, 1)
        inventory.onOpen(playerInventory.player)

        addSlot(object: Slot(inventory, 0, 8+18*4, 18) {
            override fun canInsert(stack: ItemStack) = stack.contains(DataComponentTypes.FOOD) || stack.getFoodProperties(playerInventory.player) != null
        })

        (0..2).forEach { n ->
            (0..8).forEach { m ->
                addSlot(Slot(playerInventory, m + n * 9 + 9, 8 + m * 18, 49 + n*18))
            }
        }

        (0..8).forEach { n ->
            addSlot(Slot(playerInventory, n, 8 + n * 18, 107))
        }
    }

    private fun isLockedSlot(slotIndex: Int): Boolean {
        if (hand != Hand.MAIN_HAND || slotIndex !in 0 until slots.size) return false
        val slot = slots[slotIndex]
        return slot.inventory === playerInventory && slot.index == playerInventory.selectedSlot
    }

    override fun onSlotClick(i: Int, j: Int, actionType: SlotActionType?, playerEntity: PlayerEntity?) {
        val player = playerEntity ?: playerInventory.player
        if (!canUse(player)) return
        if (isLockedSlot(i)) return
        if (actionType == SlotActionType.SWAP) {
            if (hand == Hand.MAIN_HAND && j == playerInventory.selectedSlot) return
            if (hand == Hand.OFF_HAND && j == PlayerInventory.OFF_HAND_SLOT) return
        }
        super.onSlotClick(i, j, actionType, playerEntity)
        this.onContentChanged(this.inventory)
    }

    override fun onContentChanged(inventory: Inventory?) {
        super.onContentChanged(inventory)
        val player = playerInventory.player
        if (!canUse(player)) return
        val coolerStack = player.getStackInHand(hand)
        if (coolerStack.item is CoolerBlockItem) {
            coolerStack.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(this.rawInventory))
        }
    }

    override fun quickMove(player: PlayerEntity?, invSlot: Int): ItemStack {
        val activePlayer = player ?: playerInventory.player
        if (!canUse(activePlayer)) return ItemStack.EMPTY
        if (invSlot !in 0 until slots.size || isLockedSlot(invSlot)) return ItemStack.EMPTY
        var itemStack = ItemStack.EMPTY
        val slot = this.slots[invSlot]
        if (slot.hasStack()) {
            val itemStack2 = slot.stack
            itemStack = itemStack2.copy()
            if (invSlot < 1) {
                if (!insertItem(itemStack2, 1, this.slots.size, true)) {
                    return ItemStack.EMPTY
                }
            } else if (!insertItem(itemStack2, 0, 1, false)) {
                return ItemStack.EMPTY
            }
            if (itemStack2.isEmpty) {
                slot.stack = ItemStack.EMPTY
            } else {
                slot.markDirty()
            }
        }
        return itemStack
    }

    override fun canUse(player: PlayerEntity): Boolean {
        val held = player.getStackInHand(hand)
        if (held.isEmpty || held.item !is CoolerBlockItem) return false
        return world.isClient || held === stack
    }

}
