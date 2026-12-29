package io.github.lucaargolo.kibe.blockentity

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.fluid.FluidCompendium
import io.github.lucaargolo.kibe.utils.XpUtils
import net.minecraft.block.BlockState
import net.minecraft.block.entity.BlockEntity
import net.minecraft.entity.ExperienceOrbEntity
import net.minecraft.entity.MovementType
import net.minecraft.state.property.Properties
import net.minecraft.util.math.BlockPos
import net.minecraft.util.math.Direction
import net.minecraft.util.math.MathHelper
import net.minecraft.util.math.Vec3d
import net.minecraft.world.World
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.capability.IFluidHandler

class XpShowerBlockEntity(pos: BlockPos, state: BlockState): BlockEntity(BlockEntityCompendium.XP_SHOWER, pos, state) {

    var tickDelay = 0

    companion object {
        const val SHOWER_ORB_TAG = "kibe:from_shower"
        const val SHOWER_BASE_XP_TAG = "kibe:base_xp"

        fun tick(world: World, pos: BlockPos, state: BlockState, blockEntity: XpShowerBlockEntity) {
            if (world.isClient || state[Properties.ENABLED]) return
            if (blockEntity.tickDelay++ < 5) return else blockEntity.tickDelay = 0
            var dir = state[Properties.FACING]
            if (dir != Direction.UP) dir = dir.opposite

            val targetPos = pos.add(dir.vector)
            if (!world.isChunkLoaded(targetPos)) return
            val extractable = world.getCapability(Capabilities.FluidHandler.BLOCK, targetPos, dir.opposite) ?: return

            var i = 3 + world.random.nextInt(5) + world.random.nextInt(5)
            i = MathHelper.floor(i * KibeMod.CONFIG.miscellaneousModule.xpShowerSpeedMultiplier)

            while (i > 0) {
                val j = ExperienceOrbEntity.roundToOrbSize(i)
                i -= j
                val simulated = extractable.drain(
                    FluidStack(FluidCompendium.LIQUID_XP, j * XpUtils.MB_PER_XP),
                    IFluidHandler.FluidAction.SIMULATE
                )
                val alignedXp = simulated.amount / XpUtils.MB_PER_XP
                if (alignedXp <= 0) break

                val alignedMb = alignedXp * XpUtils.MB_PER_XP
                val actual = extractable.drain(
                    FluidStack(FluidCompendium.LIQUID_XP, alignedMb),
                    IFluidHandler.FluidAction.EXECUTE
                )
                val actualXp = actual.amount / XpUtils.MB_PER_XP
                if (actualXp > 0) {
                    val entity = ExperienceOrbEntity(world, pos.x + 0.5, pos.y + 0.2, pos.z + 0.5, actualXp)
                    entity.persistentData.putBoolean(SHOWER_ORB_TAG, true)
                    entity.persistentData.putInt(SHOWER_BASE_XP_TAG, actualXp)
                    entity.move(MovementType.SELF, Vec3d.ZERO)
                    entity.setVelocity(0.0, -0.5, 0.0)
                    world.spawnEntity(entity)
                } else {
                    break
                }
            }
        }

    }

}
