package io.github.lucaargolo.kibe.blockentity

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import io.github.lucaargolo.kibe.utils.SyncableBlockEntity
import io.github.lucaargolo.kibe.utils.helper.FluidHelper
import net.minecraft.block.BlockState
import net.minecraft.component.ComponentMap
import net.minecraft.component.DataComponentTypes
import net.minecraft.fluid.Fluids
import net.minecraft.nbt.NbtCompound
import net.minecraft.registry.Registries
import net.minecraft.registry.RegistryWrapper.WrapperLookup
import net.minecraft.state.property.Properties
import net.minecraft.util.Identifier
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.world.World
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.FluidType
import net.neoforged.neoforge.fluids.FluidUtil
import net.neoforged.neoforge.fluids.SimpleFluidContent
import net.neoforged.neoforge.fluids.capability.templates.FluidTank

class TankBlockEntity(pos: BlockPos, state: BlockState): SyncableBlockEntity(BlockEntityCompendium.TANK, pos, state) {

    var lastRenderedFluid = 0f
    var tickDelay = 0
    val tank = object : FluidTank(CAPACITY_MB) {
        override fun onContentsChanged() {
            markDirtyAndSync()
        }
    }

    val isEmpty: Boolean
        get() = tank.isEmpty

    fun markDirtyAndSync() {
        markDirty()
        if (world?.isClient == false) {
            sync()
        }
    }

    override fun writeNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        FluidHelper.writeTank(tag, tank, registryLookup)
    }

    override fun readNbt(tag: NbtCompound, registryLookup: WrapperLookup) {
        super.readNbt(tag, registryLookup)
        FluidHelper.readTank(tag, tank, registryLookup)
    }

    override fun writeClientNbt(tag: NbtCompound, registryLookup: WrapperLookup) = tag.also { writeNbt(it, registryLookup) }

    override fun readClientNbt(tag: NbtCompound, registryLookup: WrapperLookup) = readNbt(tag, registryLookup)

    override fun addComponents(builder: ComponentMap.Builder) {
        if (!tank.isEmpty) {
            builder.add(ComponentTypeCompendium.FLUID_CONTENT, SimpleFluidContent.copyOf(tank.fluid))
        }
    }

    override fun readComponents(components: ComponentsAccess) {
        val fluidContent = components.get(ComponentTypeCompendium.FLUID_CONTENT)
        if (fluidContent != null) {
            tank.fluid = fluidContent.copy()
            return
        }
        // Legacy CUSTOM_DATA fallback so old tanks keep their stored fluid on placement
        components.get(DataComponentTypes.CUSTOM_DATA)?.let { customData ->
            val nbt = customData.copyNbt()
            if (nbt.contains("variant")) {
                val fluidIdStr = nbt.getCompound("variant").getString("fluid")
                val fluid = if (fluidIdStr.isNotEmpty()) {
                    Identifier.tryParse(fluidIdStr)?.let { Registries.FLUID.get(it) } ?: Fluids.EMPTY
                } else Fluids.EMPTY
                val mb = (nbt.getLong("amount") / 81L).toInt().coerceIn(0, CAPACITY_MB)
                tank.fluid = if (fluid != Fluids.EMPTY && mb > 0) FluidStack(fluid, mb) else FluidStack.EMPTY
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun removeFromCopiedStackNbt(nbt: NbtCompound) {
        nbt.remove("Fluid")
        nbt.remove("variant")
        nbt.remove("amount")
    }

    companion object {
        const val CAPACITY_MB = FluidType.BUCKET_VOLUME * 16

        fun tick(world: World, pos: BlockPos, state: BlockState, entity: TankBlockEntity) {
            if (world.isClient) return
            if (KibeMod.CONFIG.miscellaneousModule.tanksChangeLights) {
                val fluid = if (entity.isEmpty) Fluids.EMPTY else entity.tank.fluid.fluid
                val luminance = fluid.defaultState.blockState.luminance
                if (luminance != state[Properties.LEVEL_15]) {
                    world.setBlockState(pos, state.with(Properties.LEVEL_15, luminance))
                }
            }
            if (entity.tickDelay++ < 10) return else entity.tickDelay = 0
            if (entity.isEmpty) return
            Direction.entries.forEach { dir ->
                if (dir == Direction.UP) return@forEach
                val targetPos = pos.add(dir.vector)
                if (!world.isChunkLoaded(targetPos)) return@forEach
                val otherTank = (world.getBlockEntity(targetPos) as? TankBlockEntity) ?: return@forEach

                if (dir == Direction.DOWN) {
                    FluidUtil.tryFluidTransfer(otherTank.tank, entity.tank, entity.tank.fluidAmount, true)
                } else if (entity.tank.fluidAmount > otherTank.tank.fluidAmount) {
                    val transfer = (entity.tank.fluidAmount - otherTank.tank.fluidAmount) / 2
                    if (transfer > 0) {
                        FluidUtil.tryFluidTransfer(otherTank.tank, entity.tank, transfer, true)
                    }
                }
            }
        }
    }

}
