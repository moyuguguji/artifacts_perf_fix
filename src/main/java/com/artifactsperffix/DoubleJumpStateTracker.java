package com.artifactsperffix;

import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight server-side validation for Cloud in a Bottle double jumps so modified clients
 * cannot spam infinite mid-air jumps via DoubleJumpPacket.
 */
public final class DoubleJumpStateTracker {
    private static final ConcurrentHashMap<UUID, Boolean> USED_IN_AIR = new ConcurrentHashMap<>();

    private DoubleJumpStateTracker() {
    }

    public static void onServerTick(ServerPlayer player) {
        if (player.onGround() || player.onClimbable() || player.getAbilities().flying) {
            USED_IN_AIR.remove(player.getUUID());
        }
    }

    public static boolean tryConsumeAirJump(ServerPlayer player) {
        if (player.isCreative() || player.onGround() || player.onClimbable()) {
            USED_IN_AIR.remove(player.getUUID());
            return true;
        }
        return USED_IN_AIR.putIfAbsent(player.getUUID(), Boolean.TRUE) == null;
    }

    public static void remove(UUID uuid) {
        USED_IN_AIR.remove(uuid);
    }

    public static void clearAll() {
        USED_IN_AIR.clear();
    }
}
