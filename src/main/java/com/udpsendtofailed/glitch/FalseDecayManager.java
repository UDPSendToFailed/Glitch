package com.udpsendtofailed.glitch;

import com.udpsendtofailed.glitch.mixin.PlayerInventoryAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;

import java.util.LinkedList;
import java.util.Queue;
import java.util.Random;

public class FalseDecayManager {

    private static final Queue<Runnable> packetQueue = new LinkedList<>();
    private static int packetDelayTimer = 0;

    public static void tick(MinecraftClient client) {
        if (packetQueue.isEmpty()) return;

        if (packetDelayTimer > 0) {
            packetDelayTimer--;
            return;
        }

        Runnable task = packetQueue.poll();
        if (task != null) {
            task.run();
            // Wait 2-4 ticks between clicks to look "human-ish" or at least acceptable
            packetDelayTimer = 2 + new Random().nextInt(2);
        }
    }

    public static int getFakeBarStep(ItemStack stack) {
        boolean realIsDamageable = stack.isDamageable();
        ItemStack visualStack = GlitchManager.getGlitchedStack(stack);
        boolean visualIsDamageable = visualStack.isDamageable();

        if (!realIsDamageable && !visualIsDamageable) return 13;

        if (!GlitchConfig.getInstance().visualGlitching || !GlitchConfig.getInstance().falseDecayVisuals) {
            return getVanillaStep(stack);
        }

        long seed = System.identityHashCode(stack) + GlitchConfig.getInstance().currentSeed;
        Random rng = new Random(seed);
        
        if (rng.nextFloat() > 0.2f) {
            return rng.nextInt(14); 
        }
        return getVanillaStep(stack);
    }

    public static int getFakeBarColor(ItemStack stack) {
        boolean realIsDamageable = stack.isDamageable();
        ItemStack visualStack = GlitchManager.getGlitchedStack(stack);
        boolean visualIsDamageable = visualStack.isDamageable();

        if (!realIsDamageable && !visualIsDamageable) return 0;

        if (!GlitchConfig.getInstance().visualGlitching || !GlitchConfig.getInstance().falseDecayVisuals) {
            return getVanillaColor(stack);
        }

        long seed = System.identityHashCode(stack) + GlitchConfig.getInstance().currentSeed;
        Random rng = new Random(seed);

        if (rng.nextFloat() > 0.2f) {
            float hue = rng.nextFloat();
            return MathHelper.hsvToRgb(hue, 1.0f, 1.0f);
        }
        return getVanillaColor(stack);
    }

    private static int getVanillaStep(ItemStack stack) {
        if (!stack.isDamageable()) return 13;
        int max = stack.getMaxDamage();
        if (max <= 0) return 13;
        return Math.round(13.0F - (float)stack.getDamage() * 13.0F / (float)max);
    }

    private static int getVanillaColor(ItemStack stack) {
        if (!stack.isDamageable()) return 0;
        int max = stack.getMaxDamage();
        if (max <= 0) return 0;
        float f = Math.max(0.0F, ((float)max - (float)stack.getDamage()) / (float)max);
        return MathHelper.hsvToRgb(f / 3.0F, 1.0F, 1.0F);
    }

    public static void tryFakeBreak(MinecraftClient client) {
        if (!GlitchConfig.getInstance().fakeItemBreak) return;
        if (client.player == null || client.interactionManager == null) return;
        if (!packetQueue.isEmpty()) return; // Don't queue more if busy
        
        // Approx 1 in 2000 ticks during usage
        if (new Random().nextInt(2000) != 0) return;

        ItemStack handStack = client.player.getMainHandStack();
        if (handStack.isEmpty() || !handStack.isDamageable()) return;

        queueInventorySwap(client);
    }

    private static void queueInventorySwap(MinecraftClient client) {
        ClientPlayerInteractionManager interaction = client.interactionManager;
        PlayerInventory inv = client.player.getInventory();
        int syncId = client.player.currentScreenHandler.syncId;
        
        int currentSlot = ((PlayerInventoryAccessor) inv).getSelectedSlot();
        int targetSlot = 9 + new Random().nextInt(27); // Main inventory
        int handledCurrentSlot = 36 + currentSlot; // Hotbar slots in Container

        client.player.playSound(SoundEvents.ENTITY_ITEM_BREAK.value(), 1.0f, 1.0f);

        // Queue the 3 clicks with delays
        packetQueue.add(() -> interaction.clickSlot(syncId, handledCurrentSlot, 0, SlotActionType.PICKUP, client.player));
        packetQueue.add(() -> interaction.clickSlot(syncId, targetSlot, 0, SlotActionType.PICKUP, client.player));
        packetQueue.add(() -> interaction.clickSlot(syncId, handledCurrentSlot, 0, SlotActionType.PICKUP, client.player));
    }
}