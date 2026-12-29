package io.github.lucaargolo.kibe.events

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.blockentity.XpShowerBlockEntity
import io.github.lucaargolo.kibe.effect.EffectCompendium
import io.github.lucaargolo.kibe.enchantment.EnchantmentCompendium
import io.github.lucaargolo.kibe.item.ItemCompendium
import io.github.lucaargolo.kibe.mixed.PlayerEntityMixed
import io.github.lucaargolo.kibe.mixin.ExperienceOrbEntityAccessor
import io.github.lucaargolo.kibe.utils.helper.LootHelper
import io.github.lucaargolo.kibe.utils.helper.SpikeHelper
import net.minecraft.component.DataComponentTypes
import net.minecraft.entity.mob.MobEntity
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.tag.ItemTags
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.text.Text
import net.minecraft.util.StringHelper
import net.neoforged.bus.api.EventPriority
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.AnvilUpdateEvent
import net.neoforged.neoforge.event.entity.EntityTeleportEvent
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent
import net.neoforged.neoforge.event.entity.living.MobDespawnEvent
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent

object KibeEvents {

    fun initialize() {
        NeoForge.EVENT_BUS.addListener(::onAnvilUpdate)
        NeoForge.EVENT_BUS.addListener(::onEnderTeleport)
        NeoForge.EVENT_BUS.addListener(::onMobDespawn)
        NeoForge.EVENT_BUS.addListener(::onEntityInteract)
        NeoForge.EVENT_BUS.addListener(::onLivingDrops)
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, ::onPickupXp)
    }

    private fun onAnvilUpdate(event: AnvilUpdateEvent) {
        val left = event.left
        val right = event.right
        if (!right.isOf(ItemCompendium.SLIME_BOOTS)) return
        if (!left.isIn(ItemTags.FOOT_ARMOR_ENCHANTABLE)) return
        val alreadySlimy = left.enchantments.enchantments.any {
            EnchantmentCompendium.SLIMY == it.key?.orElse(null)
        }
        if (alreadySlimy) return

        val slimyEntry = event.player.world.registryManager
            .getOptionalWrapper(RegistryKeys.ENCHANTMENT)
            .flatMap { it.getOptional(EnchantmentCompendium.SLIMY) }
            .orElse(null) ?: return

        val output = left.copy()
        output.addEnchantment(slimyEntry, 1)

        val customName = event.name
        if (!customName.isNullOrBlank() && !StringHelper.isBlank(customName)) {
            if (customName != left.name.string) {
                output.set(DataComponentTypes.CUSTOM_NAME, Text.literal(customName))
            }
        } else if (left.contains(DataComponentTypes.CUSTOM_NAME)) {
            output.remove(DataComponentTypes.CUSTOM_NAME)
        }

        event.output = output
        event.cost = 4L
        event.materialCost = 1
    }

    private fun onEnderTeleport(event: EntityTeleportEvent.EnderEntity) {
        if (event.entityLiving.hasStatusEffect(EffectCompendium.CURSED)) {
            event.isCanceled = true
        }
    }

    private fun onMobDespawn(event: MobDespawnEvent) {
        if (event.entity.hasStatusEffect(EffectCompendium.CURSED)) {
            event.result = MobDespawnEvent.Result.DENY
        }
    }

    private fun onEntityInteract(event: PlayerInteractEvent.EntityInteract) {
        val target = event.target as? MobEntity ?: return
        val stack = event.itemStack
        if (stack.isOf(ItemCompendium.GOLDEN_LASSO) ||
            stack.isOf(ItemCompendium.CURSED_LASSO) ||
            stack.isOf(ItemCompendium.DIAMOND_LASSO)
        ) {
            val result = stack.useOnEntity(event.entity, target, event.hand)
            if (result.isAccepted) {
                event.cancellationResult = result
                event.isCanceled = true
            }
        }
    }

    private fun onLivingDrops(event: LivingDropsEvent) {
        if (SpikeHelper.shouldCancelLootDrop(event.entity)) {
            event.isCanceled = true
            return
        }
        LootHelper.onLivingDrops(event)
    }

    private fun onPickupXp(event: PlayerXpEvent.PickupXp) {
        if (!KibeMod.CONFIG.miscellaneousModule.preventXpBonusExploit) return
        val orb = event.orb
        val persistentData = orb.persistentData
        if (!persistentData.getBoolean(XpShowerBlockEntity.SHOWER_ORB_TAG)) return
        val serverPlayer = event.entity as? ServerPlayerEntity ?: return

        // Cancel PickupXp at HIGHEST priority so XP-multiplier mods cannot boost shower-spawned orbs,
        // while preserving Mending repair and exact 1:1 XP conservation.
        event.isCanceled = true

        val accessor = orb as ExperienceOrbEntityAccessor
        val baseXp = persistentData.getInt(XpShowerBlockEntity.SHOWER_BASE_XP_TAG)
        val effectiveXp = if (baseXp > 0) minOf(accessor.amount, baseXp) else accessor.amount

        serverPlayer.experiencePickUpDelay = 2
        serverPlayer.sendPickup(orb, 1)
        val remaining = accessor.`kibe$repairPlayerGears`(serverPlayer, effectiveXp)
        if (remaining > 0) {
            (serverPlayer as PlayerEntityMixed).`kibe$addRawExperience`(remaining)
        }
        val nextCount = accessor.pickingCount - 1
        accessor.setPickingCount(nextCount)
        if (nextCount <= 0) {
            orb.discard()
        }
    }

}
