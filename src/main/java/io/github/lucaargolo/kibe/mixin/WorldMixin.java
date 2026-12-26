package io.github.lucaargolo.kibe.mixin;

import io.github.lucaargolo.kibe.blockentity.DehumidifierBlockEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public abstract class WorldMixin {

    @Shadow @Final
    public boolean isClient;

    @Shadow
    public abstract RegistryKey<World> getRegistryKey();

    @Inject(at = @At("HEAD"), method = "hasRain", cancellable = true)
    private void hasRain(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (isClient) {
            if (DehumidifierBlockEntity.Companion.isBeingDehumidified(getRegistryKey(), pos.getX() >> 4, pos.getZ() >> 4)) {
                cir.setReturnValue(false);
            }
        }
    }

}
