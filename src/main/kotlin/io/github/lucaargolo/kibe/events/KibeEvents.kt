package io.github.lucaargolo.kibe.events

import io.github.lucaargolo.kibe.effect.EffectCompendium
import io.github.lucaargolo.kibe.enchantment.EnchantmentCompendium
import io.github.lucaargolo.kibe.item.ItemCompendium
import io.github.lucaargolo.kibe.utils.helper.LootHelper
import io.github.lucaargolo.kibe.utils.helper.SpikeHelper
import net.minecraft.component.DataComponentTypes
import net.minecraft.entity.mob.MobEntity
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.tag.ItemTags
import net.minecraft.text.Text
import net.minecraft.util.StringHelper
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.AnvilUpdateEvent
import net.neoforged.neoforge.event.entity.EntityTeleportEvent
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent
import net.neoforged.neoforge.event.entity.living.MobDespawnEvent
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent

object KibeEvents {

    fun initialize() {
        NeoForge.EVENT_BUS.addListener(::onAnvilUpdate)
        NeoForge.EVENT_BUS.addListener(::onEnderTeleport)
        NeoForge.EVENT_BUS.addListener(::onMobDespawn)
        NeoForge.EVENT_BUS.addListener(::onEntityInteract)
        NeoForge.EVENT_BUS.addListener(::onLivingDrops)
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

}
