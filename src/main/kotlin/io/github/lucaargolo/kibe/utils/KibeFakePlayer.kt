package io.github.lucaargolo.kibe.utils

import com.mojang.authlib.GameProfile
import io.github.lucaargolo.kibe.KibeMod
import net.minecraft.server.world.ServerWorld
import net.neoforged.neoforge.common.util.FakePlayer
import net.neoforged.neoforge.common.util.FakePlayerFactory

object KibeFakePlayer {

    private val PROFILE = GameProfile(KibeMod.FAKE_PLAYER_UUID, "[Kibe]")

    fun get(world: ServerWorld): FakePlayer {
        return FakePlayerFactory.get(world, PROFILE)
    }

}
