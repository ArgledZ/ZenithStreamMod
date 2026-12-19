package pe.net.zenith.streammod.mixin;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pe.net.zenith.streammod.ZenithStreamConfig;

@Mixin(ItemStack.class)
public abstract class ItemStackTotemMixin {

    @Inject(method = "getMaxCount", at = @At("HEAD"), cancellable = true)
    private void zenithstream$stackableTotems(CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        if (self.isOf(Items.TOTEM_OF_UNDYING)) {
            int max = ZenithStreamConfig.get().totemMaxStackSize;
            if (max > 1) {
                cir.setReturnValue(Math.min(64, max));
            }
        }
    }
}
