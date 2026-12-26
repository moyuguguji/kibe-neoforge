package io.github.lucaargolo.kibe.block


import com.mojang.serialization.MapCodec
import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.blockentity.BigTorchBlockEntity
import io.github.lucaargolo.kibe.effect.EffectCompendium
import io.github.lucaargolo.kibe.mixin.SpawnHelperInvoker
import net.minecraft.block.*
import net.minecraft.entity.LivingEntity
import net.minecraft.entity.SpawnGroup
import net.minecraft.entity.SpawnReason
import net.minecraft.entity.SpawnRestriction
import net.minecraft.entity.effect.StatusEffectInstance
import net.minecraft.entity.mob.MobEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.fluid.EmptyFluid
import net.minecraft.fluid.Fluids
import net.minecraft.registry.Registries
import net.minecraft.server.world.ServerWorld
import net.minecraft.state.StateManager
import net.minecraft.state.property.Properties
import net.minecraft.text.Text
import net.minecraft.util.ActionResult
import net.minecraft.util.hit.BlockHitResult
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Box
import net.minecraft.util.math.Direction
import net.minecraft.util.math.Vec3i
import net.minecraft.util.math.random.Random
import net.minecraft.world.Difficulty
import net.minecraft.world.GameRules
import net.minecraft.world.World
import net.minecraft.world.WorldView
import net.minecraft.world.biome.SpawnSettings.SpawnEntry
import net.minecraft.world.chunk.light.ChunkLightProvider
import java.util.*

class CursedDirt(settings: Settings): GrassBlock(settings) {

    init {
        defaultState = stateManager.defaultState.with(Properties.LEVEL_15, 15).with(Properties.SNOWY, false)
    }

    override fun appendProperties(stateManager: StateManager.Builder<Block, BlockState>) {
        stateManager.add(Properties.LEVEL_15)
        super.appendProperties(stateManager)
    }

    override fun onUse(state: BlockState, world: World, pos: BlockPos, player: PlayerEntity, hit: BlockHitResult): ActionResult {
        if (player.isSneaking && !world.isClient) {
            val entries = (world as ServerWorld).chunkManager.chunkGenerator.getEntitySpawnList(world.getBiome(pos), world.structureAccessor, SpawnGroup.MONSTER, pos.up()).entries
            if (entries.isEmpty()) {
                player.sendMessage(Text.translatable("chat.kibe.cursed_dirt.nothing"), false)
                return ActionResult.SUCCESS
            } else {
                val names = Text.translatable("chat.kibe.cursed_dirt.spawn")
                entries.forEachIndexed { index, entry ->
                    names.append(entry.type.name)
                    if(index < entries.size-1) names.append(", ")
                }
                player.sendMessage(names, false)
            }
            return ActionResult.SUCCESS
        }
        return ActionResult.FAIL
    }

