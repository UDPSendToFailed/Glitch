package com.udpsendtofailed.glitch;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;

import java.util.LinkedList;
import java.util.Queue;
import java.util.Random;

public class HudGlitchManager {
    
    // Display values
    private static int renderHealth = 20;
    private static int renderLastHealth = 20;
    private static int renderFood = 20;
    private static int renderAir = 300;
    private static int renderArmor = 0;
    private static int hotbarOffset = 0; 

    // History & Lag
    private static final Queue<Integer> healthHistory = new LinkedList<>();
    private static final Queue<Integer> foodHistory = new LinkedList<>();
    
    // State
    private static int moodTimer = 0;
    private static Mood currentMood = Mood.NORMAL;
    private static int lagDelay = 0; 
    private static int inverseTrendTimer = 0;
    private static int lastRealHealth = 20;

    private enum Mood {
        NORMAL, LAGGY, INVERSE, DESYNC, HALLUCINATING
    }

    public static void tick(MinecraftClient client) {
        if (!GlitchConfig.getInstance().hudGlitching) return;
        if (client.player == null) return;
        if (client.isPaused()) return;

        PlayerEntity player = client.player;
        Random rng = new Random();
        int ticks = client.player.age;

        // 1. RECORD REALITY
        int realHealth = (int) Math.ceil(player.getHealth());
        int realFood = player.getHungerManager().getFoodLevel();
        
        healthHistory.add(realHealth);
        foodHistory.add(realFood);
        if (healthHistory.size() > 200) healthHistory.poll();
        if (foodHistory.size() > 200) foodHistory.poll();

        // 2. DETECT DAMAGE
        if (realHealth < lastRealHealth && currentMood == Mood.INVERSE) {
            inverseTrendTimer = 15; 
        }
        lastRealHealth = realHealth;

        // 3. MOOD SWITCHER
        if (moodTimer-- <= 0) {
            moodTimer = 200 + rng.nextInt(400);
            int roll = rng.nextInt(100);
            if (roll < 30) currentMood = Mood.NORMAL;
            else if (roll < 50) { currentMood = Mood.LAGGY; lagDelay = 10 + rng.nextInt(30); }
            else if (roll < 70) currentMood = Mood.INVERSE;
            else if (roll < 90) currentMood = Mood.DESYNC;
            else currentMood = Mood.HALLUCINATING;
        }

        // 4. CALCULATE HEALTH
        if (currentMood == Mood.HALLUCINATING && rng.nextInt(6000) == 0) {
            renderHealth = rng.nextInt(4) + 1; 
            simulatePhantomPain(player);
        } 
        else if (inverseTrendTimer > 0) {
            inverseTrendTimer--;
            if (renderHealth < 20) renderHealth++;
        }
        else {
            switch (currentMood) {
                case NORMAL: renderHealth = realHealth; break;
                case LAGGY: renderHealth = getHistory(healthHistory, lagDelay, realHealth); break;
                case INVERSE: renderHealth = getHistory(healthHistory, 5, realHealth); break;
                case DESYNC: 
                    if (ticks % 15 == 0) {
                        int drift = rng.nextBoolean() ? 1 : -1;
                        renderHealth = MathHelper.clamp(renderHealth + drift, 1, 20);
                    }
                    break;
                case HALLUCINATING:
                    if (ticks % 10 == 0 && rng.nextInt(3) == 0) {
                        renderHealth = MathHelper.clamp(renderHealth + (rng.nextInt(5) - 2), 1, 20);
                    }
                    break;
            }
        }

        // 5. FOOD
        renderFood = switch (currentMood) {
            case LAGGY -> getHistory(foodHistory, lagDelay, realFood);
            case HALLUCINATING -> (ticks % 20 == 0) ? rng.nextInt(20) : renderFood;
            default -> realFood;
        };

        // 6. SYNC LAST HEALTH
        if (renderHealth < renderLastHealth) {
            renderLastHealth = renderHealth + 1; 
        } else if (renderHealth > renderLastHealth) {
            renderLastHealth = renderHealth - 1;
        } else {
            renderLastHealth = renderHealth;
        }

        // 7. ARMOR
        int realArmor = player.getArmor();
        if (currentMood == Mood.DESYNC && rng.nextInt(50) == 0) {
            renderArmor = Math.max(0, realArmor - 5);
        } else {
            renderArmor = realArmor;
        }

        // 8. AIR
        int realAir = player.getAir();
        int maxAir = player.getMaxAir();
        if (player.isSubmergedInWater() || realAir < maxAir) {
            if (currentMood == Mood.INVERSE) {
                if (realAir < maxAir && rng.nextInt(20) == 0) renderAir = maxAir;
                else renderAir = realAir;
            } else if (currentMood == Mood.DESYNC) {
                if (ticks % 40 == 0) renderAir = realAir;
            } else {
                renderAir = realAir;
            }
        } else {
            renderAir = maxAir;
        }

        // 9. HOTBAR GLITCH
        hotbarOffset = 0;
        if (GlitchConfig.getInstance().hotbarGlitch && rng.nextInt(3000) == 0) {
            hotbarOffset = rng.nextBoolean() ? 1 : -1;
        }
    }

    public static int getGlitchedHotbarSlot(int realSlot) {
        if (hotbarOffset == 0) return realSlot;
        
        int fake = (realSlot + hotbarOffset) % 9;
        if (fake < 0) fake += 9;
        return fake;
    }

    private static void simulatePhantomPain(PlayerEntity player) {
        player.hurtTime = 10;
        player.maxHurtTime = 10;
        player.limbAnimator.setSpeed(1.5f);
        player.playSound(SoundEvents.ENTITY_PLAYER_HURT, 0.5f, 1.0f);
    }

    private static int getHistory(Queue<Integer> history, int delay, int fallback) {
        if (history.size() <= delay) return fallback;
        int target = history.size() - delay;
        int i = 0;
        for (Integer val : history) {
            if (i == target) return val;
            i++;
        }
        return fallback;
    }

    public static int getRenderHealth() { return GlitchConfig.getInstance().hudGlitching ? renderHealth : 20; }
    public static int getRenderLastHealth() { return GlitchConfig.getInstance().hudGlitching ? renderLastHealth : 20; }
    public static int getRenderFood() { return GlitchConfig.getInstance().hudGlitching ? renderFood : 20; }
    public static int getRenderAir() { return GlitchConfig.getInstance().hudGlitching ? renderAir : 300; }
    public static int getRenderArmor() { return GlitchConfig.getInstance().hudGlitching ? renderArmor : 0; }
}