package io.github.lucaargolo.kibe

import io.github.lucaargolo.kibe.block.BlockCompendium
import io.github.lucaargolo.kibe.blockentity.BigTorchBlockEntity
import io.github.lucaargolo.kibe.blockentity.BlockEntityCompendium
import io.github.lucaargolo.kibe.blockentity.DehumidifierBlockEntity
import io.github.lucaargolo.kibe.blockentity.HeaterBlockEntity
import io.github.lucaargolo.kibe.data.component.ComponentTypeCompendium
import io.github.lucaargolo.kibe.data.state.ChunkLoaderState
import io.github.lucaargolo.kibe.datagen.KibeDatagen
import io.github.lucaargolo.kibe.effect.EffectCompendium
import io.github.lucaargolo.kibe.entity.EntityCompendium
import io.github.lucaargolo.kibe.events.KibeEvents
import io.github.lucaargolo.kibe.fluid.FluidCompendium
import io.github.lucaargolo.kibe.item.ArmorMaterialCompendium
import io.github.lucaargolo.kibe.item.ItemCompendium
import io.github.lucaargolo.kibe.item.Magnet
import io.github.lucaargolo.kibe.item.SleepingBag
import io.github.lucaargolo.kibe.menu.ScreenHandlerCompendium
import io.github.lucaargolo.kibe.network.PacketCompendium
import io.github.lucaargolo.kibe.particle.ParticleCompendium
import io.github.lucaargolo.kibe.recipes.RecipeSerializerCompendium
import io.github.lucaargolo.kibe.recipes.RecipeTypeCompendium
import io.github.lucaargolo.kibe.utils.*
import io.github.lucaargolo.kibe.utils.helper.GliderHelper
import io.github.lucaargolo.kibe.utils.helper.TooltipHelper
import io.github.lucaargolo.kibe.utils.helper.TransferHelper
import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.PacketCodec
import net.minecraft.server.world.ServerWorld
import net.minecraft.util.DyeColor
import net.minecraft.util.collection.DefaultedList
import net.neoforged.api.distmarker.Dist
import net.neoforged.fml.ModList
import net.neoforged.fml.common.Mod
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent
import net.neoforged.fml.loading.FMLEnvironment
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.data.event.GatherDataEvent
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.event.level.LevelEvent
import net.neoforged.neoforge.event.server.ServerStartedEvent
import net.neoforged.neoforge.event.server.ServerStoppedEvent
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import thedarkcolour.kotlinforforge.neoforge.forge.MOD_BUS
import java.util.*

@Mod(KibeMod.MOD_ID)
object KibeMod {

    const val MOD_ID = "kibe"
    const val MOD_NAME = "Kibe"
    val FAKE_PLAYER_UUID: UUID = UUID.nameUUIDFromBytes("kibe:fake_player".toByteArray())
    val DEFAULT_RUNE_SET = DefaultedList.ofSize<DyeColor>(8, DyeColor.WHITE)

    val LONG_CODEC: PacketCodec<ByteBuf, Long> = object : PacketCodec<ByteBuf, Long> {
        override fun decode(byteBuf: ByteBuf): Long {
            return byteBuf.readLong()
        }

        override fun encode(byteBuf: ByteBuf, long: Long) {
            byteBuf.writeLong(long)
        }
    }

    val CLIENT: Boolean by lazy { FMLEnvironment.dist == Dist.CLIENT }
    val TRINKET: Boolean by lazy { ModList.get().isLoaded("curios") }

    val LOGGER: Logger = LogManager.getLogger("Kibe")

    val CONFIG: ModConfig = ModConfig()

    fun Boolean.toInt() = if (this) 1 else 0

    init {
        MOD_BUS.addListener(::onDataGen)
        MOD_BUS.addListener(::onCommonSetup)
        ModConfig.initialize()
        CreativeTab.initialize()
        RecipeSerializerCompendium.initialize()
        RecipeTypeCompendium.initialize()
        ArmorMaterialCompendium.initialize()
        FluidCompendium.initialize()
        BlockCompendium.initialize()
        ItemCompendium.initialize()
        ComponentTypeCompendium.initialize()
        BlockEntityCompendium.initialize()
        ScreenHandlerCompendium.initialize()
        EntityCompendium.initialize()
        EffectCompendium.initialize()
        ParticleCompendium.initialize()
        PacketCompendium.initialize()
        TransferHelper.initialize()
        EntangledTankSync.initialize()
        EntangledChestOpenState.initialize()
        KibeEvents.initialize()
        initChunkLoaderData()
    }

    fun onDataGen(event: GatherDataEvent) {
        RegistryCompendium.lazyTags.forEach { it.value }
        KibeDatagen.onGatherData(event)
    }

    private fun onCommonSetup(event: FMLCommonSetupEvent) {
        if (CLIENT) {
            TooltipHelper.initialize()
        }
    }

    fun initChunkLoaderData() {
        NeoForge.EVENT_BUS.addListener { event: ServerStartedEvent ->
            ChunkLoaderState.getPersistentState(event.server)
        }
        NeoForge.EVENT_BUS.addListener { _: ServerStoppedEvent ->
            BigTorchBlockEntity.clearAll()
            HeaterBlockEntity.clearAll()
            DehumidifierBlockEntity.clearAll()
            Magnet.clearCaches()
            SleepingBag.clearAll()
            SlimeBounceHandler.clearServer()
            GliderHelper.clearServer()
            EntangledChestOpenState.clearAll()
        }
        NeoForge.EVENT_BUS.addListener { event: LevelEvent.Unload ->
            val level = event.level
            if (level is ServerWorld) {
                BigTorchBlockEntity.clearWorld(level.registryKey)
                HeaterBlockEntity.clearWorld(level.registryKey)
            } else if (level is net.minecraft.world.World && level.isClient) {
                DehumidifierBlockEntity.clearWorld(level.registryKey)
            }
        }
        NeoForge.EVENT_BUS.addListener { event: PlayerEvent.PlayerLoggedOutEvent ->
            val player = event.entity
            Magnet.removePlayerCache(player.uuid)
            SleepingBag.playersSleeping.remove(player)
            SlimeBounceHandler.removeEntity(player)
            GliderHelper.removePlayer(player)
        }
    }

}
