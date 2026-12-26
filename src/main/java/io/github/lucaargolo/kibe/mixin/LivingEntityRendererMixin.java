package io.github.lucaargolo.kibe.mixin;

import io.github.lucaargolo.kibe.mixed.LivingEntityMixed;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {

    @Unique
    private static final Identifier KIBE_CURSED_TEXTURE = Identifier.ofVanilla("textures/block/coal_block.png");

    @Shadow
    public abstract M getModel();

    @Inject(at = @At("HEAD"), method = "getRenderLayer", cancellable = true)
    private void getRenderLayer(T entity, boolean showBody, boolean translucent, boolean showOutline, CallbackInfoReturnable<RenderLayer> info) {
        if (showBody && !translucent && entity instanceof LivingEntityMixed mixed && mixed.kibe$isCursed()) {
            info.setReturnValue(this.getModel().getLayer(KIBE_CURSED_TEXTURE));
        }
    }

}
