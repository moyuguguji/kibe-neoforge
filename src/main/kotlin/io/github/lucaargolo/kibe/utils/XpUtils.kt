package io.github.lucaargolo.kibe.utils

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.fluid.FluidCompendium
import io.github.lucaargolo.kibe.fluid.miscellaneous.LiquidXpFluid
import io.github.lucaargolo.kibe.mixed.PlayerEntityMixed
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.sound.SoundCategory
import net.minecraft.sound.SoundEvents
import net.minecraft.util.ActionResult
import net.minecraft.util.Hand
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.FluidType
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import kotlin.math.min

object XpUtils {

    // 1000 mB / 100 = 10 mB per XP point (exact integer math, zero 81:1 rounding loss)
    const val MB_PER_XP = FluidType.BUCKET_VOLUME / 100

    private fun isTankValidXpDonor(tank: IFluidHandler): Boolean {
        if (tank.tanks <= 0) return false
        val stack = tank.getFluidInTank(0)
        return !stack.isEmpty && stack.fluid is LiquidXpFluid
    }

    fun expToReachNextLvl(nextLevelExp: Int, progress: Float): Int {
        return nextLevelExp - (nextLevelExp * progress).toInt()
    }

    fun convertXpToMilibuckets(xp: Int): Int = MB_PER_XP * xp

    fun convertMilibucketsToXp(milibuckets: Int): Int = milibuckets / MB_PER_XP

    fun donateXpAction(player: PlayerEntity, tank: IFluidHandler): ActionResult {
        if (tank.tanks <= 0) return ActionResult.FAIL
        val stored = tank.getFluidInTank(0)
        if (stored.isEmpty || stored.amount < MB_PER_XP) return ActionResult.FAIL

        val xpToNextLevel = expToReachNextLvl(player.nextLevelExperience, player.experienceProgress).coerceAtLeast(1)
        val rawToExtract = min(convertXpToMilibuckets(xpToNextLevel), stored.amount)
        val alignedToExtract = (rawToExtract / MB_PER_XP) * MB_PER_XP
        if (alignedToExtract < MB_PER_XP) return ActionResult.FAIL

        val request = FluidStack(FluidCompendium.LIQUID_XP, alignedToExtract)
        val simulated = tank.drain(request, IFluidHandler.FluidAction.SIMULATE)
        val alignedActual = (simulated.amount / MB_PER_XP) * MB_PER_XP
        if (alignedActual < MB_PER_XP) return ActionResult.FAIL

        val actual = tank.drain(FluidStack(FluidCompendium.LIQUID_XP, alignedActual), IFluidHandler.FluidAction.EXECUTE)
        val xpGained = convertMilibucketsToXp(actual.amount)
        if (xpGained <= 0) return ActionResult.FAIL

        if (KibeMod.CONFIG.miscellaneousModule.preventXpBonusExploit) {
            (player as PlayerEntityMixed).`kibe$addRawExperience`(xpGained)
        } else {
            player.addExperience(xpGained)
        }
        player.world.playSound(
            null,
            player.blockPos,
            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
            SoundCategory.AMBIENT,
            0.5f,
            player.world.random.nextBetween(3, 9).toFloat() / 10f
        )

        return ActionResult.success(player.world.isClient)
    }

    fun canPlayerDrinkXp(tank: IFluidHandler, player: PlayerEntity, hand: Hand): Boolean {
        return KibeMod.CONFIG.miscellaneousModule.xpTankDrinkOnRightClick &&
            player.mainHandStack.isEmpty &&
            hand == Hand.MAIN_HAND &&
            isTankValidXpDonor(tank)
    }

}
