package io.github.lucaargolo.kibe.client

import io.github.lucaargolo.kibe.block.BlockCompendium
import io.github.lucaargolo.kibe.blockentity.BlockEntityCompendium
import io.github.lucaargolo.kibe.blockentity.DrawbridgeBlockEntity
import io.github.lucaargolo.kibe.client.blockentity.*
import io.github.lucaargolo.kibe.client.item.*
import io.github.lucaargolo.kibe.client.model.*
import io.github.lucaargolo.kibe.client.screen.*
import io.github.lucaargolo.kibe.entity.EntityCompendium
import io.github.lucaargolo.kibe.fluid.FluidCompendium
import io.github.lucaargolo.kibe.item.CoolerBlockItem
import io.github.lucaargolo.kibe.item.ItemCompendium
import io.github.lucaargolo.kibe.menu.ScreenHandlerCompendium
import io.github.lucaargolo.kibe.particle.ParticleCompendium
import io.github.lucaargolo.kibe.utils.ModIdentifier
import net.minecraft.client.MinecraftClient
import net.minecraft.client.item.ModelPredicateProviderRegistry
import net.minecraft.client.particle.FlameParticle
import net.minecraft.client.render.RenderLayer
import net.minecraft.client.render.RenderLayers
import net.minecraft.client.render.entity.FlyingItemEntityRenderer
import net.minecraft.client.render.item.BuiltinModelItemRenderer
import net.minecraft.client.util.ModelIdentifier
import net.minecraft.item.ArmorItem
import net.minecraft.registry.Registries
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent
import net.neoforged.neoforge.client.event.*
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent
import thedarkcolour.kotlinforforge.neoforge.forge.MOD_BUS

/**
 * Centralizes all native NeoForge client-only registrations on MOD_BUS.
 */
object KibeClientRegistry {

    private val EXTRA_STANDALONE_MODELS = listOf(
        "block/redstone_timer_structure",
        "item/slimy_boots_overlay",
        "item/glider_active",
        "item/glider_handle",
        "item/white_glider_active", "item/white_glider_inactive",
        "item/orange_glider_active", "item/orange_glider_inactive",
        "item/magenta_glider_active", "item/magenta_glider_inactive",
        "item/light_blue_glider_active", "item/light_blue_glider_inactive",
        "item/yellow_glider_active", "item/yellow_glider_inactive",
        "item/lime_glider_active", "item/lime_glider_inactive",
        "item/pink_glider_active", "item/pink_glider_inactive",
        "item/gray_glider_active", "item/gray_glider_inactive",
        "item/light_gray_glider_active", "item/light_gray_glider_inactive",
        "item/cyan_glider_active", "item/cyan_glider_inactive",
        "item/blue_glider_active", "item/blue_glider_inactive",
        "item/purple_glider_active", "item/purple_glider_inactive",
        "item/green_glider_active", "item/green_glider_inactive",
        "item/brown_glider_active", "item/brown_glider_inactive",
        "item/red_glider_active", "item/red_glider_inactive",
        "item/black_glider_active", "item/black_glider_inactive",
        "item/entangled_ring",
        "item/entangled_bag_background",
        "item/entangled_bag_gold_core",
        "item/entangled_bag_diamond_core",
        "item/entangled_bucket_background",
        "item/entangled_bucket_foreground",
        "item/entangled_bucket_gold_core",
        "item/entangled_bucket_diamond_core"
    )

    fun initialize() {
        MOD_BUS.addListener(::onRegisterLayerDefinitions)
        MOD_BUS.addListener(::onRegisterRenderers)
        MOD_BUS.addListener(::onRegisterParticleProviders)
        MOD_BUS.addListener(::onRegisterMenuScreens)
        MOD_BUS.addListener(::onRegisterTooltipComponents)
        MOD_BUS.addListener(::onRegisterBlockColors)
        MOD_BUS.addListener(::onRegisterClientExtensions)
        MOD_BUS.addListener(::onRegisterAdditionalModels)
        MOD_BUS.addListener(::onModifyBakingResult)
        MOD_BUS.addListener(::onClientSetup)
    }

    private fun onRegisterLayerDefinitions(event: EntityRenderersEvent.RegisterLayerDefinitions) {
        EntangledChestEntityRenderer.helper.getEntries().forEach { (entityLayer, texturedModelData) ->
            event.registerLayerDefinition(entityLayer) { texturedModelData }
        }
        EntangledTankEntityRenderer.helper.getEntries().forEach { (entityLayer, texturedModelData) ->
            event.registerLayerDefinition(entityLayer) { texturedModelData }
        }
        RedstoneTimerEntityRenderer.selectorModelLayers.forEachIndexed { index, entityModelLayer ->
            event.registerLayerDefinition(entityModelLayer) {
                RedstoneTimerEntityRenderer.setupSelectorModel(index)
            }
        }
    }

