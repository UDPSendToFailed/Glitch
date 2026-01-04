package com.udpsendtofailed.glitch.mixin;

import com.udpsendtofailed.glitch.GlitchManager;
import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SoundSystem.class)
public class SoundSystemMixin {

    @ModifyVariable(
        method = "play(Lnet/minecraft/client/sound/SoundInstance;)Lnet/minecraft/client/sound/SoundSystem$PlayResult;",
        at = @At("HEAD"),
        argsOnly = true
    )
    private SoundInstance glitchSound(SoundInstance original) {
        if (original == null) return null;

        // Only mess with sounds that extend AbstractSoundInstance (Standard implementation)
        // This avoids issues with weird custom sounds or wrappers.
        if (original instanceof AbstractSoundInstance abstractSound) {
            Identifier originalId = original.getId();
            
            // Safety check
            if (originalId == null) return original;

            Identifier glitchedId = GlitchManager.getGlitchedSound(originalId);

            if (!glitchedId.equals(originalId)) {
                // Cast to our Accessor interface to modify the final field
                ((AbstractSoundInstanceAccessor) abstractSound).setGlitchedId(glitchedId);
            }
        }

        return original;
    }
}