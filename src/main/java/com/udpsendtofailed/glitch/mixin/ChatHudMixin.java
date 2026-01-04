package com.udpsendtofailed.glitch.mixin;

import com.udpsendtofailed.glitch.GlitchConfig;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Random;

@Mixin(ChatHud.class)
public class ChatHudMixin {

    private final Random rng = new Random();

    @ModifyVariable(
        method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V", 
        at = @At("HEAD"), 
        argsOnly = true
    )
    private Text gaslightMessage(Text original) {
        if (!GlitchConfig.getInstance().chatGaslighting) return original;
        
        // 1 in 100 chance (approx). 
        // Use nextInt(100) == 0 for rare events. 
        // For testing use nextInt(1) which is always 0.
        if (rng.nextInt(100) != 0) return original;

        return glitchText(original);
    }

    private Text glitchText(Text text) {
        MutableText result;

        // 1. Handle Plain Text (e.g. System messages, raw strings)
        if (text.getContent() instanceof PlainTextContent content) {
            String string = content.string();
            if (!string.trim().isEmpty()) {
                string = applySubtleTypos(string);
            }
            result = Text.literal(string);
        } 
        // 2. Handle Translated Text (e.g. Chat: "<Player> Message")
        else if (text.getContent() instanceof TranslatableTextContent translatable) {
            Object[] args = translatable.getArgs();
            Object[] newArgs = new Object[args.length];

            for (int i = 0; i < args.length; i++) {
                if (args[i] instanceof Text t) {
                    // Recursively glitch text arguments (This is where the chat message usually hides)
                    newArgs[i] = glitchText(t);
                } else if (args[i] instanceof String s) {
                    // Glitch raw string arguments
                    newArgs[i] = applySubtleTypos(s);
                } else {
                    // Keep numbers/other args as is
                    newArgs[i] = args[i];
                }
            }
            result = Text.translatable(translatable.getKey(), newArgs);
        } 
        // 3. Fallback for Keybinds, Scores, NBT, etc.
        else {
            result = (MutableText) text.copyContentOnly();
        }

        // Apply original style (Color, Bold, Italic, Hover events)
        result.setStyle(text.getStyle());

        // Recursively handle siblings (Text appended to this text)
        for (Text sibling : text.getSiblings()) {
            result.append(glitchText(sibling));
        }

        return result;
    }

    private String applySubtleTypos(String input) {
        StringBuilder sb = new StringBuilder(input);
        int len = sb.length();
        if (len < 3) return input; 

        int action = rng.nextInt(4);
        int index = rng.nextInt(len);

        switch (action) {
            case 0: // Homoglyphs
                char c = sb.charAt(index);
                if (c == 'l') sb.setCharAt(index, 'I');
                else if (c == 'I') sb.setCharAt(index, 'l');
                else if (c == 'O') sb.setCharAt(index, '0');
                else if (c == 'a') sb.setCharAt(index, 'e');
                else if (c == 'e') sb.setCharAt(index, 'a');
                break;
            case 1: // Swap
                if (index < len - 1) {
                    char first = sb.charAt(index);
                    char second = sb.charAt(index + 1);
                    sb.setCharAt(index, second);
                    sb.setCharAt(index + 1, first);
                }
                break;
            case 2: // Stutter
                sb.insert(index, sb.charAt(index));
                break;
            case 3: // "rn" vs "m"
                if (sb.charAt(index) == 'm') {
                    sb.replace(index, index + 1, "rn");
                }
                break;
        }
        return sb.toString();
    }
}