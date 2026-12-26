package io.github.lucaargolo.kibe.blockentity

import io.github.lucaargolo.kibe.block.EntangledChest
import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import io.github.lucaargolo.kibe.data.state.EntangledChestState
import io.github.lucaargolo.kibe.utils.SyncableBlockEntity
import net.minecraft.block.BlockState
import net.minecraft.component.ComponentMap
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.inventory.Inventories
import net.minecraft.inventory.Inventory
import net.minecraft.item.ItemStack
import net.minecraft.nbt.NbtCompound
import net.minecraft.registry.RegistryWrapper.WrapperLookup
import net.minecraft.screen.ScreenHandler
import net.minecraft.server.world.ServerWorld
import net.minecraft.util.DyeColor
import net.minecraft.util.collection.DefaultedList
import net.minecraft.util.math.BlockPos
import net.minecraft.world.World

class EntangledChestEntity(pos: BlockPos, state: BlockState): SyncableBlockEntity(BlockEntityCompendium.ENTANGLED_CHEST, pos, state), Inventory {

    var inventory: DefaultedList<ItemStack> = DefaultedList.ofSize(27, ItemStack.EMPTY)

    val runeColors : Array<DyeColor> = arrayOf(DyeColor.WHITE, DyeColor.WHITE, DyeColor.WHITE, DyeColor.WHITE, DyeColor.WHITE, DyeColor.WHITE, DyeColor.WHITE, DyeColor.WHITE)

    private var cachedColorCode: String? = null
    val colorCode : String
        get() = cachedColorCode ?: computeColorCode().also { cachedColorCode = it }

    fun invalidateColorCode() {
        cachedColorCode = null
    }

    private fun computeColorCode(): String {
        val sb = StringBuilder(8)
        for (color in runeColors) {
            sb.append(Integer.toHexString(color.id))
        }
        return sb.toString()
    }

    var key = EntangledChest.DEFAULT_KEY
    var owner = ""

    private fun hasPersistentState(): Boolean = hasWorld() && !world!!.isClient

    private fun getPersistentState(): EntangledChestState? {
        return (world as? ServerWorld)?.let { serverWorld ->
            EntangledChestState.getPersistentState(serverWorld.server, key)
        }
    }

    override fun markDirty() {
        cachedColorCode = null
        if (hasPersistentState()) {
            getPersistentState()!!.markDirty()
        }
        super.markDirty()
    }

    private var lastComparatorOutput = 0
    var isBeingCompared = false

    fun getComparatorOutput(): Int {
        val comparatorOutput = ScreenHandler.calculateComparatorOutput(this as Inventory)
        isBeingCompared = true
        lastComparatorOutput = comparatorOutput
        return comparatorOutput
    }

