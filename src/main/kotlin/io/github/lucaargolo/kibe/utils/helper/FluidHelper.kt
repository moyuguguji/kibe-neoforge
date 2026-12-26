package io.github.lucaargolo.kibe.utils.helper

import io.github.lucaargolo.kibe.utils.XpUtils
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.fluid.Fluids
import net.minecraft.nbt.NbtCompound
import net.minecraft.registry.Registries
import net.minecraft.registry.RegistryWrapper.WrapperLookup
import net.minecraft.util.ActionResult
import net.minecraft.util.Hand
import net.minecraft.util.Identifier
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.FluidUtil
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.fluids.capability.templates.FluidTank
import kotlin.math.floor

object FluidHelper {

    fun readTank(tag: NbtCompound, tank: FluidTank, registryLookup: WrapperLookup) {
        if (tag.contains("variant")) {
            // Legacy Fabric Transfer API migration: convert 81,000 droplets/B to 1,000 mB/B
            val variantTag = tag.getCompound("variant")
            val fluidIdStr = variantTag.getString("fluid")
            val fluid = if (fluidIdStr.isNotEmpty()) {
                Identifier.tryParse(fluidIdStr)?.let { Registries.FLUID.get(it) } ?: Fluids.EMPTY
            } else {
                Fluids.EMPTY
            }
            val legacyDroplets = tag.getLong("amount")
            val mb = (legacyDroplets / 81L).toInt().coerceIn(0, tank.capacity)
            tank.fluid = if (fluid != Fluids.EMPTY && mb > 0) FluidStack(fluid, mb) else FluidStack.EMPTY
        } else {
            tank.readFromNBT(registryLookup, tag)
        }
    }

    fun writeTank(tag: NbtCompound, tank: FluidTank, registryLookup: WrapperLookup): NbtCompound {
        return tank.writeToNBT(registryLookup, tag)
    }

    fun interactPlayerHand(tank: IFluidHandler, player: PlayerEntity, hand: Hand): ActionResult {
        return if (FluidUtil.interactWithFluidHandler(player, hand, tank)) {
            ActionResult.success(player.world.isClient)
        } else if (!player.world.isClient && XpUtils.canPlayerDrinkXp(tank, player, hand)) {
            XpUtils.donateXpAction(player, tank)
        } else {
            ActionResult.PASS
        }
    }

    fun calculateComparatorOutput(tank: IFluidHandler?): Int {
        if (tank == null || tank.tanks <= 0) return 0
        val capacity = tank.getTankCapacity(0)
        if (capacity <= 0) return 0
        val amount = tank.getFluidInTank(0).amount
        if (amount <= 0) return 0
        return 1 + floor((amount.toFloat() / capacity.toFloat()) * 14f).toInt().coerceIn(0, 14)
    }

    fun getMb(amount: Int): String = amount.toString()

}
