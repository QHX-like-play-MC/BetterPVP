package com.betterpvp.mixin;

import com.betterpvp.BetterPVPClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class AttackMixin {

    @Inject(method = "doAttack", at = @At("HEAD"))
    private void onDoAttack(CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient client = (MinecraftClient) (Object) this;
        if (client.player == null || client.crosshairTarget == null) return;

        // 过滤掉打方块
        if (client.crosshairTarget.getType() == HitResult.Type.BLOCK) {
            return;
        }

        // 把准星类型传过去（MISS 或 ENTITY）
        BetterPVPClient.handleQuickSwitch(client, client.crosshairTarget.getType());
    }
}