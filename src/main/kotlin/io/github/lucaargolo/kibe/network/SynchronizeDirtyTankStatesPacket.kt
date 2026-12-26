package io.github.lucaargolo.kibe.network

import io.github.lucaargolo.kibe.utils.ModIdentifier
import net.minecraft.network.RegistryByteBuf
import net.minecraft.network.codec.PacketCodec
import net.minecraft.network.codec.PacketCodecs
import net.minecraft.network.packet.CustomPayload
import net.neoforged.neoforge.fluids.FluidStack

data class SynchronizeDirtyTankStatesPacket(val map: Map<String, Map<String, FluidStack>>): CustomPayload {

    override fun getId() = ID

    companion object {
        val ID: CustomPayload.Id<SynchronizeDirtyTankStatesPacket> =
            CustomPayload.Id(ModIdentifier.of("synchronize_dirty_tank_states"))

        val PACKET_CODEC: PacketCodec<RegistryByteBuf, SynchronizeDirtyTankStatesPacket> = PacketCodec.tuple(
            PacketCodecs.map(
                ::LinkedHashMap,
                PacketCodecs.STRING,
                PacketCodecs.map(
                    ::LinkedHashMap,
                    PacketCodecs.STRING,
                    FluidStack.OPTIONAL_STREAM_CODEC
                )
            ),
            SynchronizeDirtyTankStatesPacket::map,
            ::SynchronizeDirtyTankStatesPacket
        )
    }

}
