package io.github.lucaargolo.kibe.mixin;

import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ExperienceOrbEntity.class)
public interface ExperienceOrbEntityAccessor {

    @Accessor int getAmount();

    @Accessor int getPickingCount();

    @Accessor void setPickingCount(int count);

    @Invoker("repairPlayerGears")
    int kibe$repairPlayerGears(ServerPlayerEntity player, int amount);

}
