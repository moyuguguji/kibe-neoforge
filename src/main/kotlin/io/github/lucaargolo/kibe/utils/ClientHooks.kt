package io.github.lucaargolo.kibe.utils

import io.github.lucaargolo.kibe.blockentity.ChunkLoaderBlockEntity
import net.minecraft.block.BlockState
import net.minecraft.item.ItemStack
import net.minecraft.server.world.ServerWorld
import net.minecraft.util.math.BlockPos
import net.minecraft.world.World

/**
 * Side-safe indirection hooks for client-only actions triggered from common code.
 * Populated strictly on Dist.CLIENT by KibeModClient so common classes never reference
 * net.minecraft.client.* bytecode on dedicated servers.
 */
object ClientHooks {
    var openChunkLoaderScreen: (ChunkLoaderBlockEntity) -> Unit = {}
    var requestBlockRenderUpdate: (World?, BlockPos, BlockState) -> Unit = { _, _, _ -> }
    var tickMeasuringTape: (ItemStack) -> Unit = {}
    var isClientMainThread: () -> Boolean = { false }
    var isIntegratedServerMainThread: () -> Boolean = { false }
    var getIntegratedServerOverworld: () -> ServerWorld? = { null }
}
