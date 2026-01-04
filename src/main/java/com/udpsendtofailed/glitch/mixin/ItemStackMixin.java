package com.udpsendtofailed.glitch.mixin;

import com.udpsendtofailed.glitch.FalseDecayManager;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class ItemStackMixin {

    @Inject(method = "getItemBarStep", at = @At("HEAD"), cancellable = true)
    private void glitchBarStep(CallbackInfoReturnable<Integer> cir) {
        // Force the bar width to be fake
        cir.setReturnValue(FalseDecayManager.getFakeBarStep((ItemStack) (Object) this));
    }

    @Inject(method = "getItemBarColor", at = @At("HEAD"), cancellable = true)
    private void glitchBarColor(CallbackInfoReturnable<Integer> cir) {
        // Force the bar color to be fake
        cir.setReturnValue(FalseDecayManager.getFakeBarColor((ItemStack) (Object) this));
    }

    @Inject(method = "isItemBarVisible", at = @At("HEAD"), cancellable = true)
    private void forceBarVisible(CallbackInfoReturnable<Boolean> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        // If our fake step says it's damaged (< 13), show the bar even if the real item is full health
        if (FalseDecayManager.getFakeBarStep(stack) < 13) {
            cir.setReturnValue(true);
        }
    }
}