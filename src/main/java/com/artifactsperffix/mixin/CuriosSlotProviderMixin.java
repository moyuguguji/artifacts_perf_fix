package com.artifactsperffix.mixin;

import artifacts.neoforge.integration.curios.CuriosSlotProvider;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.Optional;
import java.util.function.BiFunction;

@Mixin(value = CuriosSlotProvider.class, remap = false)
public abstract class CuriosSlotProviderMixin {

    @Inject(method = "reduceEquipment", at = @At("HEAD"), cancellable = true)
    private <T> void artifactsPerfFix$respectActiveStates(
            LivingEntity entity,
            T init,
            BiFunction<ItemStack, T, T> f,
            CallbackInfoReturnable<T> cir
    ) {
        Optional<ICuriosItemHandler> itemHandler = CuriosApi.getCuriosInventory(entity);
        if (itemHandler.isPresent()) {
            for (ICurioStacksHandler stacksHandler : itemHandler.get().getCurios().values()) {
                IDynamicStackHandler stacks = stacksHandler.getStacks();
                NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();
                int slotCount = stacks.getSlots();
                for (int i = 0; i < slotCount; i++) {
                    if (activeStates.size() > i && !Boolean.TRUE.equals(activeStates.get(i))) {
                        continue;
                    }
                    ItemStack item = stacks.getStackInSlot(i);
                    if (!item.isEmpty()) {
                        init = f.apply(item, init);
                    }
                }
            }
        }
        cir.setReturnValue(init);
    }
}
