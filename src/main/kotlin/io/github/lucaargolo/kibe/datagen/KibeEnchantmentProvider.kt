package io.github.lucaargolo.kibe.datagen

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.enchantment.EnchantmentCompendium
import net.minecraft.component.type.AttributeModifierSlot
import net.minecraft.data.DataOutput
import net.minecraft.enchantment.Enchantment
import net.minecraft.registry.RegistryBuilder
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.RegistryWrapper
import net.minecraft.registry.tag.ItemTags
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider
import java.util.concurrent.CompletableFuture

class KibeEnchantmentProvider(
    output: DataOutput,
    registryLookup: CompletableFuture<RegistryWrapper.WrapperLookup>
) : DatapackBuiltinEntriesProvider(output, registryLookup, BUILDER, setOf(KibeMod.MOD_ID)) {

    companion object {
        val BUILDER: RegistryBuilder = RegistryBuilder().addRegistry(RegistryKeys.ENCHANTMENT) { context ->
            val items = context.getRegistryLookup(RegistryKeys.ITEM)
            context.register(
                EnchantmentCompendium.SLIMY,
                Enchantment.builder(
                    Enchantment.definition(
                        items.getOrThrow(ItemTags.FOOT_ARMOR_ENCHANTABLE),
                        2, 1,
                        Enchantment.leveledCost(10, 20),
                        Enchantment.leveledCost(60, 20),
                        4,
                        AttributeModifierSlot.FEET
                    )
                ).build(EnchantmentCompendium.SLIMY.value)
            )
        }
    }

}
