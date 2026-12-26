package com.artifactsperffix.client;

import artifacts.component.ToggleIdentifier;
import artifacts.registry.ModDataComponents;
import artifacts.util.TooltipHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

/**
 * Client-side event handlers:
 * 1) Fixes Artifacts ItemStackMixin's inverted client/server check so toggle key tooltips and
 *    a clear [Disabled] status are actually shown on the client.
 * 2) Resets per-tick render caches on disconnect.
 */
public final class ArtifactClientEvents {
    private ArtifactClientEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ArtifactClientEvents::onItemTooltip);
        NeoForge.EVENT_BUS.addListener(ArtifactClientEvents::onClientDisconnect);
    }

    private static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        ArtifactClientCache.clear();
        com.artifactsperffix.NightVisionScaleCache.clear();
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        if (artifacts.Artifacts.CONFIG == null || !artifacts.Artifacts.CONFIG.client.showTooltips.get()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        ToggleIdentifier toggleId = stack.get(ModDataComponents.TOGGLE_KEY.get());
        if (toggleId == null || TooltipHelper.isCosmetic(stack)) {
            return;
        }

        boolean disabled = stack.has(ModDataComponents.DISABLED_BY_TOGGLE.get());
        List<Component> tooltip = event.getToolTip();
        KeyMapping key = null;
        try {
            key = artifacts.client.ToggleKeyHandlers.getKeyMapping(toggleId);
        } catch (IllegalArgumentException ignored) {
            // Uninitialized or unknown toggle identifier
        }

        if (disabled) {
            tooltip.add(Component.translatable("artifacts_perf_fix.tooltip.disabled")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            if (key != null && !key.isUnbound()) {
                tooltip.add(Component.translatable("artifacts_perf_fix.tooltip.disabled_hint", key.getTranslatedKeyMessage())
                        .withStyle(ChatFormatting.GRAY));
            } else {
                tooltip.add(Component.translatable("artifacts_perf_fix.tooltip.disabled_unbound")
                        .withStyle(ChatFormatting.GRAY));
            }
        } else if (key != null && !key.isUnbound()) {
            tooltip.add(Component.translatable("artifacts.tooltip.toggle_keymapping", key.getTranslatedKeyMessage())
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
