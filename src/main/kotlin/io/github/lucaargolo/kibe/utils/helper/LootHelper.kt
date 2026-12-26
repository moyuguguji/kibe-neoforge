package io.github.lucaargolo.kibe.utils.helper

import io.github.lucaargolo.kibe.effect.EffectCompendium
import io.github.lucaargolo.kibe.item.ItemCompendium
import net.minecraft.enchantment.EnchantmentHelper
import net.minecraft.enchantment.Enchantments
import net.minecraft.entity.ItemEntity
import net.minecraft.entity.LivingEntity
import net.minecraft.entity.mob.WitherSkeletonEntity
import net.minecraft.item.ItemStack
import net.minecraft.registry.RegistryKeys
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent
import kotlin.math.roundToInt

object LootHelper {

    /**
     * Native NeoForge replacement for Fabric LootTableEvents.
     * Supports both vanilla and modded mobs afflicted with the CURSED effect,
     * as well as Wither Skeletons, with Looting bonus scaling.
     */
    fun onLivingDrops(event: LivingDropsEvent) {
        val entity = event.entity
        val world = entity.world
        if (world.isClient) return

        val isWitherSkeleton = entity is WitherSkeletonEntity
        val isCursed = entity.hasStatusEffect(EffectCompendium.CURSED)
        if (!isWitherSkeleton && !isCursed) return

        val lootingLevel = getLootingLevel(event)
        val random = world.random

        if (isCursed && random.nextFloat() < 0.05f) {
            val count = 1 + computeLootingBonus(lootingLevel, random)
            event.drops.add(ItemEntity(world, entity.x, entity.y, entity.z, ItemStack(ItemCompendium.CURSED_DROPLETS, count)))
        }
        if (isWitherSkeleton && random.nextFloat() < 0.10f) {
            val count = 1 + computeLootingBonus(lootingLevel, random)
            event.drops.add(ItemEntity(world, entity.x, entity.y, entity.z, ItemStack(ItemCompendium.CURSED_DROPLETS, count)))
        }
    }

    private fun getLootingLevel(event: LivingDropsEvent): Int {
        val attacker = event.source.attacker as? LivingEntity ?: return 0
        val lootingEntry = event.entity.world.registryManager
            .getOptionalWrapper(RegistryKeys.ENCHANTMENT)
            .flatMap { it.getOptional(Enchantments.LOOTING) }
            .orElse(null) ?: return 0
        return EnchantmentHelper.getLevel(lootingEntry, attacker.mainHandStack)
    }

    private fun computeLootingBonus(lootingLevel: Int, random: net.minecraft.util.math.random.Random): Int {
        if (lootingLevel <= 0) return 0
        return (random.nextFloat() * 1.5f * lootingLevel).roundToInt()
    }

}
