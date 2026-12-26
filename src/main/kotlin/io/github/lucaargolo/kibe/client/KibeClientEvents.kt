package io.github.lucaargolo.kibe.client

import com.mojang.blaze3d.systems.RenderSystem
import io.github.lucaargolo.kibe.block.EntangledChest
import io.github.lucaargolo.kibe.block.EntangledTank
import io.github.lucaargolo.kibe.blockentity.BlockEntityCompendium
import io.github.lucaargolo.kibe.blockentity.DehumidifierBlockEntity
import io.github.lucaargolo.kibe.client.item.GliderDynamicRenderer
import io.github.lucaargolo.kibe.data.state.EntangledTankState
import io.github.lucaargolo.kibe.network.RequestDirtyTankStatesPacket
import io.github.lucaargolo.kibe.utils.EntangledChestAnimationState
import io.github.lucaargolo.kibe.utils.ModIdentifier
import io.github.lucaargolo.kibe.utils.SlimeBounceHandler
import io.github.lucaargolo.kibe.utils.helper.GliderHelper
import io.github.lucaargolo.kibe.utils.helper.TooltipHelper
import net.minecraft.client.MinecraftClient
import net.minecraft.client.gui.DrawContext
import net.minecraft.item.BlockItem
import net.minecraft.item.DyeItem
import net.minecraft.util.DyeColor
import net.minecraft.util.Hand
import net.minecraft.util.hit.BlockHitResult
import net.minecraft.util.hit.HitResult
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.RenderGuiEvent
import net.neoforged.neoforge.client.event.RenderLevelStageEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent
import net.neoforged.neoforge.network.PacketDistributor

object KibeClientEvents {

    private val RUNE_SET_TEXTURE = ModIdentifier.of("textures/gui/entangled_rune_set.png")

    fun initialize() {
        NeoForge.EVENT_BUS.addListener(::onItemTooltip)
        NeoForge.EVENT_BUS.addListener(::onRenderGuiPost)
        NeoForge.EVENT_BUS.addListener(::onRenderLevelStage)
        NeoForge.EVENT_BUS.addListener(::onClientTickPost)
        NeoForge.EVENT_BUS.addListener(::onClientLoggingIn)
        NeoForge.EVENT_BUS.addListener(::onClientLoggingOut)
    }

    private fun onClientLoggingIn(event: ClientPlayerNetworkEvent.LoggingIn) {
        EntangledTankState.CLIENT_STATES.clear()
        EntangledTankState.PAST_CLIENT_PLAYER_REQUESTS = linkedSetOf()
        EntangledTankState.CURRENT_CLIENT_PLAYER_REQUESTS = linkedSetOf()
    }

    private fun onClientLoggingOut(event: ClientPlayerNetworkEvent.LoggingOut) {
        EntangledTankState.CLIENT_STATES.clear()
        EntangledTankState.PAST_CLIENT_PLAYER_REQUESTS = linkedSetOf()
        EntangledTankState.CURRENT_CLIENT_PLAYER_REQUESTS = linkedSetOf()
        EntangledChestAnimationState.clearAll()
        DehumidifierBlockEntity.clearAll()
        SlimeBounceHandler.clearClient()
        GliderHelper.clearClient()
        GliderDynamicRenderer.INSTANCE.invalidateCache()
    }

    private fun onClientTickPost(event: ClientTickEvent.Post) {
        EntangledChestAnimationState.tick()
        val client = MinecraftClient.getInstance()
        if (client.world != null && client.networkHandler != null) {
            if (EntangledTankState.PAST_CLIENT_PLAYER_REQUESTS != EntangledTankState.CURRENT_CLIENT_PLAYER_REQUESTS) {
                PacketDistributor.sendToServer(RequestDirtyTankStatesPacket(EntangledTankState.CURRENT_CLIENT_PLAYER_REQUESTS))
            }
            EntangledTankState.PAST_CLIENT_PLAYER_REQUESTS = EntangledTankState.CURRENT_CLIENT_PLAYER_REQUESTS
            EntangledTankState.CURRENT_CLIENT_PLAYER_REQUESTS = linkedSetOf()
        }
    }

    private fun onRenderLevelStage(event: RenderLevelStageEvent) {
        if (event.stage != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return
        if (KibeModClient.drawMeasuringTapeOverlay(event.poseStack)) {
            KibeModClient.immediate.draw()
        }
    }

    private fun onItemTooltip(event: ItemTooltipEvent) {
        val map = TooltipHelper.tooltipRegistry
        val item = event.itemStack.item
        val extra = if (item is BlockItem) map[item.block] else map[item]
        if (!extra.isNullOrEmpty()) {
            val tooltip = event.toolTip
            if (tooltip.isEmpty()) {
                tooltip.addAll(extra)
            } else {
                tooltip.addAll(1, extra)
            }
        }
    }

    private fun onRenderGuiPost(event: RenderGuiEvent.Post) {
        val client = MinecraftClient.getInstance()
        if (client.options.hudHidden || client.currentScreen != null) return
        val world = client.world ?: return
        val player = client.player ?: return
        val crosshairTarget = client.crosshairTarget ?: return
        if (crosshairTarget.type != HitResult.Type.BLOCK || crosshairTarget !is BlockHitResult) return

        val stack = player.getStackInHand(Hand.MAIN_HAND)
        if (stack.item !is DyeItem) return

        val pos = crosshairTarget.blockPos
        val block = world.getBlockState(pos).block
        if (block !is EntangledChest && block !is EntangledTank) return

        val selected = EntangledChest.getRuneByPos(crosshairTarget.pos.x - pos.x, crosshairTarget.pos.z - pos.z)
        val window = client.window
        val startX = window.scaledWidth / 2 - 46
        val startY = window.scaledHeight / 2 + 8
        val context = event.guiGraphics

        world.getBlockEntity(pos, BlockEntityCompendium.ENTANGLED_CHEST).ifPresent { chest ->
            drawEntangledRuneSet(context, startX, startY, chest.runeColors, selected)
        }
        world.getBlockEntity(pos, BlockEntityCompendium.ENTANGLED_TANK).ifPresent { tank ->
            drawEntangledRuneSet(context, startX, startY, tank.runeColors, selected)
        }
    }

    private fun drawEntangledRuneSet(
        context: DrawContext,
        startX: Int,
        startY: Int,
        runeColors: Array<DyeColor>,
        selected: Int?
    ) {
        context.setShaderColor(1.0F, 1.0F, 1.0F, 0.75f)
        RenderSystem.disableDepthTest()
        RenderSystem.depthMask(false)
        RenderSystem.enableBlend()

        context.drawTexture(RUNE_SET_TEXTURE, startX, startY, 0, 0, 92, 20)

        RenderSystem.disableBlend()
        RenderSystem.depthMask(true)
        RenderSystem.enableDepthTest()
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F)

        for (idx in runeColors.indices) {
            val col = runeColors[idx]
            context.drawTexture(RUNE_SET_TEXTURE, startX + 7 + idx * 10, startY + 5, col.id * 8, 20, 8, 10)
        }

        if (selected != null) {
            context.drawTexture(RUNE_SET_TEXTURE, startX + 6 + selected * 10, startY + 4, 92, 0, 10, 12)
        }
    }

}
