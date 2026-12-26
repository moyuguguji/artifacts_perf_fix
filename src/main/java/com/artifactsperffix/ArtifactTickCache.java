package com.artifactsperffix;

import artifacts.component.ability.TickingAbility;
import artifacts.extensions.ability.LivingEntityExtensions;
import artifacts.registry.ModDataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Server-side per-entity cache of equipped stacks that carry at least one TickingAbility component.
 * Eliminates the 5x-per-tick full Curios/armor scan while re-verifying periodically (every 20 ticks)
 * and immediately on equipment/curio change events so external mods cannot cause stale/invalidated artifacts.
 */
public final class ArtifactTickCache {
    private static final long REVERIFY_INTERVAL_TICKS = 20L;
    private static final ConcurrentHashMap<UUID, Entry> CACHE = new ConcurrentHashMap<>();

    private ArtifactTickCache() {
    }

    public static void invalidate(LivingEntity entity) {
        Entry entry = CACHE.get(entity.getUUID());
        if (entry != null) {
            entry.dirty = true;
        }
    }

    public static void invalidateAll() {
        for (Entry entry : CACHE.values()) {
            entry.dirty = true;
        }
    }

    public static void remove(LivingEntity entity) {
        CACHE.remove(entity.getUUID());
    }

    public static void clearAll() {
        CACHE.clear();
    }

    public static boolean refreshTickingAbilities(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return false;
        }
        List<ItemStack> stacks = scanTickingStacks(entity);
        boolean hasAny = !stacks.isEmpty();
        ((LivingEntityExtensions) entity).artifacts$setTickingAbilities(hasAny);
        if (entity instanceof Player || hasAny) {
            Entry entry = CACHE.computeIfAbsent(entity.getUUID(), ignored -> new Entry());
            entry.tickingStacks = stacks;
            entry.lastScanGameTime = entity.level().getGameTime();
            entry.dirty = false;
        } else {
            CACHE.remove(entity.getUUID());
        }
        return hasAny;
    }

    public static void tickServerEntity(LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }

        boolean isPlayer = entity instanceof Player;
        if (!isPlayer && !((LivingEntityExtensions) entity).artifacts$hasTickingAbilities()) {
            return;
        }

        long gameTime = entity.level().getGameTime();
        Entry entry = CACHE.get(entity.getUUID());
        if (entry == null || entry.dirty || (gameTime - entry.lastScanGameTime) >= REVERIFY_INTERVAL_TICKS) {
            List<ItemStack> stacks = scanTickingStacks(entity);
            ((LivingEntityExtensions) entity).artifacts$setTickingAbilities(!stacks.isEmpty());
            if (isPlayer || !stacks.isEmpty()) {
                if (entry == null) {
                    entry = new Entry();
                    CACHE.put(entity.getUUID(), entry);
                }
                entry.tickingStacks = stacks;
                entry.lastScanGameTime = gameTime;
                entry.dirty = false;
            } else {
                CACHE.remove(entity.getUUID());
                return;
            }
        }

        List<ItemStack> tickingStacks = entry.tickingStacks;
        if (tickingStacks.isEmpty()) {
            return;
        }

        Player player = isPlayer ? (Player) entity : null;
        DataComponentType<?> disabledType = ModDataComponents.DISABLED_BY_TOGGLE.get();

        for (int i = 0; i < tickingStacks.size(); i++) {
            ItemStack stack = tickingStacks.get(i);
            if (stack.isEmpty()) {
                entry.dirty = true;
                continue;
            }
            boolean isOnCooldown = player != null && player.getCooldowns().isOnCooldown(stack.getItem());
            boolean isDisabled = stack.has(disabledType);
            for (Supplier<? extends DataComponentType<? extends TickingAbility>> supplier : ModDataComponents.TICKING_COMPONENTS) {
                TickingAbility ability = stack.get(supplier.get());
                if (ability != null) {
                    ability.wornTick(entity, isOnCooldown, isDisabled);
                }
            }
        }
    }

    private static List<ItemStack> scanTickingStacks(LivingEntity entity) {
        List<ItemStack> result = new ArrayList<>(4);
        ArtifactFastEquipment.forEachStack(entity, stack -> {
            if (hasAnyTickingComponent(stack)) {
                result.add(stack);
            }
        });
        return result.isEmpty() ? List.of() : result;
    }

    public static boolean hasAnyTickingComponent(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (Supplier<? extends DataComponentType<? extends TickingAbility>> supplier : ModDataComponents.TICKING_COMPONENTS) {
            if (stack.has(supplier.get())) {
                return true;
            }
        }
        return false;
    }

    private static final class Entry {
        List<ItemStack> tickingStacks = List.of();
        long lastScanGameTime = Long.MIN_VALUE;
        boolean dirty = true;
    }
}
