package io.github.lucaargolo.kibe.mixin;

import io.github.lucaargolo.kibe.blockentity.XpShowerBlockEntity;
import net.minecraft.entity.ExperienceOrbEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ExperienceOrbEntity.class)
public abstract class ExperienceOrbEntityMixin {

    @Shadow private int amount;

    @Inject(method = "isMergeable(Lnet/minecraft/entity/ExperienceOrbEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void kibe$isolateShowerOrbMerge(ExperienceOrbEntity other, CallbackInfoReturnable<Boolean> cir) {
        ExperienceOrbEntity self = (ExperienceOrbEntity) (Object) this;
        boolean selfShower = self.getPersistentData().getBoolean(XpShowerBlockEntity.SHOWER_ORB_TAG);
        boolean otherShower = other.getPersistentData().getBoolean(XpShowerBlockEntity.SHOWER_ORB_TAG);
        if (selfShower != otherShower) {
            cir.setReturnValue(false);
            return;
        }
        if (selfShower) {
            int selfBase = self.getPersistentData().getInt(XpShowerBlockEntity.SHOWER_BASE_XP_TAG);
            int otherBase = other.getPersistentData().getInt(XpShowerBlockEntity.SHOWER_BASE_XP_TAG);
            if (selfBase != otherBase) {
                cir.setReturnValue(false);
                return;
            }
            // Allow identical shower orbs to merge with each other while bypassing static guard
            boolean canMerge = other != self
                    && !other.isRemoved()
                    && (other.getId() - self.getId()) % 40 == 0
                    && ((ExperienceOrbEntityAccessor) other).getAmount() == this.amount;
            cir.setReturnValue(canMerge);
        }
    }

    @Inject(method = "isMergeable(Lnet/minecraft/entity/ExperienceOrbEntity;II)Z", at = @At("HEAD"), cancellable = true)
    private static void kibe$preventNormalMergeIntoShowerOrb(ExperienceOrbEntity orb, int id, int amount, CallbackInfoReturnable<Boolean> cir) {
        if (orb.getPersistentData().getBoolean(XpShowerBlockEntity.SHOWER_ORB_TAG)) {
            cir.setReturnValue(false);
        }
    }

}
