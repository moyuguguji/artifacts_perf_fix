package com.artifactsperffix.mixin;

import artifacts.world.placement.CeilingHeightFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CeilingHeightFilter.class, remap = false)
public abstract class CeilingHeightFilterMixin {
    @Shadow
    @Final
    private int maxHeight;

    @Inject(method = "shouldPlace", at = @At("HEAD"), cancellable = true)
    private void artifactsPerfFix$zeroAllocCeilingHeight(
            PlacementContext context,
            RandomSource random,
            BlockPos pos,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (this.maxHeight == 0) {
            cir.setReturnValue(true);
            return;
        }
        BlockPos.MutableBlockPos cursor = pos.mutable();
        for (int i = 1; i <= this.maxHeight; i++) {
            cursor.setY(pos.getY() + i);
            if (!context.getBlockState(cursor).isAir()) {
                cir.setReturnValue(true);
                return;
            }
        }
        cir.setReturnValue(false);
    }
}
