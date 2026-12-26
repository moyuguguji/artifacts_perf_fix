package com.artifactsperffix.mixin;

import artifacts.world.placement.SurfaceFlatnessFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SurfaceFlatnessFilter.class, remap = false)
public abstract class SurfaceFlatnessFilterMixin {

    /**
     * Replaces non-short-circuiting 25-block Stream + BlockPos allocations with an early-exit
     * MutableBlockPos loop checking cheap isAir() before heavy isFaceSturdy().
     */
    @Inject(method = "shouldPlace", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$fastShouldPlace(
            PlacementContext context,
            RandomSource randomSource,
            BlockPos origin,
            CallbackInfoReturnable<Boolean> cir
    ) {
        BlockGetter level = context.getLevel();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();

        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();
        int matched = 0;
        int remaining = 25;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                remaining--;
                cursor.set(ox + dx, oy, oz + dz);
                if (level.getBlockState(cursor).isAir()) {
                    below.set(ox + dx, oy - 1, oz + dz);
                    if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                        if (++matched >= 6) {
                            cir.setReturnValue(true);
                            return;
                        }
                    }
                }
                if (matched + remaining < 6) {
                    cir.setReturnValue(false);
                    return;
                }
            }
        }
        cir.setReturnValue(false);
    }
}
