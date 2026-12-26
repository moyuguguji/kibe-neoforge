package io.github.lucaargolo.kibe.utils.helper

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.block.EntangledTank
import io.github.lucaargolo.kibe.blockentity.BlockEntityCompendium
import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import io.github.lucaargolo.kibe.fluid.FluidCompendium
import io.github.lucaargolo.kibe.item.EntangledBucket
import io.github.lucaargolo.kibe.item.ItemCompendium
import io.github.lucaargolo.kibe.item.TankBlockItem
import io.github.lucaargolo.kibe.utils.ClientHooks
import net.minecraft.fluid.Fluid
import net.minecraft.fluid.Fluids
import net.minecraft.inventory.Inventory
import net.minecraft.inventory.SidedInventory
import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraft.item.Items
import net.minecraft.util.DyeColor
import net.minecraft.util.math.Direction
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.FluidType
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem
import net.neoforged.neoforge.items.IItemHandler
import net.neoforged.neoforge.items.wrapper.InvWrapper
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper
import net.neoforged.neoforge.server.ServerLifecycleHooks
import thedarkcolour.kotlinforforge.neoforge.forge.MOD_BUS

object TransferHelper {

    private const val XP_BOTTLE_MB = 333

    fun initialize() {
        MOD_BUS.addListener(::onRegisterCapabilities)
    }

    private fun wrapInventory(inv: Inventory, side: Direction?): IItemHandler {
        return if (inv is SidedInventory && side != null) {
            SidedInvWrapper(inv, side)
        } else {
            InvWrapper(inv)
        }
    }