    override fun randomTick(state: BlockState, world: ServerWorld, pos: BlockPos, random: Random) {
        if (!world.isChunkLoaded(pos)) return

        //Checks if its exposed to sunlight and spreads itself
        if (world.isDay && world.getBrightness(pos.up()) > 0.5F && world.isSkyVisible(pos.up())) {
            world.setBlockState(pos, Blocks.DIRT.defaultState)
            if(world.getBlockState(pos.up()).isAir) world.setBlockState(pos.up(), Blocks.FIRE.defaultState)
        } else {
            if (world.getLightLevel(pos.up()) <= 7) {
                repeat((0..3).count()) {
                    val randomPos = pos.add(Vec3i(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1))
                    if (canSpread(state, world, randomPos)) {
                        world.setBlockState(randomPos, defaultState.with(SNOWY, world.getBlockState(randomPos.up()).block == Blocks.SNOW).with(Properties.LEVEL_15, state[Properties.LEVEL_15]-1))
                    }
                }
            }
        }

        //Dont spawn mobs in peaceful, in non water liquids or when doMobSpawning is set to false
        if ((world.getFluidState(pos.up()).fluid !is EmptyFluid && world.getFluidState(pos.up()).fluid != Fluids.WATER && world.getFluidState(pos.up()).fluid != Fluids.FLOWING_WATER) || world.difficulty == Difficulty.PEACEFUL || !world.gameRules[GameRules.DO_MOB_SPAWNING].get()) return

        //Chunk mob cap for avoiding L A G (full world height range)
        val chunkPos = world.getChunk(pos).pos
        val entityList = world.getOtherEntities(
            null,
            Box(
                chunkPos.startX.toDouble(),
                world.bottomY.toDouble(),
                chunkPos.startZ.toDouble(),
                (chunkPos.endX + 1).toDouble(),
                world.topY.toDouble(),
                (chunkPos.endZ + 1).toDouble()
            )
        ) { it is MobEntity }
        if (entityList.size >= KibeMod.CONFIG.miscellaneousModule.cursedDirtMobCap) return

        BigTorchBlockEntity.setException(true)
        try {
            val entry = getSpawnableMonster(world, pos.up(), random)
            if (entry != null) {
                val mob = entry.type
                if (SpawnHelperInvoker.invokeCanSpawn(world, mob.spawnGroup, world.structureAccessor, world.chunkManager.chunkGenerator, entry, pos.up().mutableCopy(), 0.0)) {
                    val created = mob.create(world)
                    if (created != null) {
                        created.refreshPositionAndAngles(pos.x + 0.5, pos.y + 1.0, pos.z + 0.5, created.yaw, created.pitch)
                        if (!created.isInsideWall) {
                            if (created is MobEntity) {
                                created.initialize(world, world.getLocalDifficulty(BlockPos.ofFloored(created.pos)), SpawnReason.NATURAL, null)
                            }
                            if (world.tryLoadEntity(created) && created is LivingEntity) {
                                created.addStatusEffect(StatusEffectInstance(EffectCompendium.CURSED, 999999))
                            }
                        }
                    }
                }
            }
        } finally {
            BigTorchBlockEntity.setException(false)
        }
    }

    private fun canSpread(state: BlockState, world: ServerWorld, pos: BlockPos): Boolean {
        return (world.getBlockState(pos).block == Blocks.DIRT || world.getBlockState(pos).block == Blocks.GRASS_BLOCK) && canSurvive(world.getBlockState(pos), world, pos) && state[Properties.LEVEL_15] > 0
    }

    private fun canSurvive(state: BlockState, worldView: WorldView, pos: BlockPos): Boolean {
        val blockPos = pos.up()
        val blockState = worldView.getBlockState(blockPos)
        return if (blockState.block === Blocks.SNOW && blockState.get(SnowBlock.LAYERS) as Int == 1) {
            true
        } else {
            ChunkLightProvider.getRealisticOpacity(worldView, state, pos, blockState, blockPos, Direction.UP, blockState.getOpacity(worldView, blockPos)) < worldView.maxLightLevel
        }
    }

    private fun getSpawnableMonster(world: ServerWorld, pos: BlockPos, random: Random): SpawnEntry? {
        val optionalEntry: Optional<SpawnEntry> = SpawnHelperInvoker.invokePickRandomSpawnEntry(world, world.structureAccessor, world.chunkManager.chunkGenerator, SpawnGroup.MONSTER, random, pos)
        val entry = if(optionalEntry.isPresent) optionalEntry.get() else null ?: return null
        if(KibeMod.CONFIG.miscellaneousModule.cursedDirtDenyList.contains(Registries.ENTITY_TYPE.getId(entry.type).toString())) return null
        SpawnRestriction.canSpawn(entry.type, world, SpawnReason.NATURAL, pos, world.random).let {
            return if(it) entry else null
        }
    }

    @Suppress("UNCHECKED_CAST")
    override fun getCodec() = CODEC as MapCodec<GrassBlock>

    companion object {
        private val CODEC: MapCodec<CursedDirt> = createCodec(::CursedDirt)
    }

}