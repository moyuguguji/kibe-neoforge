package io.github.lucaargolo.kibe.item

import io.github.lucaargolo.kibe.block.BlockCompendium
import io.github.lucaargolo.kibe.blockentity.TankBlockEntity
import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import io.github.lucaargolo.kibe.utils.helper.FluidHelper
import net.minecraft.component.DataComponentTypes
import net.minecraft.fluid.Fluids
import net.minecraft.item.BlockItem
import net.minecraft.item.ItemStack
import net.minecraft.item.tooltip.TooltipType
import net.minecraft.registry.Registries
import net.minecraft.text.Text
import net.minecraft.util.Formatting
import net.minecraft.util.Identifier
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.SimpleFluidContent
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack

class TankBlockItem(settings: Settings): BlockItem(BlockCompendium.TANK, settings) {

    override fun appendTooltip(stack: ItemStack, context: TooltipContext?, tooltip: MutableList<Text>, type: TooltipType?) {
        super.appendTooltip(stack, context, tooltip, type)
        val fluid = getFluidStack(stack)
        if (!fluid.isEmpty) {
            tooltip.add(
                fluid.hoverName
                    .copyContentOnly()
                    .append(Text.literal(": ${Formatting.GRAY}${FluidHelper.getMb(fluid.amount)}mB"))
            )
        }
    }

    companion object {

        fun getFluidStack(stack: ItemStack): FluidStack {
            stack.get(ComponentTypeCompendium.FLUID_CONTENT)?.let { content ->
                if (!content.isEmpty) return content.copy()
            }
            // Legacy Fabric CUSTOM_DATA fallback
            stack.get(DataComponentTypes.CUSTOM_DATA)?.let { customData ->
                val nbt = customData.copyNbt()
                if (nbt.contains("variant")) {
                    val fluidIdStr = nbt.getCompound("variant").getString("fluid")
                    val fluid = if (fluidIdStr.isNotEmpty()) {
                        Identifier.tryParse(fluidIdStr)?.let { Registries.FLUID.get(it) } ?: Fluids.EMPTY
                    } else Fluids.EMPTY
                    val mb = (nbt.getLong("amount") / 81L).toInt().coerceIn(0, TankBlockEntity.CAPACITY_MB)
                    if (fluid != Fluids.EMPTY && mb > 0) {
                        return FluidStack(fluid, mb)
                    }
                }
            }
            return FluidStack.EMPTY
        }

        fun createFluidHandler(stack: ItemStack): IFluidHandlerItem {
            return object : FluidHandlerItemStack({ ComponentTypeCompendium.FLUID_CONTENT }, stack, TankBlockEntity.CAPACITY_MB) {
                override fun getFluid(): FluidStack {
                    return getFluidStack(container)
                }

                override fun setFluid(fluid: FluidStack) {
                    super.setFluid(fluid)
                    container.remove(DataComponentTypes.CUSTOM_DATA)
                }

                override fun setContainerToEmpty() {
                    container.remove(ComponentTypeCompendium.FLUID_CONTENT)
                    container.remove(DataComponentTypes.CUSTOM_DATA)
                }
            }
        }

    }

}
