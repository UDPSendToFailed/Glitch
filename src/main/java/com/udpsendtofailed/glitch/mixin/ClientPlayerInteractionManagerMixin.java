package com.udpsendtofailed.glitch.mixin;

import com.udpsendtofailed.glitch.Glitch;
import com.udpsendtofailed.glitch.GlitchConfig;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {

    private final Random rng = new Random();

    @Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
    private void gaslightBlockClick(ClientPlayerEntity player, Hand hand, BlockHitResult hitResult, CallbackInfoReturnable<ActionResult> cir) {
        
        // 1. Treacherous Bridging (Shift Kick)
        // Now set to 1 in 750. 
        // If you place 50 blocks per bridge, this happens roughly every 15th bridge.
        // Rare enough to feel like a "player mistake."
        if (GlitchConfig.getInstance().treacherousBridging 
            && player.isSneaking() 
            && !player.getStackInHand(hand).isEmpty()) {
            
            if (rng.nextInt(750) == 0) {
                // 10 ticks = 500ms of forced un-sneak.
                // Long enough to fall, short enough to look like a stutter.
                Glitch.desneakTimer = 10;
            }
        }

        // 2. Dead Clicks (Input Failure)
        if (shouldFail()) {
            cir.setReturnValue(ActionResult.PASS);
        }
    }

    @Inject(method = "interactItem", at = @At("HEAD"), cancellable = true)
    private void gaslightItemClick(PlayerEntity player, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
        if (shouldFail()) {
            cir.setReturnValue(ActionResult.PASS);
        }
    }

    private boolean shouldFail() {
        if (!GlitchConfig.getInstance().deadClicks) return false;
        
        // 1 in 500 clicks fails.
        // Approx 5-6 times per hour of active gameplay.
        // Just enough to make the mouse feel "sticky" or "old".
        return rng.nextInt(500) == 0;
    }
}