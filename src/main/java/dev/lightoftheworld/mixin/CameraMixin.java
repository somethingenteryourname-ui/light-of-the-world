package dev.lightoftheworld.mixin;

import dev.lightoftheworld.client.CameraFx;
import dev.lightoftheworld.client.ClientAnims;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Camera shake on big moments, and the camera lowers when you kneel to pray (only the view moves). */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    private Vec3d pos;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPos(Vec3d pos);

    @Shadow
    public abstract float getYaw();

    @Shadow
    public abstract float getPitch();

    @Shadow
    public abstract Entity getFocusedEntity();

    @Inject(method = "update", at = @At("TAIL"))
    private void lw$camera(CallbackInfo ci) {
        Entity e = getFocusedEntity();
        if (e != null) {
            float kneel = ClientAnims.kneel(e.getId());
            if (kneel > 0) setPos(pos.add(0, -0.55 * kneel, 0));
        }
        float[] o = CameraFx.offset();
        if (o != null) setRotation(getYaw() + o[0], getPitch() + o[1]);
    }
}
