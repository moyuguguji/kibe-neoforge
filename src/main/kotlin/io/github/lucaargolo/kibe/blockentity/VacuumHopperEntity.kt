package io.github.lucaargolo.kibe.blockentity

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.fluid.FluidCompendium
import io.github.lucaargolo.kibe.mixin.ExperienceOrbEntityAccessor
import io.github.lucaargolo.kibe.recipes.RecipeTypeCompendium
import io.github.lucaargolo.kibe.recipes.vacuum.VacuumHopperRecipe
import io.github.lucaargolo.kibe.utils.SyncableBlockEntity
import io.github.lucaargolo.kibe.utils.XpUtils
import io.github.lucaargolo.kibe.utils.helper.FluidHelper
import net.minecraft.block.BlockState
import net.minecraft.entity.Entity
import net.minecraft.entity.ExperienceOrbEntity
import net.minecraft.entity.ItemEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.inventory.Inventories
import net.minecraft.inventory.SidedInventory
import net.minecraft.item.ItemStack
import net.minecraft.nbt.NbtCompound
import net.minecraft.recipe.RecipeEntry
import net.minecraft.recipe.input.RecipeInput
import net.minecraft.registry.RegistryWrapper.WrapperLookup
import net.minecraft.screen.PropertyDelegate
import net.minecraft.server.world.ServerWorld
import net.minecraft.state.property.Properties
import net.minecraft.util.Identifier
import net.minecraft.util.collection.DefaultedList
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Box
import net.minecraft.util.math.Direction
import net.minecraft.util.math.Vec3d
import net.minecraft.world.World
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.FluidType
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.fluids.capability.templates.FluidTank

class VacuumHopperEntity(pos: BlockPos, state: BlockState): SyncableBlockEntity(BlockEntityCompendium.VACUUM_HOPPER, pos, state), SidedInventory {

    private var processingRecipe: Identifier? = null
    private var processingTicks = 0
    private var totalProcessingTicks = 0

    val propertyDelegate = object: PropertyDelegate {
        override fun get(index: Int): Int {
            return when(index) {
                0 -> processingTicks
                1 -> totalProcessingTicks
                else -> 0
            }
        }

        override fun set(index: Int, value: Int) {
            when(index) {
                0 -> processingTicks = value
                1 -> totalProcessingTicks = value
            }
        }

        override fun size() = 2
    }

    var inventory: DefaultedList<ItemStack> = DefaultedList.ofSize(11, ItemStack.EMPTY)
    val tank = object : FluidTank(FluidType.BUCKET_VOLUME * 16, { it.fluid == FluidCompendium.LIQUID_XP }) {
        override fun onContentsChanged() {
            markDirty()
        }
    }
    val input = Input()

    private fun addLiquidXp(mb: Int): Int {
        if (mb <= 0) return 0
        return tank.fill(FluidStack(FluidCompendium.LIQUID_XP, mb), IFluidHandler.FluidAction.EXECUTE)
    }

    override fun markDirty() {
        super.markDirty()
        if (world?.isClient == false) sync()
    }

