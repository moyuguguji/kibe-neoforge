package io.github.lucaargolo.kibe.client

import net.minecraft.client.MinecraftClient
import net.minecraft.client.texture.Sprite
import net.minecraft.fluid.Fluid
import net.minecraft.fluid.Fluids
import net.minecraft.screen.PlayerScreenHandler
import net.minecraft.util.math.BlockPos
import net.minecraft.world.BlockRenderView
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions
import net.neoforged.neoforge.fluids.FluidStack

object ClientFluidHelper {

    fun getStillSprite(fluid: Fluid, world: BlockRenderView? = null, pos: BlockPos? = null): Sprite? {
        if (fluid == Fluids.EMPTY) return null
        val ext = IClientFluidTypeExtensions.of(fluid)
        val textureId = if (world != null && pos != null) {
            ext.getStillTexture(fluid.defaultState, world, pos)
        } else {
            ext.stillTexture
        } ?: return null
        return MinecraftClient.getInstance().getSpriteAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE).apply(textureId)
    }

    fun getStillSprite(stack: FluidStack, world: BlockRenderView? = null, pos: BlockPos? = null): Sprite? {
        if (stack.isEmpty) return null
        val ext = IClientFluidTypeExtensions.of(stack.fluid)
        val textureId = if (world != null && pos != null) {
            ext.getStillTexture(stack.fluid.defaultState, world, pos)
        } else {
            ext.getStillTexture(stack)
        } ?: ext.stillTexture ?: return null
        return MinecraftClient.getInstance().getSpriteAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE).apply(textureId)
    }

    fun getTintColor(fluid: Fluid, world: BlockRenderView? = null, pos: BlockPos? = null): Int {
        if (fluid == Fluids.EMPTY) return -1
        val ext = IClientFluidTypeExtensions.of(fluid)
        return if (world != null && pos != null) {
            ext.getTintColor(fluid.defaultState, world, pos)
        } else {
            ext.tintColor
        }
    }

    fun getTintColor(stack: FluidStack, world: BlockRenderView? = null, pos: BlockPos? = null): Int {
        if (stack.isEmpty) return -1
        val ext = IClientFluidTypeExtensions.of(stack.fluid)
        return if (world != null && pos != null) {
            ext.getTintColor(stack.fluid.defaultState, world, pos)
        } else {
            ext.getTintColor(stack)
        }
    }

}
