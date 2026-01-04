package com.udpsendtofailed.glitch;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

public class Glitch implements ClientModInitializer {
    public static final String MOD_ID = "glitch";
    private static KeyBinding glitchKey;
    
    // Timer to force the player to stop sneaking
    public static int desneakTimer = 0;

    @Override
    public void onInitializeClient() {
        GlitchConfig.getInstance();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            GlitchCommand.register(dispatcher);
        });

        glitchKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Glitch", 
                GLFW.GLFW_KEY_F8, 
                KeyBinding.Category.MISC
        ));

        // TICK EVENTS
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (glitchKey.wasPressed()) {
                performReglitch(client);
            }

            if (client.player != null && !client.isPaused()) {
                // 1. Fake Item Breaking & Inventory Swaps
                if (client.options.useKey.isPressed() || client.options.attackKey.isPressed()) {
                    FalseDecayManager.tryFakeBreak(client);
                }
                FalseDecayManager.tick(client);

                // 2. HUD Chaos
                HudGlitchManager.tick(client);

                // 3. Treacherous Bridging (The Shift Kick)
                if (desneakTimer > 0) {
                    desneakTimer--;
                    // Force the key to be "up" for this tick, regardless of physical input
                    client.options.sneakKey.setPressed(false);
                }
            }
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (GlitchConfig.getInstance().glitchOnWorldJoin) {
                long newSeed = System.nanoTime();
                GlitchConfig.getInstance().currentSeed = newSeed;
                GlitchConfig.save();
                GlitchManager.reglitch(newSeed);
            }
        });
    }

    public static void performReglitch(MinecraftClient client) {
        long newSeed = System.nanoTime();
        GlitchConfig.getInstance().currentSeed = newSeed;
        GlitchConfig.save();
        GlitchManager.reglitch(newSeed);

        if (client.worldRenderer != null) client.worldRenderer.reload();

        if (client.player != null) {
            client.player.sendMessage(
                Text.literal("[Glitch] ").formatted(Formatting.GRAY)
                .append(Text.literal("Reality has been rewritten.").formatted(Formatting.GREEN)), 
                false
            );
        }
    }
}