package com.betterpvp;

import com.betterpvp.config.ModConfig;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.phys.HitResult;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class BetterPVPClient implements ClientModInitializer {
    public static ModConfig CONFIG;
    private static final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    @Override
    public void onInitializeClient() {
        CONFIG = ModConfig.load();
    }

    public static void handleQuickSwitch(Minecraft client, HitResult.Type hitType) {
        if (client.player == null || client.getConnection() == null) return;
        if (!CONFIG.enableQuickSwitch || CONFIG.instances.isEmpty()) return;

        int currentSlot = client.player.getInventory().getSelectedSlot() + 1;

        for (ModConfig.QuickSwitchInstance instance : CONFIG.instances) {
            if (instance.startSlot == currentSlot && instance.startSlot != instance.targetSlot) {

                // 如果准星没有命中实体（即空挥 MISS），且该实例关闭了空挥切换，则跳过该实例
                if (hitType == HitResult.Type.MISS && !instance.switchOnMiss) {
                    continue;
                }

                performSwitch(client, instance.targetSlot - 1, currentSlot - 1, instance.switchBack);
                break;
            }
        }
    }

    private static void performSwitch(Minecraft client, int target, int start, boolean switchBack) {
        client.player.getInventory().setSelectedSlot(target);
        client.getConnection().send(new ServerboundSetCarriedItemPacket(target));

        if (switchBack) {
            long delayMs = 50 + (long) (Math.random() * 50);
            scheduler.schedule(() -> {
                client.execute(() -> {
                    if (client.player != null && client.getConnection() != null) {
                        client.player.getInventory().setSelectedSlot(start);
                        client.getConnection().send(new ServerboundSetCarriedItemPacket(start));
                    }
                });
            }, delayMs, TimeUnit.MILLISECONDS);
        }
    }
}