    override fun readNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        super.readNbt(tag, registryLookup)
        (0 until runeColors.size).forEach { idx ->
            runeColors[idx] = DyeColor.byName(tag.getString("rune${idx+1}"), DyeColor.WHITE) ?: DyeColor.WHITE
        }
        invalidateColorCode()
        key = tag.getString("key").ifEmpty { EntangledChest.DEFAULT_KEY }
        owner = tag.getString("owner")
        isBeingCompared = tag.getBoolean("isBeingCompared")
        lastComparatorOutput = tag.getInt("lastComparatorOutput")
    }

    override fun readClientNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        (0 until runeColors.size).forEach { idx ->
            runeColors[idx] = DyeColor.byName(tag.getString("rune${idx+1}"), DyeColor.WHITE) ?: DyeColor.WHITE
        }
        invalidateColorCode()
        key = tag.getString("key").ifEmpty { EntangledChest.DEFAULT_KEY }
        owner = tag.getString("owner")
    }

    override fun writeNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        super.writeNbt(tag, registryLookup)
        runeColors.forEachIndexed { idx, col ->
            tag.putString("rune${idx+1}", col.getName())
        }
        tag.putString("key", key)
        tag.putString("owner", owner)
        tag.putBoolean("isBeingCompared", isBeingCompared)
        tag.putInt("lastComparatorOutput", lastComparatorOutput)
        // Only serialize this single channel instead of all channels across the server
        if (hasPersistentState()) {
            getPersistentState()?.writeChannelNbt(colorCode, tag, registryLookup)
        }
    }

    override fun writeClientNbt(tag: NbtCompound, registryLookup: WrapperLookup): NbtCompound {
        runeColors.forEachIndexed { idx, col ->
            tag.putString("rune${idx+1}", col.getName())
        }
        tag.putString("key", key)
        tag.putString("owner", owner)
        return tag
    }

    override fun addComponents(builder: ComponentMap.Builder) {
        builder.add(ComponentTypeCompendium.RUNE_SET, runeColors.toList())
        builder.add(ComponentTypeCompendium.ENTANGLED_KEY, key)
        builder.add(ComponentTypeCompendium.OWNER, owner)
    }

    override fun readComponents(components: ComponentsAccess) {
        components.get(ComponentTypeCompendium.RUNE_SET)?.forEachIndexed { index, component ->
            if (index < this.runeColors.size) {
                this.runeColors[index] = component
            }
        }
        invalidateColorCode()
        components.get(ComponentTypeCompendium.ENTANGLED_KEY)?.let { this.key = it }
        components.get(ComponentTypeCompendium.OWNER)?.let { this.owner = it }
    }

    @Deprecated("Deprecated in Java", ReplaceWith("nbt.remove(\"Items\")"))
    override fun removeFromCopiedStackNbt(nbt: NbtCompound) {
        (1..8).forEach {
            nbt.remove("rune$it")
        }
        nbt.remove("key")
        nbt.remove("owner")
    }

    override fun size(): Int {
        return if (hasPersistentState()) getPersistentState()!!.size(colorCode)
        else inventory.size
    }

    override fun isEmpty(): Boolean {
        return if (hasPersistentState()) getPersistentState()!!.isEmpty(colorCode)
        else inventory.all { it.isEmpty }
    }

    override fun getStack(slot: Int): ItemStack {
        return if (hasPersistentState()) getPersistentState()!!.getStack(slot, colorCode)
        else inventory[slot]
    }

    override fun removeStack(slot: Int, amount: Int): ItemStack {
        return if (hasPersistentState()) getPersistentState()!!.removeStack(slot, amount, colorCode)
        else Inventories.splitStack(inventory, slot, amount)
    }

    override fun removeStack(slot: Int): ItemStack {
        return if (hasPersistentState()) getPersistentState()!!.removeStack(slot, colorCode)
        else Inventories.removeStack(this.inventory, slot)
    }

    override fun setStack(slot: Int, stack: ItemStack?) {
        if (hasPersistentState()) getPersistentState()!!.setStack(slot, stack, colorCode)
        else {
            val safe = stack ?: ItemStack.EMPTY
            inventory[slot] = safe
            if (safe.count > maxCountPerStack) {
                safe.count = maxCountPerStack
            }
        }
    }

    override fun clear() {
        if (hasPersistentState()) {
            getPersistentState()!!.clear(colorCode)
            markDirty()
        } else {
            inventory.clear()
        }
    }

    override fun canPlayerUse(player: PlayerEntity?): Boolean {
        return if (world?.getBlockEntity(pos) != this) {
            false
        } else {
            player != null && player.squaredDistanceTo(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5) <= 64.0
        }
    }

    companion object {

        fun tick(world: World, pos: BlockPos, state: BlockState, entity: EntangledChestEntity) {
            if (!world.isClient && entity.isBeingCompared) {
                val comparatorOutput = ScreenHandler.calculateComparatorOutput(entity as Inventory)
                if (comparatorOutput != entity.lastComparatorOutput) {
                    entity.lastComparatorOutput = comparatorOutput
                    world.updateComparators(pos, state.block)
                }
            }
        }
    }

}
