package com.udpsendtofailed.glitch.mixin;

import com.udpsendtofailed.glitch.HudGlitchManager;
import com.udpsendtofailed.glitch.GlitchConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {

    // 1. Tooltips
    @Inject(method = "renderHeldItemTooltip", at = @At("HEAD"), cancellable = true)
    private void hideHeldItemTooltip(DrawContext context, CallbackInfo ci) {
        if (GlitchConfig.getInstance().visualGlitching) {
            ci.cancel();
        }
    }

    // 2. Health Value
    @ModifyVariable(method = "renderHealthBar", at = @At("HEAD"), ordinal = 5, argsOnly = true)
    private int glitchCurrentHealth(int health) {
        if (!GlitchConfig.getInstance().hudGlitching) return health;
        return HudGlitchManager.getRenderHealth();
    }

    // 3. Last Health
    @ModifyVariable(method = "renderHealthBar", at = @At("HEAD"), ordinal = 4, argsOnly = true)
    private int glitchLastHealth(int lastHealth) {
        if (!GlitchConfig.getInstance().hudGlitching) return lastHealth;
        return HudGlitchManager.getRenderLastHealth();
    }

    // 4. Food Level
    @Redirect(method = "renderFood", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/HungerManager;getFoodLevel()I"))
    private int glitchFoodLevel(HungerManager instance) {
        if (!GlitchConfig.getInstance().hudGlitching) return instance.getFoodLevel();
        return HudGlitchManager.getRenderFood();
    }

    // 5. Armor Level (Static fix applied previously)
    @Redirect(method = "renderArmor", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;getArmor()I"))
    private static int glitchArmor(PlayerEntity player) {
        if (!GlitchConfig.getInstance().hudGlitching) return player.getArmor();
        return HudGlitchManager.getRenderArmor();
    }

    // 6. Air Level
    @Redirect(method = "renderAirBubbles", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;getAir()I"))
    private int glitchAirLevel(PlayerEntity player) {
        if (!GlitchConfig.getInstance().hudGlitching) return player.getAir();
        
        int fakeAir = HudGlitchManager.getRenderAir();
        if (player.isSubmergedInWater() || player.getAir() < player.getMaxAir()) {
            return fakeAir;
        }
        return player.getAir();
    }

    // 7. Hotbar Glitch
    @Redirect(
        method = "renderHotbar", 
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerInventory;getSelectedSlot()I")
    )
    private int glitchHotbarSelection(PlayerInventory inventory) {
        int realSlot = inventory.getSelectedSlot();
        
        if (!GlitchConfig.getInstance().hotbarGlitch) {
            return realSlot;
        }
        
        return HudGlitchManager.getGlitchedHotbarSlot(realSlot);
    }
}