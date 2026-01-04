package com.udpsendtofailed.glitch.mixin;

import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractSoundInstance.class)
public interface AbstractSoundInstanceAccessor {
    @Accessor("id") // Targets the 'id' field
    @Mutable        // Allows us to write to a final field
    void setGlitchedId(Identifier id);
}