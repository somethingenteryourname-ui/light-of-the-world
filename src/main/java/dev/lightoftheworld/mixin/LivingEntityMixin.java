package dev.lightoftheworld.mixin;

import dev.lightoftheworld.item.ModEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Walk on Water: with the effect, still water is solid under your feet (like lava for a strider). Sneak to sink. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "canWalkOnFluid", at = @At("HEAD"), cancellable = true)
    private void lw$walkOnWater(FluidState state, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (state.isIn(FluidTags.WATER) && !self.isSneaking() && ModEffects.WATER_WALKING != null
                && self.hasStatusEffect(ModEffects.WATER_WALKING)) {
            cir.setReturnValue(true);
        }
    }
}
