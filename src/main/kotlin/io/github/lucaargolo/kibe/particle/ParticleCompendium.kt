package io.github.lucaargolo.kibe.particle

import io.github.lucaargolo.kibe.utils.RegistryCompendium
import net.minecraft.particle.ParticleType
import net.minecraft.particle.SimpleParticleType
import net.minecraft.registry.Registries
import thedarkcolour.kotlinforforge.neoforge.forge.getValue

object ParticleCompendium: RegistryCompendium<ParticleType<*>>(Registries.PARTICLE_TYPE) {

    val WATER_DROPS by register("water_drops") { SimpleParticleType(false) }

}
