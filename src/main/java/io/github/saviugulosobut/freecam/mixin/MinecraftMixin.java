package io.github.saviugulosobut.freecam.mixin;

import io.github.saviugulosobut.freecam.FreecamClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void freecam2pro$attack(CallbackInfoReturnable<Boolean> cir) {
        if (freecam2pro$blocked()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = {"continueAttack", "startUseItem", "pickBlockOrEntity"}, at = @At("HEAD"), cancellable = true)
    private void freecam2pro$block(CallbackInfo ci) {
        if (freecam2pro$blocked()) {
            ci.cancel();
        }
    }

    private static boolean freecam2pro$blocked() {
        return FreecamClient.freecam().isActive() && !FreecamClient.freecam().isControllingPlayer();
    }
}