    private fun onRegisterCapabilities(event: RegisterCapabilitiesEvent) {
        // Block Entity ItemHandlers
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BlockEntityCompendium.BIG_TORCH, ::wrapInventory)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BlockEntityCompendium.BLOCK_GENERATOR, ::wrapInventory)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BlockEntityCompendium.BREAKER, ::wrapInventory)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BlockEntityCompendium.COOLER, ::wrapInventory)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BlockEntityCompendium.DRAWBRIDGE, ::wrapInventory)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BlockEntityCompendium.ENTANGLED_CHEST, ::wrapInventory)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BlockEntityCompendium.PLACER, ::wrapInventory)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BlockEntityCompendium.TRASH_CAN, ::wrapInventory)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BlockEntityCompendium.VACUUM_HOPPER, ::wrapInventory)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BlockEntityCompendium.WITHER_BUILDER, ::wrapInventory)

        // Block Entity FluidHandlers
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, BlockEntityCompendium.ENTANGLED_TANK) { be, _ -> be.getTank() }
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, BlockEntityCompendium.FLUID_HOPPER) { be, _ -> be.tank }
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, BlockEntityCompendium.VACUUM_HOPPER) { be, _ -> be.tank }
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, BlockEntityCompendium.TANK) { be, _ -> be.tank }

        // Item FluidHandlers: Wooden Bucket (empty / water)
        event.registerItem(Capabilities.FluidHandler.ITEM, { stack, _ ->
            SingleFluidSwapItemHandler(stack, ItemCompendium.WOODEN_BUCKET, ItemCompendium.WOODEN_WATER_BUCKET, Fluids.WATER, FluidType.BUCKET_VOLUME)
        }, ItemCompendium.WOODEN_BUCKET, ItemCompendium.WOODEN_WATER_BUCKET)

        // Item FluidHandlers: Glass Bottle <-> Experience Bottle (333 mB Liquid XP)
        event.registerItem(Capabilities.FluidHandler.ITEM, { stack, _ ->
            SingleFluidSwapItemHandler(stack, Items.GLASS_BOTTLE, Items.EXPERIENCE_BOTTLE, FluidCompendium.LIQUID_XP, XP_BOTTLE_MB)
        }, Items.GLASS_BOTTLE, Items.EXPERIENCE_BOTTLE)

        // Item FluidHandler: Tank
        event.registerItem(Capabilities.FluidHandler.ITEM, { stack, _ ->
            TankBlockItem.createFluidHandler(stack)
        }, ItemCompendium.TANK)

        // Item FluidHandlers: Entangled Tank & Entangled Bucket
        event.registerItem(Capabilities.FluidHandler.ITEM, { stack, _ ->
            EntangledItemFluidHandler(stack)
        }, ItemCompendium.ENTANGLED_TANK, ItemCompendium.ENTANGLED_BUCKET)
    }

    private class SingleFluidSwapItemHandler(
        private var containerStack: ItemStack,
        private val emptyItem: Item,
        private val filledItem: Item,
        private val supportedFluid: Fluid,
        private val capacityMb: Int
    ) : IFluidHandlerItem {

        override fun getContainer(): ItemStack = containerStack

        override fun getTanks(): Int = 1

        private fun isFilled(): Boolean = containerStack.isOf(filledItem)

        override fun getFluidInTank(tank: Int): FluidStack {
            return if (isFilled()) FluidStack(supportedFluid, capacityMb) else FluidStack.EMPTY
        }

        override fun getTankCapacity(tank: Int): Int = capacityMb

        override fun isFluidValid(tank: Int, stack: FluidStack): Boolean {
            return stack.fluid == supportedFluid
        }

        override fun fill(resource: FluidStack, action: IFluidHandler.FluidAction): Int {
            if (containerStack.count != 1 || isFilled() || !containerStack.isOf(emptyItem)) return 0
            if (resource.fluid != supportedFluid || resource.amount < capacityMb) return 0
            if (action.execute()) {
                containerStack = ItemStack(filledItem)
            }
            return capacityMb
        }

        override fun drain(resource: FluidStack, action: IFluidHandler.FluidAction): FluidStack {
            if (containerStack.count != 1 || !isFilled()) return FluidStack.EMPTY
            if (resource.fluid != supportedFluid || resource.amount < capacityMb) return FluidStack.EMPTY
            if (action.execute()) {
                containerStack = ItemStack(emptyItem)
            }
            return FluidStack(supportedFluid, capacityMb)
        }

        override fun drain(maxDrain: Int, action: IFluidHandler.FluidAction): FluidStack {
            if (containerStack.count != 1 || !isFilled() || maxDrain < capacityMb) return FluidStack.EMPTY
            if (action.execute()) {
                containerStack = ItemStack(emptyItem)
            }
            return FluidStack(supportedFluid, capacityMb)
        }
    }

    private class EntangledItemFluidHandler(private val containerStack: ItemStack) : IFluidHandlerItem {

        private fun resolveTank(): IFluidHandler {
            val key = containerStack.get(ComponentTypeCompendium.ENTANGLED_KEY) ?: EntangledTank.DEFAULT_KEY
            val colorCode = (containerStack.get(ComponentTypeCompendium.RUNE_SET) ?: KibeMod.DEFAULT_RUNE_SET)
                .map(DyeColor::getId)
                .joinToString(separator = "", transform = Integer::toHexString)

            return if (KibeMod.CLIENT) {
                if (ClientHooks.isClientMainThread()) {
                    EntangledBucket.getFluidInv(null, key, colorCode)
                } else if (ClientHooks.isIntegratedServerMainThread()) {
                    EntangledBucket.getFluidInv(ClientHooks.getIntegratedServerOverworld(), key, colorCode)
                } else {
                    EntangledBucket.EMPTY_TANK
                }
            } else {
                ServerLifecycleHooks.getCurrentServer()?.let {
                    EntangledBucket.getFluidInv(it.overworld, key, colorCode)
                } ?: EntangledBucket.EMPTY_TANK
            }
        }

        override fun getContainer(): ItemStack = containerStack
        override fun getTanks(): Int = resolveTank().tanks
        override fun getFluidInTank(tank: Int): FluidStack = resolveTank().getFluidInTank(tank)
        override fun getTankCapacity(tank: Int): Int = resolveTank().getTankCapacity(tank)
        override fun isFluidValid(tank: Int, stack: FluidStack): Boolean = resolveTank().isFluidValid(tank, stack)
        override fun fill(resource: FluidStack, action: IFluidHandler.FluidAction): Int = resolveTank().fill(resource, action)
        override fun drain(resource: FluidStack, action: IFluidHandler.FluidAction): FluidStack = resolveTank().drain(resource, action)
        override fun drain(maxDrain: Int, action: IFluidHandler.FluidAction): FluidStack = resolveTank().drain(maxDrain, action)
    }

}
