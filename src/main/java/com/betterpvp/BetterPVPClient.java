package com.betterpvp;

import com.betterpvp.config.ModConfig;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.hit.HitResult;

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

    public static void handleQuickSwitch(MinecraftClient client, HitResult.Type hitType) {
        if (client.player == null || client.getNetworkHandler() == null) return;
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

    private static void performSwitch(MinecraftClient client, int target, int start, boolean switchBack) {
        client.player.getInventory().setSelectedSlot(target);
        client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(target));

        if (switchBack) {
            long delayMs = 50 + (long) (Math.random() * 50);
            scheduler.schedule(() -> {
                client.execute(() -> {
                    if (client.player != null && client.getNetworkHandler() != null) {
                        client.player.getInventory().setSelectedSlot(start);
                        client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(start));
                    }
                });
            }, delayMs, TimeUnit.MILLISECONDS);
        }
    }
}