package io.github.lucaargolo.kibe.data.state

import net.minecraft.inventory.Inventories
import net.minecraft.item.ItemStack
import net.minecraft.nbt.NbtCompound
import net.minecraft.registry.RegistryWrapper
import net.minecraft.server.MinecraftServer
import net.minecraft.util.collection.DefaultedList
import net.minecraft.world.PersistentState

class EntangledChestState : PersistentState() {

    private var inventoryMap = mutableMapOf<String, DefaultedList<ItemStack>>()

    private fun createInventory(colorCode: String) {
        inventoryMap[colorCode] = DefaultedList.ofSize(27, ItemStack.EMPTY)
    }

    private fun hasInventory(colorCode: String): Boolean {
        return inventoryMap[colorCode] != null
    }

    fun writeChannelNbt(colorCode: String, target: NbtCompound, registryLookup: RegistryWrapper.WrapperLookup) {
        val inv = inventoryMap[colorCode] ?: return
        Inventories.writeNbt(target, inv, registryLookup)
    }

    override fun writeNbt(tag: NbtCompound, registryLookup: RegistryWrapper.WrapperLookup): NbtCompound {
        inventoryMap.forEach { (colorCode, inventory) ->
            val subTag = NbtCompound()
            Inventories.writeNbt(subTag, inventory, registryLookup)
            tag.put(colorCode, subTag)
        }
        return tag
    }

    private val invMaxStackAmount = 64

    fun size(colorCode: String): Int {
        if (!hasInventory(colorCode)) createInventory(colorCode)
        return inventoryMap[colorCode]!!.size
    }

    fun isEmpty(colorCode: String): Boolean {
        if (!hasInventory(colorCode)) createInventory(colorCode)
        return inventoryMap[colorCode]!!.all { it.isEmpty }
    }

    fun getStack(slot: Int, colorCode: String): ItemStack {
        if (!hasInventory(colorCode)) createInventory(colorCode)
        return inventoryMap[colorCode]!![slot]
    }

    fun removeStack(slot: Int, amount: Int, colorCode: String): ItemStack {
        if (!hasInventory(colorCode)) createInventory(colorCode)
        val res = Inventories.splitStack(inventoryMap[colorCode]!!, slot, amount)
        if (!res.isEmpty) markDirty()
        return res
    }

    fun removeStack(slot: Int, colorCode: String): ItemStack {
        if (!hasInventory(colorCode)) createInventory(colorCode)
        val res = Inventories.removeStack(inventoryMap[colorCode]!!, slot)
        if (!res.isEmpty) markDirty()
        return res
    }

    fun setStack(slot: Int, stack: ItemStack?, colorCode: String) {
        if (!hasInventory(colorCode)) createInventory(colorCode)
        val safe = stack ?: ItemStack.EMPTY
        inventoryMap[colorCode]!![slot] = safe
        if (safe.count > invMaxStackAmount) {
            safe.count = invMaxStackAmount
        }
        markDirty()
    }

    fun clear(colorCode: String) {
        if (!hasInventory(colorCode)) createInventory(colorCode)
        inventoryMap[colorCode]!!.clear()
        markDirty()
    }

    companion object {

        fun getPersistentState(server: MinecraftServer, key: String): EntangledChestState {
            return server.overworld.persistentStateManager.getOrCreate(getPersistentStateType(), key)
        }

        fun getPersistentStateType(): Type<EntangledChestState> {
            return Type(
                ::EntangledChestState,
                { tag, lookup ->
                    val state = EntangledChestState()
                    tag.keys.forEach {
                        val tempInventory = DefaultedList.ofSize(27, ItemStack.EMPTY)
                        Inventories.readNbt(tag.get(it) as NbtCompound, tempInventory, lookup)
                        state.inventoryMap[it] = tempInventory
                    }
                    state
                },
                null
            )
        }

    }

}
