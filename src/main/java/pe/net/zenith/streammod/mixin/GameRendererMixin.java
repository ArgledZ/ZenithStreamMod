package pe.net.zenith.streammod.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pe.net.zenith.streammod.client.ClientEffectManager;

@Environment(EnvType.CLIENT)
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Inject(method = "tiltViewWhenHurt", at = @At("TAIL"))
    private void zenithstream$cameraEffects(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (ClientEffectManager.isActive("UPSIDE_DOWN")) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0f));
        }
        if (ClientEffectManager.isActive("CAMERA_SHAKE")) {
            double t = System.currentTimeMillis() * 0.045;
            float roll = (float) (Math.sin(t) * 6.5);
            float pitch = (float) (Math.cos(t * 1.3) * 4.5);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));
        }
    }
}
