package io.github.lucaargolo.kibe.client.item

import io.github.lucaargolo.kibe.block.BlockCompendium
import io.github.lucaargolo.kibe.block.EntangledChest
import io.github.lucaargolo.kibe.blockentity.EntangledChestEntity
import io.github.lucaargolo.kibe.client.blockentity.EntangledChestEntityRenderer
import net.minecraft.client.MinecraftClient
import net.minecraft.client.render.VertexConsumerProvider
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory
import net.minecraft.client.render.item.BuiltinModelItemRenderer
import net.minecraft.client.render.model.json.ModelTransformationMode
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.item.ItemStack
import net.minecraft.util.DyeColor
import net.minecraft.util.math.BlockPos

class EntangledChestBlockItemDynamicRenderer : BuiltinModelItemRenderer(
    MinecraftClient.getInstance().blockEntityRenderDispatcher,
    MinecraftClient.getInstance().entityModelLoader
) {

    private val dummyRenderer: EntangledChestEntityRenderer by lazy {
        val client = MinecraftClient.getInstance()
        EntangledChestEntityRenderer(
            BlockEntityRendererFactory.Context(
                client.blockEntityRenderDispatcher,
                client.blockRenderManager,
                client.itemRenderer,
                client.entityRenderDispatcher,
                client.entityModelLoader,
                client.textRenderer
            )
        )
    }

    private val dummyChest: EntangledChestEntity by lazy {
        EntangledChestEntity(BlockPos.ORIGIN, BlockCompendium.ENTANGLED_CHEST.defaultState)
    }

    override fun render(
        stack: ItemStack,
        mode: ModelTransformationMode,
        matrixStack: MatrixStack,
        vertexConsumerProvider: VertexConsumerProvider,
        lightmap: Int,
        overlay: Int
    ) {
        val client = MinecraftClient.getInstance()
        dummyChest.key = EntangledChest.DEFAULT_KEY
        dummyChest.owner = ""
        dummyChest.runeColors.fill(DyeColor.WHITE)
        dummyChest.invalidateColorCode()
        dummyChest.readComponents(stack)
        dummyRenderer.render(dummyChest, client.renderTickCounter.getTickDelta(true), matrixStack, vertexConsumerProvider, lightmap, overlay)
    }

    companion object {
        val INSTANCE: EntangledChestBlockItemDynamicRenderer by lazy { EntangledChestBlockItemDynamicRenderer() }
    }

}
