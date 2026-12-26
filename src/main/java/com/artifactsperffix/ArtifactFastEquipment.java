package com.artifactsperffix;

import artifacts.component.ability.AttributeModifiers;
import artifacts.component.ability.EquipmentAbility;
import artifacts.component.ability.mobeffect.EquipmentMobEffects;
import artifacts.equipment.EquipmentSlotProvider;
import artifacts.integration.minecraft.ArmorSlotProvider;
import artifacts.neoforge.integration.curios.CuriosSlotProvider;
import artifacts.registry.ModDataComponents;
import com.artifactsperffix.mixin.EquipmentSlotManagerAccessor;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Fast, short-circuiting equipment traversal utilities that respect Curios active slot states
 * and preserve full compatibility with any third-party EquipmentSlotProvider.
 */
public final class ArtifactFastEquipment {
    private static final boolean CURIOS_LOADED = ModList.get().isLoaded("curios");

    private ArtifactFastEquipment() {
    }

    public static boolean anyMatchStack(@Nullable LivingEntity entity, Predicate<ItemStack> predicate) {
        if (entity == null) {
            return false;
        }
        Set<EquipmentSlotProvider> providers = EquipmentSlotManagerAccessor.artifactsPerfFix$getSlotProviders();
        for (EquipmentSlotProvider provider : providers) {
            if (provider instanceof ArmorSlotProvider) {
                for (ItemStack stack : entity.getArmorAndBodyArmorSlots()) {
                    if (!stack.isEmpty() && predicate.test(stack)) {
                        return true;
                    }
                }
            } else if (CURIOS_LOADED && CuriosBridge.isCuriosProvider(provider)) {
                if (CuriosBridge.anyMatchCurio(entity, predicate)) {
                    return true;
                }
            } else {
                Boolean matched = provider.reduceEquipment(entity, Boolean.FALSE, (stack, acc) ->
                        Boolean.TRUE.equals(acc) || (!stack.isEmpty() && predicate.test(stack))
                );
                if (Boolean.TRUE.equals(matched)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void forEachStack(@Nullable LivingEntity entity, Consumer<ItemStack> consumer) {
        if (entity == null) {
            return;
        }
        Set<EquipmentSlotProvider> providers = EquipmentSlotManagerAccessor.artifactsPerfFix$getSlotProviders();
        for (EquipmentSlotProvider provider : providers) {
            if (provider instanceof ArmorSlotProvider) {
                for (ItemStack stack : entity.getArmorAndBodyArmorSlots()) {
                    if (!stack.isEmpty()) {
                        consumer.accept(stack);
                    }
                }
            } else if (CURIOS_LOADED && CuriosBridge.isCuriosProvider(provider)) {
                CuriosBridge.forEachCurio(entity, consumer);
            } else {
                provider.reduceEquipment(entity, null, (stack, ignored) -> {
                    if (!stack.isEmpty()) {
                        consumer.accept(stack);
                    }
                    return null;
                });
            }
        }
    }

    public static boolean hasComponent(DataComponentType<?> type, @Nullable LivingEntity entity) {
        return anyMatchStack(entity, stack -> stack.has(type));
    }

    public static <A extends EquipmentAbility> boolean hasAbilityActive(
            DataComponentType<A> type,
            @Nullable LivingEntity entity,
            boolean skipItemsOnCooldown,
            Predicate<A> predicate
    ) {
        if (entity == null) {
            return false;
        }
        Player player = (skipItemsOnCooldown && entity instanceof Player p) ? p : null;
        DataComponentType<?> disabledComponent = ModDataComponents.DISABLED_BY_TOGGLE.get();
        return anyMatchStack(entity, stack -> {
            A ability = stack.get(type);
            if (ability == null || !ability.isNonCosmetic()) {
                return false;
            }
            if (stack.has(disabledComponent)) {
                return false;
            }
            if (player != null && player.getCooldowns().isOnCooldown(stack.getItem())) {
                return false;
            }
            return predicate.test(ability);
        });
    }

    public static boolean hasAnyArtifactTooltipComponent(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.has(ModDataComponents.ATTRIBUTE_MODIFIERS.get())
                || stack.has(ModDataComponents.MOB_EFFECTS.get())
                || stack.has(ModDataComponents.POST_DAMAGE_EFFECTS.get())
                || stack.has(ModDataComponents.POST_DAMAGE_COOLDOWN.get())
                || stack.has(ModDataComponents.POST_EATING_EFFECTS.get())
                || stack.has(ModDataComponents.ATTACK_EFFECTS.get());
    }

    public static boolean isSlotActive(ICurioStacksHandler stacksHandler, int index) {
        NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();
        return activeStates.size() <= index || Boolean.TRUE.equals(activeStates.get(index));
    }

    /**
     * Checks whether the entity still wears an active artifact (other than {@code excludedStack})
     * granting an attribute modifier with the given id.
     */
    public static boolean hasActiveAttributeModifier(
            LivingEntity entity,
            ResourceLocation modifierId,
            @Nullable ItemStack excludedStack
    ) {
        DataComponentType<AttributeModifiers> attrType = ModDataComponents.ATTRIBUTE_MODIFIERS.get();
        DataComponentType<?> disabledType = ModDataComponents.DISABLED_BY_TOGGLE.get();
        Player player = entity instanceof Player p ? p : null;
        return anyMatchStack(entity, stack -> {
            if (stack == excludedStack || stack.has(disabledType)) {
                return false;
            }
            AttributeModifiers modifiers = stack.get(attrType);
            if (modifiers == null) {
                return false;
            }
            boolean onCooldown = player != null && player.getCooldowns().isOnCooldown(stack.getItem());
            for (AttributeModifiers.Entry entry : modifiers.entries()) {
                if (entry.id().equals(modifierId)
                        && entry.isNonCosmetic()
                        && (entry.ignoreCooldown() || !onCooldown)) {
                    return true;
                }
            }
            return false;
        });
    }

    /**
     * Checks whether the entity still wears an active artifact (other than {@code excludedStack})
     * granting the given mob effect.
     */
    public static boolean hasActiveMobEffect(
            LivingEntity entity,
            Holder<MobEffect> mobEffect,
            @Nullable ItemStack excludedStack
    ) {
        DataComponentType<EquipmentMobEffects> effectType = ModDataComponents.MOB_EFFECTS.get();
        DataComponentType<?> disabledType = ModDataComponents.DISABLED_BY_TOGGLE.get();
        Player player = entity instanceof Player p ? p : null;
        return anyMatchStack(entity, stack -> {
            if (stack == excludedStack || stack.has(disabledType)) {
                return false;
            }
            EquipmentMobEffects effects = stack.get(effectType);
            if (effects == null) {
                return false;
            }
            if (player != null && player.getCooldowns().isOnCooldown(stack.getItem())) {
                return false;
            }
            for (EquipmentMobEffects.Entry entry : effects.entries()) {
                if (entry.provider().mobEffect().equals(mobEffect) && entry.provider().canApply(entity)) {
                    return true;
                }
            }
            return false;
        });
    }

    private static final class CuriosBridge {
        private static boolean isCuriosProvider(EquipmentSlotProvider provider) {
            return provider instanceof CuriosSlotProvider;
        }

        private static boolean anyMatchCurio(LivingEntity entity, Predicate<ItemStack> predicate) {
            Optional<ICuriosItemHandler> itemHandler = CuriosApi.getCuriosInventory(entity);
            if (itemHandler.isEmpty()) {
                return false;
            }
            for (ICurioStacksHandler stacksHandler : itemHandler.get().getCurios().values()) {
                IDynamicStackHandler stacks = stacksHandler.getStacks();
                NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();
                int slotCount = stacks.getSlots();
                for (int i = 0; i < slotCount; i++) {
                    if (activeStates.size() > i && !Boolean.TRUE.equals(activeStates.get(i))) {
                        continue;
                    }
                    ItemStack item = stacks.getStackInSlot(i);
                    if (!item.isEmpty() && predicate.test(item)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private static void forEachCurio(LivingEntity entity, Consumer<ItemStack> consumer) {
            Optional<ICuriosItemHandler> itemHandler = CuriosApi.getCuriosInventory(entity);
            if (itemHandler.isEmpty()) {
                return;
            }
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
                        consumer.accept(item);
                    }
                }
            }
        }
    }
}
