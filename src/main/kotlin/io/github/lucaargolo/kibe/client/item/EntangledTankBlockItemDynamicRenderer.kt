package io.github.lucaargolo.kibe.client.item

import io.github.lucaargolo.kibe.block.BlockCompendium
import io.github.lucaargolo.kibe.block.EntangledTank
import io.github.lucaargolo.kibe.blockentity.EntangledTankEntity
import io.github.lucaargolo.kibe.client.blockentity.EntangledTankEntityRenderer
import io.github.lucaargolo.kibe.utils.ModIdentifier
import net.minecraft.client.MinecraftClient
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.VertexConsumerProvider
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory
import net.minecraft.client.render.item.BuiltinModelItemRenderer
import net.minecraft.client.render.model.json.ModelTransformationMode
import net.minecraft.client.util.ModelIdentifier
import net.minecraft.client.util.math.MatrixStack
import net.minecraft.item.ItemStack
import net.minecraft.util.DyeColor
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.random.Random

class EntangledTankBlockItemDynamicRenderer : BuiltinModelItemRenderer(
    MinecraftClient.getInstance().blockEntityRenderDispatcher,
    MinecraftClient.getInstance().entityModelLoader
) {

    private val dummyRenderer: EntangledTankEntityRenderer by lazy {
        val client = MinecraftClient.getInstance()
        EntangledTankEntityRenderer(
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

    private val dummyTank: EntangledTankEntity by lazy {
        EntangledTankEntity(BlockPos.ORIGIN, BlockCompendium.ENTANGLED_TANK.defaultState)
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
        dummyTank.key = EntangledTank.DEFAULT_KEY
        dummyTank.owner = ""
        dummyTank.runeColors.fill(DyeColor.WHITE)
        dummyTank.invalidateColorCode()
        dummyTank.readComponents(stack)
        dummyTank.lastRenderedFluid = dummyTank.getTank().fluidAmount / 1000f

        dummyRenderer.render(dummyTank, client.renderTickCounter.getTickDelta(true), matrixStack, vertexConsumerProvider, lightmap, overlay)

        val tankGlassModel = client.bakedModelManager.getModel(TANK_GLASS_ID)
        val cutoutBuffer = vertexConsumerProvider.getBuffer(RenderLayer.getCutout())
        val random = Random.create(42L)
        tankGlassModel.getQuads(null, null, random).forEach { q ->
            cutoutBuffer.quad(matrixStack.peek(), q, 1f, 1f, 1f, 1f, lightmap, overlay)
        }
    }

    companion object {
        val INSTANCE: EntangledTankBlockItemDynamicRenderer by lazy { EntangledTankBlockItemDynamicRenderer() }
        private val TANK_GLASS_ID = ModelIdentifier(ModIdentifier.of("entangled_tank"), "level=0")
    }

}
