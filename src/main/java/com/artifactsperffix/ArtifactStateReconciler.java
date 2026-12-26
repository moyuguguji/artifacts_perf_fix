package com.artifactsperffix;

import artifacts.Artifacts;
import artifacts.component.ability.AttributeModifiers;
import artifacts.registry.ModDataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reconciles persistent Artifacts attribute modifiers on login, respawn, and dimension changes.
 * Fixes both stuck/orphaned permanent modifiers (e.g. from Curios slot shrinks or gravestone restores)
 * and missing modifiers after respawn/cloning.
 */
public final class ArtifactStateReconciler {
    private static final Set<String> DYNAMIC_MODIFIER_PATHS = Set.of(
            "mount_speed",
            "sprinting_speed",
            "sprinting_step_height",
            "umbrella_gravity",
            "movement_speed_on_snow"
    );

    private ArtifactStateReconciler() {
    }

    public static void reconcilePlayerAttributes(ServerPlayer player) {
        if (player.level().isClientSide()) {
            return;
        }

        Map<ResourceLocation, AttributeModifiers.Entry> desired = new HashMap<>();
        DataComponentType<AttributeModifiers> attrType = ModDataComponents.ATTRIBUTE_MODIFIERS.get();
        DataComponentType<?> disabledType = ModDataComponents.DISABLED_BY_TOGGLE.get();

        ArtifactFastEquipment.forEachStack(player, stack -> {
            if (stack.has(disabledType)) {
                return;
            }
            AttributeModifiers component = stack.get(attrType);
            if (component == null) {
                return;
            }
            boolean onCooldown = player.getCooldowns().isOnCooldown(stack.getItem());
            for (AttributeModifiers.Entry entry : component.entries()) {
                if (entry.isNonCosmetic() && (entry.ignoreCooldown() || !onCooldown)) {
                    desired.put(entry.id(), entry);
                }
            }
        });

        // 1) Remove any orphaned permanent artifacts:<item>/<attr> modifier that is no longer worn/active.
        Set<AttributeInstance> instances = new HashSet<>(player.getAttributes().getSyncableAttributes());
        for (AttributeInstance instance : instances) {
            List<ResourceLocation> toRemove = null;
            for (AttributeModifier modifier : instance.getModifiers()) {
                ResourceLocation id = modifier.id();
                if (Artifacts.MOD_ID.equals(id.getNamespace())
                        && !DYNAMIC_MODIFIER_PATHS.contains(id.getPath())
                        && id.getPath().indexOf('/') >= 0
                        && !desired.containsKey(id)) {
                    if (toRemove == null) {
                        toRemove = new ArrayList<>(2);
                    }
                    toRemove.add(id);
                }
            }
            if (toRemove != null) {
                for (ResourceLocation id : toRemove) {
                    instance.removeModifier(id);
                }
                if (instance.getAttribute().equals(Attributes.MAX_HEALTH) && player.getHealth() > player.getMaxHealth()) {
                    player.setHealth(player.getMaxHealth());
                }
            }
        }

        // 2) Ensure every currently active worn artifact's attribute modifier is present & up to date.
        for (AttributeModifiers.Entry entry : desired.values()) {
            AttributeInstance instance = player.getAttribute(entry.attribute());
            if (instance != null) {
                AttributeModifier existing = instance.getModifier(entry.id());
                double targetAmount = entry.amount().get();
                if (existing == null || Math.abs(existing.amount() - targetAmount) > 1.0E-5) {
                    instance.removeModifier(entry.id());
                    instance.addPermanentModifier(entry.createModifier());
                    if (entry.attribute().equals(Attributes.MAX_HEALTH) && player.getHealth() > player.getMaxHealth()) {
                        player.setHealth(player.getMaxHealth());
                    }
                }
            }
        }
    }
}
