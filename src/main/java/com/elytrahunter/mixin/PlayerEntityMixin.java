package com.elytrahunter.mixin;

import com.elytrahunter.HunterConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NoClip: PlayerEntity.tick() resets noClip (= isSpectator) first thing every tick.
 * Setting it again right after that reset (before the movement code runs) lets the local player pass through blocks.
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    @Inject(method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;tick()V"),
            require = 0)
    private void zenox$noClip(CallbackInfo ci) {
        if ((HunterConfig.noclipEnabled || HunterConfig.freecamEnabled) && (Object) this == MinecraftClient.getInstance().player) {
            ((Entity) (Object) this).noClip = true;
        }
    }
}
