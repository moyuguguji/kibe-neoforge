package io.github.lucaargolo.kibe.mixin;

import io.github.lucaargolo.kibe.data.state.ChunkLoaderState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerWorld.class)
public class ServerWorldMixin {

    @Shadow @Final private MinecraftServer server;

    @Unique
    private ChunkLoaderState cachedChunkLoaderState = null;

    @Unique
    private ChunkLoaderState getCachedChunkLoaderState() {
        if (cachedChunkLoaderState == null) {
            if (server == null || server.getOverworld() == null) return null;
            cachedChunkLoaderState = ChunkLoaderState.Companion.getPersistentState(server);
        }
        return cachedChunkLoaderState;
    }

    @Inject(at = @At("HEAD"), method = "isChunkLoaded", cancellable = true)
    public void isChunkLoaded(long chunkPos, CallbackInfoReturnable<Boolean> cir) {
        ServerWorld serverWorld = (ServerWorld) (Object) this;
        ChunkLoaderState chunkLoaderState = getCachedChunkLoaderState();
        if (chunkLoaderState != null && chunkLoaderState.isItBeingChunkLoaded(serverWorld, new ChunkPos(chunkPos))) {
            cir.setReturnValue(true);
        }
    }

    @Inject(at = @At("HEAD"), method = "shouldTick(Lnet/minecraft/util/math/BlockPos;)Z", cancellable = true)
    public void shouldTick(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        ServerWorld serverWorld = (ServerWorld) (Object) this;
        ChunkLoaderState chunkLoaderState = getCachedChunkLoaderState();
        if (chunkLoaderState != null && chunkLoaderState.isItBeingChunkLoaded(serverWorld, new ChunkPos(pos))) {
            cir.setReturnValue(true);
        }
    }

    @Inject(at = @At("HEAD"), method = "shouldTick(Lnet/minecraft/util/math/ChunkPos;)Z", cancellable = true)
    public void shouldTick(ChunkPos pos, CallbackInfoReturnable<Boolean> cir) {
        ServerWorld serverWorld = (ServerWorld) (Object) this;
        ChunkLoaderState chunkLoaderState = getCachedChunkLoaderState();
        if (chunkLoaderState != null && chunkLoaderState.isItBeingChunkLoaded(serverWorld, pos)) {
            cir.setReturnValue(true);
        }
    }

}
