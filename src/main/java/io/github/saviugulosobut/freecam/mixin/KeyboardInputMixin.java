package io.github.saviugulosobut.freecam.mixin;

import io.github.saviugulosobut.freecam.FreecamClient;
import io.github.saviugulosobut.freecam.FreecamController;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void freecam2pro$freeze(CallbackInfo ci) {
        FreecamController freecam = FreecamClient.freecam();
        if (freecam.isActive() && !freecam.isControllingPlayer()) {
            keyPresses = new Input(false, false, false, false, false, freecam.holdSneak(), false);
            moveVector = Vec2.ZERO;
        }
    }
}
