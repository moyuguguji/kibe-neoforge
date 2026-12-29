package io.github.lucaargolo.kibe.utils

import io.github.lucaargolo.kibe.KibeMod
import net.neoforged.fml.ModLoadingContext
import net.neoforged.neoforge.common.ModConfigSpec
import net.neoforged.fml.config.ModConfig as NeoForgeModConfig

class ModConfig {

    val miscellaneousModule: MiscellaneousModule = MiscellaneousModule()
    val chunkLoaderModule: ChunkLoaderModule = ChunkLoaderModule()

    class MiscellaneousModule {
        val tanksChangeLights: Boolean
            get() = readOrDefault(SPEC_HOLDERS.tanksChangeLights, true)

        val cursedDirtMobCap: Int
            get() = readOrDefault(SPEC_HOLDERS.cursedDirtMobCap, 25)

        val cursedDirtDenyList: List<String>
            get() = readOrDefault(SPEC_HOLDERS.cursedDirtDenyList, emptyList())

        val xpDrainSpeedMultiplier: Double
            get() = readOrDefault(SPEC_HOLDERS.xpDrainSpeedMultiplier, 1.0)

        val xpShowerSpeedMultiplier: Double
            get() = readOrDefault(SPEC_HOLDERS.xpShowerSpeedMultiplier, 1.0)

        val magnetRange: Double
            get() = readOrDefault(SPEC_HOLDERS.magnetRange, 8.0)

        val gliderUnbreakable: Boolean
            get() = readOrDefault(SPEC_HOLDERS.gliderUnbreakable, true)

        val gliderDurability: Int
            get() = readOrDefault(SPEC_HOLDERS.gliderDurability, 36000)

        val lassoDenyList: List<String>
            get() = readOrDefault(SPEC_HOLDERS.lassoDenyList, emptyList())

        val maxRingsPerPlayer: Int
            get() = readOrDefault(SPEC_HOLDERS.maxRingsPerPlayer, 1)

        val bigTorchBlocksSpawnerMobs: Boolean
            get() = readOrDefault(SPEC_HOLDERS.bigTorchBlocksSpawnerMobs, false)

        val xpTankDrinkOnRightClick: Boolean
            get() = readOrDefault(SPEC_HOLDERS.xpTankDrinkOnRightClick, true)

        val preventXpBonusExploit: Boolean
            get() = readOrDefault(SPEC_HOLDERS.preventXpBonusExploit, true)
    }

    class ChunkLoaderModule {
        val checkForPlayer: Boolean
            get() = readOrDefault(SPEC_HOLDERS.checkForPlayer, false)

        val maxPerPlayer: Int
            get() = readOrDefault(SPEC_HOLDERS.maxPerPlayer, -1)

        val maxOfflineTime: Long
            get() = readOrDefault(SPEC_HOLDERS.maxOfflineTime, -1L)
    }

    private class SpecHolders(builder: ModConfigSpec.Builder) {
        val tanksChangeLights: ModConfigSpec.BooleanValue
        val cursedDirtMobCap: ModConfigSpec.IntValue
        val cursedDirtDenyList: ModConfigSpec.ConfigValue<List<String>>
        val xpDrainSpeedMultiplier: ModConfigSpec.DoubleValue
        val xpShowerSpeedMultiplier: ModConfigSpec.DoubleValue
        val magnetRange: ModConfigSpec.DoubleValue
        val gliderUnbreakable: ModConfigSpec.BooleanValue
        val gliderDurability: ModConfigSpec.IntValue
        val lassoDenyList: ModConfigSpec.ConfigValue<List<String>>
        val maxRingsPerPlayer: ModConfigSpec.IntValue
        val bigTorchBlocksSpawnerMobs: ModConfigSpec.BooleanValue
        val xpTankDrinkOnRightClick: ModConfigSpec.BooleanValue
        val preventXpBonusExploit: ModConfigSpec.BooleanValue

        val checkForPlayer: ModConfigSpec.BooleanValue
        val maxPerPlayer: ModConfigSpec.IntValue
        val maxOfflineTime: ModConfigSpec.LongValue

