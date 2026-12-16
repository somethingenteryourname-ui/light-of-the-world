package dev.lightoftheworld.mixin;

import dev.lightoftheworld.item.ModEffects;
import net.minecraft.block.BlockState;
import net.minecraft.block.EntityShapeContext;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Walk on Water: with the effect, the surface of still water is solid right at the top of the water,
 * so you walk on it instead of wading in it. Sneak to sink.
 */
@Mixin(FluidBlock.class)
public abstract class FluidBlockMixin {

    private static final VoxelShape LW_SURFACE = VoxelShapes.cuboid(0, 0, 0, 1, 0.9, 1);

    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true, require = 0)
    private void lw$waterSurface(BlockState state, BlockView world, BlockPos pos, ShapeContext context,
                                 CallbackInfoReturnable<VoxelShape> cir) {
        if (!(context instanceof EntityShapeContext esc)) return;
        Entity e = esc.getEntity();
        if (!(e instanceof LivingEntity le) || le.isSneaking() || ModEffects.WATER_WALKING == null
                || !le.hasStatusEffect(ModEffects.WATER_WALKING)) return;
        FluidState fluid = state.getFluidState();
        if (!fluid.isIn(FluidTags.WATER) || !fluid.isStill()) return;
        if (world.getFluidState(pos.up()).isIn(FluidTags.WATER)) return;
        if (context.isAbove(LW_SURFACE, pos, true)) cir.setReturnValue(LW_SURFACE);
    }
}