    private fun onRegisterRenderers(event: EntityRenderersEvent.RegisterRenderers) {
        event.registerBlockEntityRenderer(BlockEntityCompendium.ENTANGLED_CHEST, ::EntangledChestEntityRenderer)
        event.registerBlockEntityRenderer(BlockEntityCompendium.ENTANGLED_TANK, ::EntangledTankEntityRenderer)
        event.registerBlockEntityRenderer(BlockEntityCompendium.VACUUM_HOPPER, ::VacuumHopperEntityRenderer)
        event.registerBlockEntityRenderer(BlockEntityCompendium.REDSTONE_TIMER, ::RedstoneTimerEntityRenderer)
        event.registerBlockEntityRenderer(BlockEntityCompendium.TANK, ::TankBlockEntityRenderer)
        event.registerEntityRenderer(EntityCompendium.THROWN_TORCH, ::FlyingItemEntityRenderer)
    }

    private fun onRegisterParticleProviders(event: RegisterParticleProvidersEvent) {
        event.registerSpriteSet(ParticleCompendium.WATER_DROPS) { sprite ->
            FlameParticle.Factory(sprite)
        }
    }

    private fun onRegisterMenuScreens(event: RegisterMenuScreensEvent) {
        event.register(ScreenHandlerCompendium.ENTANGLED_CHEST, ::EntangledChestScreen)
        event.register(ScreenHandlerCompendium.TRASH_CAN, ::TrashCanScreen)
        event.register(ScreenHandlerCompendium.VACUUM_HOPPER, ::VacuumHopperScreen)
        event.register(ScreenHandlerCompendium.BIG_TORCH, ::BigTorchScreen)
        event.register(ScreenHandlerCompendium.COOLER, ::CoolerScreen)
        event.register(ScreenHandlerCompendium.DRAWBRIDGE, ::DrawbridgeScreen)
        event.register(ScreenHandlerCompendium.WITHER_BUILDER, ::WitherBuilderScreen)
        event.register(ScreenHandlerCompendium.PLACER, ::PlacerScreen)
        event.register(ScreenHandlerCompendium.BREAKER, ::BreakerScreen)
        event.register(ScreenHandlerCompendium.BLOCK_GENERATOR, ::BlockGeneratorScreen)
        event.register(ScreenHandlerCompendium.POCKET_TRASH_CAN, ::PocketTrashCanScreen)
        event.register(ScreenHandlerCompendium.ENTANGLED_BAG, ::EntangledBagScreen)
        event.register(ScreenHandlerCompendium.COOLER_ITEM, ::CoolerBlockItemScreen)
    }

    private fun onRegisterTooltipComponents(event: RegisterClientTooltipComponentFactoriesEvent) {
        event.register(CoolerBlockItem.CoolerTooltipData::class.java) { data ->
            CoolerTooltipComponent(data.contents)
        }
    }

    private fun onRegisterBlockColors(event: RegisterColorHandlersEvent.Block) {
        event.register({ _, world, pos, tintIndex ->
            if (world != null && pos != null) {
                val coverState = (world.getBlockEntity(pos) as? DrawbridgeBlockEntity)?.getCoverState()
                if (coverState != null) {
                    return@register MinecraftClient.getInstance().blockColors.getColor(coverState, world, pos, tintIndex)
                }
            }
            -1
        }, BlockCompendium.DRAWBRIDGE)
    }

    private fun onRegisterClientExtensions(event: RegisterClientExtensionsEvent) {
        event.registerFluidType(object : IClientFluidTypeExtensions {
            val stillSpriteId = ModIdentifier.of("block/liquid_xp_still")
            val flowingSpriteId = ModIdentifier.of("block/liquid_xp_flow")

            override fun getStillTexture() = stillSpriteId
            override fun getFlowingTexture() = flowingSpriteId
        }, FluidCompendium.LIQUID_XP_TYPE)

        event.registerItem(object : IClientItemExtensions {
            override fun getCustomRenderer(): BuiltinModelItemRenderer = EntangledChestBlockItemDynamicRenderer.INSTANCE
        }, ItemCompendium.ENTANGLED_CHEST)

        event.registerItem(object : IClientItemExtensions {
            override fun getCustomRenderer(): BuiltinModelItemRenderer = EntangledTankBlockItemDynamicRenderer.INSTANCE
        }, ItemCompendium.ENTANGLED_TANK)

        event.registerItem(object : IClientItemExtensions {
            override fun getCustomRenderer(): BuiltinModelItemRenderer = TankBlockItemDynamicRenderer.INSTANCE
        }, ItemCompendium.TANK)

        event.registerItem(object : IClientItemExtensions {
            override fun getCustomRenderer(): BuiltinModelItemRenderer = EntangledBagItemRenderer.INSTANCE
        }, ItemCompendium.ENTANGLED_BAG)

        event.registerItem(object : IClientItemExtensions {
            override fun getCustomRenderer(): BuiltinModelItemRenderer = EntangledBucketItemRenderer.INSTANCE
        }, ItemCompendium.ENTANGLED_BUCKET)

        val gliderExt = object : IClientItemExtensions {
            override fun getCustomRenderer(): BuiltinModelItemRenderer = GliderDynamicRenderer.INSTANCE
        }
        event.registerItem(
            gliderExt,
            ItemCompendium.WHITE_GLIDER, ItemCompendium.ORANGE_GLIDER, ItemCompendium.MAGENTA_GLIDER, ItemCompendium.LIGHT_BLUE_GLIDER,
            ItemCompendium.YELLOW_GLIDER, ItemCompendium.LIME_GLIDER, ItemCompendium.PINK_GLIDER, ItemCompendium.GRAY_GLIDER,
            ItemCompendium.LIGHT_GRAY_GLIDER, ItemCompendium.CYAN_GLIDER, ItemCompendium.BLUE_GLIDER, ItemCompendium.PURPLE_GLIDER,
            ItemCompendium.GREEN_GLIDER, ItemCompendium.BROWN_GLIDER, ItemCompendium.RED_GLIDER, ItemCompendium.BLACK_GLIDER
        )
    }

