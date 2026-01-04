package com.udpsendtofailed.glitch.mixin;

import com.udpsendtofailed.glitch.GlitchManager;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemModelManager.class)
public class ItemModelManagerMixin {

    /**
     * This method is responsible for preparing the visual state of an item 
     * (Model, GLINT, Tints) before it is sent to the renderer.
     * By swapping the stack here, we affect the visuals everywhere 
     * (Inventory, Hand, Dropped items).
     */
    @ModifyVariable(
        method = "update",
        at = @At("HEAD"),
        argsOnly = true
    )
    private ItemStack glitchVisuals(ItemStack stack) {
        return GlitchManager.getGlitchedStack(stack);
    }
}