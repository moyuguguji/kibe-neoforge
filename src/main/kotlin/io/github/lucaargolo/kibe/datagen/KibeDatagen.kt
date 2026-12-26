package io.github.lucaargolo.kibe.datagen

import net.neoforged.neoforge.data.event.GatherDataEvent

object KibeDatagen {

    fun onGatherData(event: GatherDataEvent) {
        val generator = event.generator
        val packOutput = generator.packOutput
        val lookupProvider = event.lookupProvider
        val existingFileHelper = event.existingFileHelper
        val includeServer = event.includeServer()

        KibeTagProvider.register(generator, packOutput, lookupProvider, existingFileHelper, includeServer)
        generator.addProvider(includeServer, KibeBlockLootProvider.create(packOutput, lookupProvider))
        generator.addProvider(includeServer, KibeRecipeProvider(packOutput, lookupProvider))
        generator.addProvider(includeServer, KibeEnchantmentProvider(packOutput, lookupProvider))
    }

}