    private fun onRegisterAdditionalModels(event: ModelEvent.RegisterAdditional) {
        EXTRA_STANDALONE_MODELS.forEach { path ->
            event.register(ModelIdentifier.standalone(ModIdentifier.of(path)))
        }
    }

    private fun onModifyBakingResult(event: ModelEvent.ModifyBakingResult) {
        val models = event.models
        val drawbridgeId = ModIdentifier.of("drawbridge")
        val tankId = ModIdentifier.of("tank")
        val entangledBagInv = ModelIdentifier.ofInventoryVariant(ModIdentifier.of("entangled_bag"))
        val entangledBucketInv = ModelIdentifier.ofInventoryVariant(ModIdentifier.of("entangled_bucket"))
        val tankInv = ModelIdentifier.ofInventoryVariant(tankId)

        val gliderInvIds = setOf(
            "white_glider", "orange_glider", "magenta_glider", "light_blue_glider",
            "yellow_glider", "lime_glider", "pink_glider", "gray_glider",
            "light_gray_glider", "cyan_glider", "blue_glider", "purple_glider",
            "green_glider", "brown_glider", "red_glider", "black_glider"
        ).map { ModelIdentifier.ofInventoryVariant(ModIdentifier.of(it)) }.toSet()

        val updates = mutableMapOf<ModelIdentifier, net.minecraft.client.render.model.BakedModel>()

        models.forEach { (modelId, bakedModel) ->
            when {
                modelId.id == drawbridgeId && modelId.variant != ModelIdentifier.INVENTORY_VARIANT -> {
                    updates[modelId] = DrawbridgeCustomModel(bakedModel)
                }
                modelId.id == tankId && modelId.variant != ModelIdentifier.INVENTORY_VARIANT -> {
                    updates[modelId] = TankCustomModel(bakedModel)
                }
                modelId == tankInv || modelId == entangledBagInv || modelId == entangledBucketInv -> {
                    updates[modelId] = BuiltinWrapperModel(bakedModel)
                }
                modelId in gliderInvIds -> {
                    updates[modelId] = BuiltinWrapperModel(bakedModel, skipVanillaTransform = true)
                }
                modelId.variant == ModelIdentifier.INVENTORY_VARIANT -> {
                    val item = Registries.ITEM.get(modelId.id)
                    if (item is ArmorItem && item.type == ArmorItem.Type.BOOTS) {
                        updates[modelId] = SlimyBootsModel(bakedModel)
                    }
                }
            }
        }

        models.putAll(updates)
    }

    private fun onClientSetup(event: FMLClientSetupEvent) {
        event.enqueueWork {
            RenderLayers.setRenderLayer(BlockCompendium.DRAWBRIDGE, RenderLayer.getCutoutMipped())
            RenderLayers.setRenderLayer(BlockCompendium.VACUUM_HOPPER, RenderLayer.getTranslucent())
            RenderLayers.setRenderLayer(BlockCompendium.BIG_TORCH, RenderLayer.getCutoutMipped())
            RenderLayers.setRenderLayer(BlockCompendium.COOLER, RenderLayer.getTranslucent())
            RenderLayers.setRenderLayer(BlockCompendium.WITHER_PROOF_GLASS, RenderLayer.getTranslucent())
            RenderLayers.setRenderLayer(BlockCompendium.ENTANGLED_TANK, RenderLayer.getCutoutMipped())
            RenderLayers.setRenderLayer(BlockCompendium.TANK, RenderLayer.getCutoutMipped())

            ModelPredicateProviderRegistry.register(
                ItemCompendium.MEASURING_TAPE,
                ModIdentifier.of("extended"),
                MeasuringTapePredicateProvider()
            )
        }
    }

}