    override fun writeNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        FluidHelper.writeTank(tag, tank, registryLookup)
        Inventories.writeNbt(tag, inventory, registryLookup)
    }

    override fun writeClientNbt(tag: NbtCompound, registryLookup: WrapperLookup) = tag.also { writeNbt(it, registryLookup) }

    override fun readNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        super.readNbt(tag, registryLookup)
        FluidHelper.readTank(tag, tank, registryLookup)
        Inventories.readNbt(tag, inventory, registryLookup)
    }

    override fun readClientNbt(tag: NbtCompound, registryLookup: WrapperLookup) = readNbt(tag, registryLookup)

    fun addStack(stack: ItemStack): ItemStack {
        if (stack.isEmpty) return ItemStack.EMPTY
        var modifiableStack = stack.copy()
        var modified = false
        inventory.forEachIndexed { id, stk ->
            if (id >= 9 || modifiableStack.isEmpty) return@forEachIndexed
            if (stk.isEmpty) {
                inventory[id] = modifiableStack.copy()
                modifiableStack = ItemStack.EMPTY
                modified = true
            } else if (ItemStack.areItemsAndComponentsEqual(stk, modifiableStack) && stk.count < stk.maxCount) {
                val space = stk.maxCount - stk.count
                val transfer = minOf(space, modifiableStack.count)
                stk.increment(transfer)
                modifiableStack.decrement(transfer)
                modified = true
                if (modifiableStack.isEmpty) {
                    modifiableStack = ItemStack.EMPTY
                }
            }
        }
        if (modified) {
            markDirty()
        }
        return modifiableStack
    }

    override fun size() = inventory.size

    override fun isEmpty() = inventory.all { it.isEmpty }

    override fun getStack(slot: Int) = inventory[slot]

    override fun removeStack(slot: Int, amount: Int): ItemStack = Inventories.splitStack(inventory, slot, amount)

    override fun removeStack(slot: Int): ItemStack = Inventories.removeStack(this.inventory, slot)

    override fun setStack(slot: Int, stack: ItemStack?) {
        val safe = stack ?: ItemStack.EMPTY
        inventory[slot] = safe
        if (safe.count > maxCountPerStack) {
            safe.count = maxCountPerStack
        }
    }

    override fun clear() = inventory.clear()

    override fun canPlayerUse(player: PlayerEntity?): Boolean {
        return if (world?.getBlockEntity(pos) != this) {
            false
        } else {
            player != null && player.squaredDistanceTo(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5) <= 64.0
        }
    }

    override fun getAvailableSlots(side: Direction?) = SLOTS

    override fun canInsert(slot: Int, stack: ItemStack, dir: Direction?) = slot == 9

    override fun canExtract(slot: Int, stack: ItemStack?, dir: Direction?) = slot != 9

    inner class Input : RecipeInput {
        fun getParent() = this@VacuumHopperEntity

        override fun getStackInSlot(slot: Int) = inventory[9]

        override fun getSize() = 1
    }

    companion object {
        private val SLOTS = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10)

        fun tick(world: World, pos: BlockPos, state: BlockState, entity: VacuumHopperEntity) {
            var actualProcessingRecipe: RecipeEntry<*>? = null
            (world as? ServerWorld)?.let { serverWorld ->
                if (entity.processingRecipe == null) {
                    if (!entity.getStack(9).isEmpty) {
                        actualProcessingRecipe = serverWorld.server.recipeManager.getFirstMatch(RecipeTypeCompendium.VACUUM_HOPPER, entity.input, world).orElseGet { null }
                    }
                } else {
                    serverWorld.server.recipeManager.get(entity.processingRecipe).ifPresent {
                        if (it.value is VacuumHopperRecipe) {
                            actualProcessingRecipe = it
                        }
                    }
                }
                entity.processingRecipe = actualProcessingRecipe?.id
                actualProcessingRecipe?.let { entry ->
                    val recipe = entry.value as VacuumHopperRecipe
                    if (recipe.matches(entity.input, serverWorld)) {
                        entity.totalProcessingTicks = recipe.ticks
                        if (entity.processingTicks++ >= recipe.ticks) {
                            recipe.craft(entity.input, world.registryManager)
                            entity.processingRecipe = null
                            entity.processingTicks = 0
                            entity.totalProcessingTicks = 0
                        }
                    } else {
                        entity.processingRecipe = null
                        entity.processingTicks = 0
                        entity.totalProcessingTicks = 0
                    }
                }
                if (actualProcessingRecipe == null) {
                    entity.processingRecipe = null
                    entity.processingTicks = 0
                    entity.totalProcessingTicks = 0
                }
            }

            if (!state[Properties.ENABLED]) return
            val pos1 = BlockPos(pos.x - 8, pos.y - 8, pos.z - 8)
            val pos2 = BlockPos(pos.x + 8, pos.y + 8, pos.z + 8)
            val vecPos = Vec3d(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5)
            val validEntities = world.getOtherEntities(null, Box.enclosing(pos1, pos2)) {
                (it is ItemEntity && !(it.persistentData.getBoolean("PreventRemoteMovement") && !it.persistentData.getBoolean("AllowMachineRemoteMovement"))) ||
                    it is ExperienceOrbEntity
            }
            validEntities?.forEach {
                val distance: Double = it.pos.distanceTo(vecPos)
                if (!world.isClient && distance < 1.0) {
                    if (it is ExperienceOrbEntity) {
                        val orbAccessor = it as ExperienceOrbEntityAccessor
                        var xpPerOrb = orbAccessor.amount
                        if (KibeMod.CONFIG.miscellaneousModule.preventXpBonusExploit && it.persistentData.getBoolean(XpShowerBlockEntity.SHOWER_ORB_TAG)) {
                            val baseXp = it.persistentData.getInt(XpShowerBlockEntity.SHOWER_BASE_XP_TAG)
                            if (baseXp > 0) {
                                xpPerOrb = minOf(xpPerOrb, baseXp)
                            }
                        }
                        val orbCount = orbAccessor.pickingCount.coerceAtLeast(1)
                        if (xpPerOrb > 0) {
                            val maxAbsorbableXp = entity.tank.space / XpUtils.MB_PER_XP
                            val orbsCanAbsorb = (maxAbsorbableXp / xpPerOrb).coerceAtMost(orbCount)
                            if (orbsCanAbsorb > 0) {
                                entity.addLiquidXp(xpPerOrb * orbsCanAbsorb * XpUtils.MB_PER_XP)
                                if (orbsCanAbsorb >= orbCount) {
                                    it.remove(Entity.RemovalReason.DISCARDED)
                                } else {
                                    orbAccessor.setPickingCount(orbCount - orbsCanAbsorb)
                                }
                            }
                        }
                    }
                    if (it is ItemEntity) {
                        val remaining = entity.addStack(it.stack)
                        if (remaining.isEmpty) {
                            it.remove(Entity.RemovalReason.DISCARDED)
                        } else if (remaining.count != it.stack.count) {
                            it.stack = remaining
                        }
                    }
                }
                val vel = it.pos.relativize(vecPos).normalize().multiply(0.1)
                it.addVelocity(vel.x, vel.y, vel.z)
            }
        }
    }

}
