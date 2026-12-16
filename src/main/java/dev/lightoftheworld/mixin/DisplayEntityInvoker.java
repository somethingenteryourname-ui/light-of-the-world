package dev.lightoftheworld.mixin;

import net.minecraft.entity.decoration.Brightness;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.util.math.AffineTransformation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the mod drive display entities (used for the big 3D power effects). */
@Mixin(DisplayEntity.class)
public interface DisplayEntityInvoker {

    @Invoker("setTransformation")
    void lw$setTransformation(AffineTransformation transformation);

    @Invoker("setInterpolationDuration")
    void lw$setInterpolationDuration(int ticks);

    @Invoker("setStartInterpolation")
    void lw$setStartInterpolation(int ticks);

    @Invoker("setTeleportDuration")
    void lw$setTeleportDuration(int ticks);

    @Invoker("setBillboardMode")
    void lw$setBillboardMode(DisplayEntity.BillboardMode mode);

    @Invoker("setBrightness")
    void lw$setBrightness(Brightness brightness);

    @Invoker("setViewRange")
    void lw$setViewRange(float range);

    @Invoker("setShadowRadius")
    void lw$setShadowRadius(float radius);
}
