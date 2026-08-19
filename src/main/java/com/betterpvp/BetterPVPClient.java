package com.betterpvp;

import com.betterpvp.config.ModConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.world.World;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class BetterPVPClient implements ClientModInitializer {
    public static ModConfig CONFIG;
    // 单线程调度器，用于处理 100ms~200ms 的随机延迟，避免阻塞游戏主线程
    private static final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    @Override
    public void onInitializeClient() {
        CONFIG = ModConfig.load();
        AttackEntityCallback.EVENT.register(this::onAttackEntity);
    }

    private ActionResult onAttackEntity(PlayerEntity player, World world, Hand hand, Entity entity, EntityHitResult hitResult) {
        // 1. 仅在客户端且攻击目标是“玩家实体”时触发
        MinecraftClient client = MinecraftClient.getInstance();
        if (player != client.player) { // 删掉了 instanceof PlayerEntity 的判断
            return ActionResult.PASS; 
        }

        // 2. 校验配置合法性与触发条件
        if (!CONFIG.enableQuickSwitch) return ActionResult.PASS;
        if (CONFIG.startSlot < 0 || CONFIG.startSlot > 8 || CONFIG.targetSlot < 0 || CONFIG.targetSlot > 8) return ActionResult.PASS;
        if (CONFIG.startSlot == CONFIG.targetSlot) return ActionResult.PASS;
        
        // 3. 【已修复】使用 getSelectedSlot() 替代直接访问 private 字段
        if (client.player.getInventory().getSelectedSlot() != CONFIG.startSlot) {
            return ActionResult.PASS;
        }

        performQuickSwitch(client);
        return ActionResult.PASS;
    }

    private void performQuickSwitch(MinecraftClient client) {
        int target = CONFIG.targetSlot;
        int start = CONFIG.startSlot;

        // 【关键修改】不要使用 client.execute，直接在当前线程执行，确保 0 延迟
        // 1. 立即更新客户端本地状态（防止渲染卡顿）
        client.player.getInventory().setSelectedSlot(target);
        
        // 2. 立即向服务器发送切换包 (确保在攻击包之前或同时到达)
        if (client.getNetworkHandler() != null) {
            client.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(target));
        }

        // 3. 处理“切回去”
        if (CONFIG.switchBack) {
            // 这里必须加一点点延迟，否则“切回包”可能会跑到“攻击包”前面，导致失效
            // 建议延迟 50ms (1 tick) 到 100ms (2 ticks)，这是人类手速的极限，也是安全的
            long delayMs = 50 + (long) (Math.random() * 50); 

            scheduler.schedule(() -> {
                // 切回时也要确保在主线程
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