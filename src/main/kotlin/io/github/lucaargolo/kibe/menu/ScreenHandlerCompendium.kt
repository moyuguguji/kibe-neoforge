package io.github.lucaargolo.kibe.menu

import io.github.lucaargolo.kibe.utils.RegistryCompendium
import io.github.lucaargolo.kibe.utils.menu.ItemScreenHandlerFactory
import net.minecraft.block.entity.BlockEntity
import net.minecraft.entity.player.PlayerInventory
import net.minecraft.item.ItemStack
import net.minecraft.registry.Registries
import net.minecraft.screen.ScreenHandler
import net.minecraft.screen.ScreenHandlerContext
import net.minecraft.screen.ScreenHandlerType
import net.minecraft.util.Hand
import net.minecraft.world.World
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension
import thedarkcolour.kotlinforforge.neoforge.forge.getValue

object ScreenHandlerCompendium : RegistryCompendium<ScreenHandlerType<*>>(Registries.SCREEN_HANDLER) {

    val ENTANGLED_CHEST by register("entangled_chest") { blockHandler(::EntangledChestScreenHandler) }
    val TRASH_CAN by register("trash_can") { blockHandler(::TrashCanScreenHandler) }
    val VACUUM_HOPPER by register("vacuum_hopper") { blockHandler(::VacuumHopperScreenHandler) }
    val BIG_TORCH by register("big_torch") { blockHandler(::BigTorchScreenHandler) }
    val COOLER by register("cooler") { blockHandler(::CoolerScreenHandler) }
    val DRAWBRIDGE by register("drawbridge") { blockHandler(::DrawbridgeScreenHandler) }
    val WITHER_BUILDER by register("wither_builder") { blockHandler(::WitherBuilderScreenHandler) }
    val PLACER by register("placer") { blockHandler(::PlacerScreenHandler) }
    val BREAKER by register("breaker") { blockHandler(::BreakerScreenHandler) }
    val BLOCK_GENERATOR by register("block_generator") { blockHandler(::BlockGeneratorScreenHandler) }

    val POCKET_TRASH_CAN by register("pocket_trash_can") { itemHandler(::PocketTrashCanScreenHandler) }
    val ENTANGLED_BAG by register("entangled_bag") { itemHandler(::EntangledBagScreenHandler) }
    val COOLER_ITEM by register("cooler_item") { itemHandler(::CoolerBlockItemScreenHandler) }

    @Suppress("UNCHECKED_CAST")
    private fun <T: ScreenHandler, B: BlockEntity> blockHandler(
        consumer: (Int, PlayerInventory, B, ScreenHandlerContext) -> T
    ): ScreenHandlerType<T> {
        return IMenuTypeExtension.create { syncId, playerInventory, buf ->
            val pos = buf.readBlockPos()
            val world = playerInventory.player.world
            val be = world.getBlockEntity(pos) as B
            consumer.invoke(syncId, playerInventory, be, ScreenHandlerContext.create(world, pos))
        }
    }

    private fun <T: ScreenHandler> itemHandler(
        consumer: (Int, PlayerInventory, Hand, World, ItemStack) -> T
    ): ScreenHandlerType<T> {
        return IMenuTypeExtension.create { syncId, playerInventory, buf ->
            val data = ItemScreenHandlerFactory.Data.PACKET_CODEC.decode(buf)
            consumer.invoke(syncId, playerInventory, data.hand, playerInventory.player.world, data.stack)
        }
    }

}
