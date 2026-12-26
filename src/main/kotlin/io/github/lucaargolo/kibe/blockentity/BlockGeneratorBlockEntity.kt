package io.github.lucaargolo.kibe.blockentity

import io.github.lucaargolo.kibe.block.BlockCompendium
import io.github.lucaargolo.kibe.block.BlockGenerator
import io.github.lucaargolo.kibe.utils.SyncableBlockEntity
import net.minecraft.block.Block
import net.minecraft.block.BlockState
import net.minecraft.block.Blocks
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.inventory.Inventories
import net.minecraft.inventory.SidedInventory
import net.minecraft.item.ItemStack
import net.minecraft.nbt.NbtCompound
import net.minecraft.registry.Registries
import net.minecraft.registry.RegistryWrapper.WrapperLookup
import net.minecraft.util.Identifier
import net.minecraft.util.collection.DefaultedList
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.MathHelper
import net.minecraft.world.World

class BlockGeneratorBlockEntity: SyncableBlockEntity, SidedInventory {

    var generator: BlockGenerator
    var block: Block
    var rate: Float

    constructor(pos: BlockPos, state: BlockState): super(BlockEntityCompendium.BLOCK_GENERATOR, pos, state) {
        this.generator = BlockCompendium.COBBLESTONE_GENERATOR_MK1
        this.block = Blocks.COBBLESTONE
        this.rate = 0.01f
    }

    constructor(generator: BlockGenerator, block: Block, rate: Float, pos: BlockPos, state: BlockState): super(BlockEntityCompendium.BLOCK_GENERATOR, pos, state) {
        this.generator = generator
        this.block = block
        this.rate = rate
    }

    var inventory: DefaultedList<ItemStack> = DefaultedList.ofSize(27, ItemStack.EMPTY)
    var lastRenderProgress: Float = 0f
    var renderProgress: Float = 0f
    var progress: Float = 0f

    override fun writeNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        Inventories.writeNbt(tag, inventory, registryLookup)
        tag.putString("generator", Registries.BLOCK.getId(generator).toString())
        tag.putString("block", Registries.BLOCK.getId(block).toString())
        tag.putFloat("rate", rate)
        tag.putFloat("progress", progress)
    }

    override fun readNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        super.readNbt(tag, registryLookup)
        Inventories.readNbt(tag, inventory, registryLookup)
        generator = Registries.BLOCK.get(Identifier.of(tag.getString("generator"))) as? BlockGenerator ?: BlockCompendium.COBBLESTONE_GENERATOR_MK1
        block = Registries.BLOCK.get(Identifier.of(tag.getString("block")))
        rate = tag.getFloat("rate").coerceIn(0f, 64f)
        progress = tag.getFloat("progress").coerceAtLeast(0f)
    }

    override fun writeClientNbt(tag: NbtCompound, registryLookup: WrapperLookup): NbtCompound {
        tag.putString("block", Registries.BLOCK.getId(block).toString())
        tag.putFloat("rate", rate)
        return tag
    }

    override fun readClientNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        block = Registries.BLOCK.get(Identifier.of(tag.getString("block")))
        rate = tag.getFloat("rate")
    }

    override fun size() = inventory.size

    override fun isEmpty() = inventory.all { it.isEmpty }

    override fun getStack(slot: Int) = inventory[slot]

    override fun removeStack(slot: Int, amount: Int): ItemStack = Inventories.splitStack(inventory, slot, amount)

    override fun removeStack(slot: Int): ItemStack = Inventories.removeStack(this.inventory, slot)

    override fun setStack(slot: Int, stack: ItemStack) {
        inventory[slot] = stack
        if (stack.count > maxCountPerStack) {
            stack.count = maxCountPerStack
        }
    }

    override fun clear()  = inventory.clear()

    override fun canPlayerUse(player: PlayerEntity): Boolean {
        return world?.getBlockEntity(pos)?.let { it == this && player.squaredDistanceTo(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5) <= 64.0 } ?: false
    }

    override fun getAvailableSlots(side: Direction?) = SLOTS

    override fun canInsert(slot: Int, stack: ItemStack, dir: Direction?) = false

    override fun canExtract(slot: Int, stack: ItemStack?, dir: Direction?) = true

    companion object {

        private val SLOTS = IntArray(27) { it }

        fun tick(world: World, pos: BlockPos, state: BlockState, entity: BlockGeneratorBlockEntity) {
            entity.renderProgress += entity.rate
            if (world.isClient) return
            entity.progress += entity.rate
            if (entity.progress >= 1f) {
                var remaining = MathHelper.floor(entity.progress)
                entity.progress -= remaining
                var modified = false
                var slot = 0
                while (remaining > 0 && slot < 27) {
                    val slotStack = entity.inventory[slot]
                    if (slotStack.isEmpty) {
                        val toAdd = minOf(remaining, entity.block.asItem().maxCount)
                        if (toAdd <= 0) break
                        entity.inventory[slot] = ItemStack(entity.block, toAdd)
                        remaining -= toAdd
                        modified = true
                    } else if (slotStack.isOf(entity.block.asItem()) && slotStack.count < slotStack.maxCount) {
                        val space = slotStack.maxCount - slotStack.count
                        val toAdd = minOf(remaining, space)
                        slotStack.increment(toAdd)
                        remaining -= toAdd
                        modified = true
                    }
                    slot++
                }
                if (remaining > 0) {
                    // Inventory full; discard overflow progress
                    entity.progress = 0f
                }
                if (modified) {
                    entity.markDirty()
                }
            }
        }

    }


}