package pe.net.zenith.streammod.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pe.net.zenith.streammod.client.ClientEffectManager;

@Environment(EnvType.CLIENT)
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends Input {

    @Inject(method = "tick", at = @At("TAIL"))
    private void zenithstream$modifyControls(boolean slowDown, float slowDownFactor, CallbackInfo ci) {
        if (ClientEffectManager.isActive("INVERT_CONTROLS")) {
            this.movementForward = -this.movementForward;
            this.movementSideways = -this.movementSideways;
        }
        if (ClientEffectManager.isActive("NO_JUMP")) {
            this.jumping = false;
        }
    }
}
