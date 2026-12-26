package io.github.lucaargolo.kibe.datagen

import io.github.lucaargolo.kibe.KibeMod
import io.github.lucaargolo.kibe.block.BlockCompendium
import io.github.lucaargolo.kibe.fluid.FluidCompendium
import io.github.lucaargolo.kibe.item.ItemCompendium
import net.minecraft.data.DataGenerator
import net.minecraft.data.DataOutput
import net.minecraft.data.server.tag.ItemTagProvider
import net.minecraft.data.server.tag.TagProvider
import net.minecraft.fluid.Fluid
import net.minecraft.registry.RegistryKeys
import net.minecraft.registry.RegistryWrapper
import net.neoforged.neoforge.common.data.BlockTagsProvider
import net.neoforged.neoforge.common.data.ExistingFileHelper
import java.util.concurrent.CompletableFuture
import kotlin.jvm.optionals.getOrNull

object KibeTagProvider {

    fun register(
        generator: DataGenerator,
        output: DataOutput,
        lookupProvider: CompletableFuture<RegistryWrapper.WrapperLookup>,
        existingFileHelper: ExistingFileHelper,
        includeServer: Boolean
    ) {
        val blockTags = object : BlockTagsProvider(output, lookupProvider, KibeMod.MOD_ID, existingFileHelper) {
            override fun configure(registryLookup: RegistryWrapper.WrapperLookup) {
                BlockCompendium.tags.forEach { (key, entry) ->
                    val builder = getOrCreateTagBuilder(key)
                    entry.values.mapNotNull { holder -> holder.keyOrValue.left().getOrNull() }.forEach { builder.add(it) }
                    entry.children.forEach { builder.addOptionalTag(it.id) }
                }
            }
        }
        generator.addProvider(includeServer, blockTags)

        val itemTags = object : ItemTagProvider(output, lookupProvider, blockTags.tagLookupFuture, KibeMod.MOD_ID, existingFileHelper) {
            override fun configure(registryLookup: RegistryWrapper.WrapperLookup) {
                ItemCompendium.tags.forEach { (key, entry) ->
                    val builder = getOrCreateTagBuilder(key)
                    entry.values.mapNotNull { holder -> holder.keyOrValue.left().getOrNull() }.forEach { builder.add(it) }
                    entry.children.forEach { builder.addOptionalTag(it.id) }
                }
            }
        }
        generator.addProvider(includeServer, itemTags)

        val fluidTags = object : TagProvider<Fluid>(output, RegistryKeys.FLUID, lookupProvider, KibeMod.MOD_ID, existingFileHelper) {
            override fun configure(registryLookup: RegistryWrapper.WrapperLookup) {
                FluidCompendium.tags.forEach { (key, entry) ->
                    val builder = getOrCreateTagBuilder(key)
                    entry.values.mapNotNull { holder -> holder.keyOrValue.left().getOrNull() }.forEach { builder.add(it) }
                    entry.children.forEach { builder.addTag(it) }
                }
            }
        }
        generator.addProvider(includeServer, fluidTags)
    }

}
