package io.github.lucaargolo.kibe.client.model

import io.github.lucaargolo.kibe.blockentity.DrawbridgeBlockEntity
import net.minecraft.block.BlockState
import net.minecraft.client.MinecraftClient
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.model.BakedModel
import net.minecraft.client.render.model.BakedQuad
import net.minecraft.client.texture.Sprite
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.random.Random
import net.minecraft.world.BlockRenderView
import net.neoforged.neoforge.client.ChunkRenderTypeSet
import net.neoforged.neoforge.client.model.BakedModelWrapper
import net.neoforged.neoforge.client.model.data.ModelData

class DrawbridgeCustomModel(originalModel: BakedModel) : BakedModelWrapper<BakedModel>(originalModel) {

    override fun getModelData(
        level: BlockRenderView,
        pos: BlockPos,
        state: BlockState,
        modelData: ModelData
    ): ModelData {
        if (modelData.has(DrawbridgeBlockEntity.COVER_STATE)) return modelData
        val cover = (level.getBlockEntity(pos) as? DrawbridgeBlockEntity)?.getCoverState() ?: return modelData
        return modelData.derive().with(DrawbridgeBlockEntity.COVER_STATE, cover).build()
    }

    override fun getQuads(
        state: BlockState?,
        side: Direction?,
        rand: Random,
        extraData: ModelData,
        renderType: RenderLayer?
    ): List<BakedQuad> {
        val coverState = extraData.get(DrawbridgeBlockEntity.COVER_STATE)
        if (coverState != null) {
            val coverModel = MinecraftClient.getInstance().bakedModelManager.blockModels.getModel(coverState)
            if (coverModel != this && coverModel !is DrawbridgeCustomModel) {
                return coverModel.getQuads(coverState, side, rand, ModelData.EMPTY, renderType)
            }
        }
        return originalModel.getQuads(state, side, rand, extraData, renderType)
    }

    override fun getRenderTypes(state: BlockState, rand: Random, data: ModelData): ChunkRenderTypeSet {
        val coverState = data.get(DrawbridgeBlockEntity.COVER_STATE)
        if (coverState != null) {
            val coverModel = MinecraftClient.getInstance().bakedModelManager.blockModels.getModel(coverState)
            if (coverModel != this && coverModel !is DrawbridgeCustomModel) {
                return coverModel.getRenderTypes(coverState, rand, ModelData.EMPTY)
            }
        }
        return ChunkRenderTypeSet.of(RenderLayer.getCutoutMipped())
    }

    override fun getParticleIcon(data: ModelData): Sprite {
        val coverState = data.get(DrawbridgeBlockEntity.COVER_STATE)
        if (coverState != null) {
            val coverModel = MinecraftClient.getInstance().bakedModelManager.blockModels.getModel(coverState)
            if (coverModel != this && coverModel !is DrawbridgeCustomModel) {
                return coverModel.getParticleIcon(ModelData.EMPTY)
            }
        }
        return super.getParticleIcon(data)
    }

    override fun getQuads(state: BlockState?, side: Direction?, rand: Random): List<BakedQuad> {
        return getQuads(state, side, rand, ModelData.EMPTY, null)
    }

}
