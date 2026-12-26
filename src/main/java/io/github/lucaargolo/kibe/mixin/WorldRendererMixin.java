package io.github.lucaargolo.kibe.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.lucaargolo.kibe.blockentity.DehumidifierBlockEntity;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {

    @WrapOperation(at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getTopY(Lnet/minecraft/world/Heightmap$Type;II)I"), method = "renderWeather")
    private int onRenderWeather(World world, Heightmap.Type heightmap, int x, int z, Operation<Integer> original) {
        if (DehumidifierBlockEntity.Companion.isBeingDehumidified(world.getRegistryKey(), x >> 4, z >> 4)) {
            return world.getTopY() + 1;
        }
        return original.call(world, heightmap, x, z);
    }

    @WrapOperation(at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldView;getTopPosition(Lnet/minecraft/world/Heightmap$Type;Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/util/math/BlockPos;"), method = "tickRainSplashing")
    private BlockPos onTickRainSplashing(WorldView world, Heightmap.Type heightmap, BlockPos pos, Operation<BlockPos> original) {
        if (world instanceof World level && DehumidifierBlockEntity.Companion.isBeingDehumidified(level.getRegistryKey(), pos.getX() >> 4, pos.getZ() >> 4)) {
            return new BlockPos(pos.getX(), level.getTopY() + 1, pos.getZ());
        }
        return original.call(world, heightmap, pos);
    }

}
