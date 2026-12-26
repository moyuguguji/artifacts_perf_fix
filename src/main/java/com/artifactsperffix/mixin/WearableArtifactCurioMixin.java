package com.artifactsperffix.mixin;

import artifacts.event.ArtifactHooks;
import artifacts.neoforge.integration.curios.WearableArtifactCurio;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Ensures unequipping via paths that bypass CurioChangeEvent (e.g. CurioStacksHandler#loseStacks
 * on slot shrink) still triggers Artifacts' unequip cleanup.
 */
@Mixin(value = WearableArtifactCurio.class, remap = false)
public abstract class WearableArtifactCurioMixin implements ICurioItem {

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        LivingEntity entity = slotContext.entity();
        if (entity != null && !entity.level().isClientSide()) {
            ArtifactHooks.onItemChanged(entity, stack, newStack);
        }
    }
}
