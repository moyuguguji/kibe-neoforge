package io.github.lucaargolo.kibe.block

import com.mojang.serialization.MapCodec
import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.fluid.FluidCompendium
import io.github.lucaargolo.kibe.mixed.PlayerEntityMixed
import io.github.lucaargolo.kibe.utils.XpUtils
import net.minecraft.block.Block
import net.minecraft.block.BlockState
import net.minecraft.block.ShapeContext
import net.minecraft.entity.Entity
import net.minecraft.entity.ExperienceOrbEntity
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.MathHelper
import net.minecraft.util.shape.VoxelShape
import net.minecraft.world.BlockView
import net.minecraft.world.World
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import kotlin.math.pow

class XpDrain(settings: Settings): Block(settings) {

    override fun onEntityCollision(state: BlockState, world: World, pos: BlockPos, entity: Entity) {
        if (!world.isClient && entity is PlayerEntity) {
            val insertable = world.getCapability(Capabilities.FluidHandler.BLOCK, pos.down(), Direction.UP) ?: return

            var i = 3 + world.random.nextInt(5) + world.random.nextInt(5)
            i = MathHelper.floor(i * KibeMod.CONFIG.miscellaneousModule.xpDrainSpeedMultiplier)

            while (i > 0) {
                val j = ExperienceOrbEntity.roundToOrbSize(i)
                i -= j
                val availableXp = getTotalExperience(entity)
                val drainRequest = minOf(j, availableXp)
                if (drainRequest <= 0) break

                val simulated = insertable.fill(
                    FluidStack(FluidCompendium.LIQUID_XP, drainRequest * XpUtils.MB_PER_XP),
                    IFluidHandler.FluidAction.SIMULATE
                )
                val alignedXp = simulated / XpUtils.MB_PER_XP
                if (alignedXp <= 0) break

                val alignedMb = alignedXp * XpUtils.MB_PER_XP
                val inserted = insertable.fill(
                    FluidStack(FluidCompendium.LIQUID_XP, alignedMb),
                    IFluidHandler.FluidAction.EXECUTE
                )
                val actualXp = inserted / XpUtils.MB_PER_XP
                if (actualXp > 0) {
                    if (KibeMod.CONFIG.miscellaneousModule.preventXpBonusExploit) {
                        (entity as PlayerEntityMixed).`kibe$addRawExperience`(-actualXp)
                    } else {
                        entity.addExperience(-actualXp)
                    }
                } else {
                    break
                }
            }
        }
    }

    private fun getTotalExperience(player: PlayerEntity): Int {
        var experience: Int
        return when (val level: Int = player.experienceLevel) {
            in 0..15 -> {
                experience = MathHelper.ceil(level.toDouble().pow(2.0) + 6 * level)
                val requiredExperience = 2 * level + 7
                val currentExp = player.experienceProgress
                experience += MathHelper.ceil(currentExp * requiredExperience)
                experience
            }
            in 16..30 -> {
                experience = MathHelper.ceil(2.5 * level.toDouble().pow(2.0) - 40.5 * level + 360)
                val requiredExperience = 5 * level - 38
                val currentExp = player.experienceProgress
                experience += MathHelper.ceil(currentExp * requiredExperience)
                experience
            }
            else -> {
                experience = MathHelper.ceil(4.5 * level.toDouble().pow(2.0) - 162.5 * level + 2220)
                val requiredExperience = 9 * level - 158
                val currentExp = player.experienceProgress
                experience += MathHelper.ceil(currentExp * requiredExperience)
                experience
            }
        }
    }

    override fun getOutlineShape(state: BlockState, view: BlockView?, pos: BlockPos?, ePos: ShapeContext?): VoxelShape = SHAPE

    override fun getCollisionShape(state: BlockState, view: BlockView?, pos: BlockPos?, ePos: ShapeContext?): VoxelShape = SHAPE

    override fun getCodec(): MapCodec<XpDrain> = CODEC

    companion object {
        private val SHAPE = createCuboidShape(0.5, 0.0, 0.5, 15.5, 1.0, 15.5)
        private val CODEC: MapCodec<XpDrain> = createCodec(::XpDrain)
    }
}