        init {
            builder.comment("Miscellaneous settings")
                .translation("kibe.configuration.miscellaneous")
                .push("miscellaneous")
            tanksChangeLights = builder
                .comment("Should fluid changing inside tanks update the block's luminance.")
                .translation("kibe.configuration.tanksChangeLights")
                .define("tanksChangeLights", true)
            cursedDirtMobCap = builder
                .comment("How many mobs can the Cursed Dirt spawn in a chunk.")
                .translation("kibe.configuration.cursedDirtMobCap")
                .defineInRange("cursedDirtMobCap", 25, 0, 1000)
            cursedDirtDenyList = builder
                .comment("Entity IDs that aren't allowed to spawn on Cursed Dirt.")
                .translation("kibe.configuration.cursedDirtDenyList")
                .defineListAllowEmpty("cursedDirtDenyList", emptyList(), { "" }) { it is String }
            xpDrainSpeedMultiplier = builder
                .comment("The XP Drain speed multiplier.")
                .translation("kibe.configuration.xpDrainSpeedMultiplier")
                .defineInRange("xpDrainSpeedMultiplier", 1.0, 0.0, 100.0)
            xpShowerSpeedMultiplier = builder
                .comment("The XP Shower speed multiplier.")
                .translation("kibe.configuration.xpShowerSpeedMultiplier")
                .defineInRange("xpShowerSpeedMultiplier", 1.0, 0.0, 100.0)
            magnetRange = builder
                .comment("The pull range of the Magnet in blocks.")
                .translation("kibe.configuration.magnetRange")
                .defineInRange("magnetRange", 8.0, 1.0, 64.0)
            gliderUnbreakable = builder
                .comment("Whether gliders are unbreakable.")
                .translation("kibe.configuration.gliderUnbreakable")
                .define("gliderUnbreakable", true)
            gliderDurability = builder
                .comment("Glider durability in ticks (36000 = 30 minutes).")
                .translation("kibe.configuration.gliderDurability")
                .defineInRange("gliderDurability", 36000, 1, Int.MAX_VALUE)
            lassoDenyList = builder
                .comment("Entity IDs that aren't allowed to be captured by Lassos.")
                .translation("kibe.configuration.lassoDenyList")
                .defineListAllowEmpty("lassoDenyList", emptyList(), { "" }) { it is String }
            maxRingsPerPlayer = builder
                .comment("Maximum active ability rings per player (-1 for unlimited).")
                .translation("kibe.configuration.maxRingsPerPlayer")
                .defineInRange("maxRingsPerPlayer", 1, -1, 64)
            bigTorchBlocksSpawnerMobs = builder
                .comment("Whether the Big Torch also blocks mobs spawned by mob spawners.")
                .translation("kibe.configuration.bigTorchBlocksSpawnerMobs")
                .define("bigTorchBlocksSpawnerMobs", false)
            xpTankDrinkOnRightClick = builder
                .comment("Whether right-clicking an XP-filled tank lets the player drink XP.")
                .translation("kibe.configuration.xpTankDrinkOnRightClick")
                .define("xpTankDrinkOnRightClick", true)
            preventXpBonusExploit = builder
                .comment("Prevent infinite XP loops when XP gain multipliers are active with XP Drain, XP Shower, XP Tank drinking, or Vacuum Hopper (keeps Mending working).")
                .translation("kibe.configuration.preventXpBonusExploit")
                .define("preventXpBonusExploit", true)
            builder.pop()

            builder.comment("Chunk loader settings")
                .translation("kibe.configuration.chunk_loader")
                .push("chunk_loader")
            checkForPlayer = builder
                .comment("If enabled, chunk loaders will only work while their owner is online.")
                .translation("kibe.configuration.checkForPlayer")
                .define("checkForPlayer", false)
            maxPerPlayer = builder
                .comment("Limits how many active chunk loaders a player may own (-1 for unlimited).")
                .translation("kibe.configuration.maxPerPlayer")
                .defineInRange("maxPerPlayer", -1, -1, 1024)
            maxOfflineTime = builder
                .comment("Seconds before a chunk loader disables itself after its owner logs out (-1 to disable).")
                .translation("kibe.configuration.maxOfflineTime")
                .defineInRange("maxOfflineTime", -1L, -1L, Long.MAX_VALUE)
            builder.pop()
        }
    }

    companion object {
        private val SPEC_PAIR = ModConfigSpec.Builder().configure(::SpecHolders)
        private val SPEC_HOLDERS: SpecHolders = SPEC_PAIR.left
        val SPEC: ModConfigSpec = SPEC_PAIR.right

        private fun <T> readOrDefault(value: ModConfigSpec.ConfigValue<T>, defaultValue: T): T {
            return if (SPEC.isLoaded) value.get() else defaultValue
        }

        fun initialize() {
            ModLoadingContext.get().activeContainer.registerConfig(NeoForgeModConfig.Type.COMMON, SPEC)
            KibeMod.LOGGER.info("Registered NeoForge common config spec for ${KibeMod.MOD_NAME}.")
        }
    }

}
