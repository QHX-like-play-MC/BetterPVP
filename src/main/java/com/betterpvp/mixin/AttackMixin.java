package com.betterpvp.mixin;

import com.betterpvp.BetterPVPClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class AttackMixin {

    @Inject(method = "startAttack", at = @At("HEAD"))
    private void onStartAttack(CallbackInfoReturnable<Boolean> cir) {
        Minecraft client = (Minecraft) (Object) this;
        if (client.player == null || client.hitResult == null) return;

        // 过滤掉打方块
        if (client.hitResult.getType() == HitResult.Type.BLOCK) {
            return;
        }

        // 把准星类型传过去（MISS 或 ENTITY）
        BetterPVPClient.handleQuickSwitch(client, client.hitResult.getType());
    }
}
