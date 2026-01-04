package com.udpsendtofailed.glitch.mixin;

import com.udpsendtofailed.glitch.GlitchConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Shadow @Final private MinecraftClient client;

    // =============================================================
    //               THE WANDERER TUNING BOARD
    // =============================================================

    // --- LIMITS ---
    // Max tilt in degrees.
    private static final float MAX_TILT_MOVING = 4.0f; 
    private static final float MAX_TILT_IDLE = 0.5f;   

    // --- SPEEDS (Interpolation Factor) ---
    private static final float SPEED_WALKING = 0.00025f; 
    private static final float SPEED_IDLE = 0.00005f; 
    private static final float SPEED_RESET = 0.0005f;

    // --- TIMINGS (Ticks) ---
    // 600 ticks = 30 seconds.
    // The "mood" lasts a long time.
    private static final int MIND_CHANGE_MIN = 600;  
    private static final int MIND_CHANGE_VAR = 1200; 

    // --- EVENTS ---
    // 1 in 32,000 ticks = Once every ~26 minutes.
    private static final int CHANCE_FAKE_HURT = 32000; 

    // =============================================================

    private float currentRoll = 0.0f;
    private float targetRoll = 0.0f;
    private float currentSpeed = SPEED_IDLE;
    private int decisionTimer = 0;
    
    private final Random rng = new Random();

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"))
    private void injectVertigo(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (!GlitchConfig.getInstance().vertigo) return;
        if (client.player == null) return;
        if (client.isPaused()) return;

        // 1. VANILLA OVERRIDE (Real Damage)
        if (client.player.hurtTime > 0) {
            currentRoll = 0.0f;
            targetRoll = 0.0f;
            return;
        }

        // 2. THE DECISION ENGINE
        if (decisionTimer-- <= 0) {
            pickNewTarget();
        }

        // 3. RARE EVENT: THE FAKE HURT
        if (rng.nextInt(CHANCE_FAKE_HURT) == 0) {
            triggerFakeHurt();
        }

        // 4. PHYSICS (Interpolation)
        float diff = targetRoll - currentRoll;
        currentRoll += diff * currentSpeed;

        // 5. RENDER
        if (Math.abs(currentRoll) > 0.02f) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(currentRoll));
        }
    }

    private void pickNewTarget() {
        decisionTimer = MIND_CHANGE_MIN + rng.nextInt(MIND_CHANGE_VAR);

        boolean isMoving = client.player.getVelocity().horizontalLengthSquared() > 0.0001;

        if (isMoving) {
            if (rng.nextFloat() < 0.7f) {
                targetRoll = (rng.nextFloat() * 2.0f - 1.0f) * MAX_TILT_MOVING;
            } else {
                targetRoll = 0.0f;
            }
            currentSpeed = SPEED_WALKING;
        } 
        else {
            if (rng.nextFloat() < 0.8f) {
                targetRoll = 0.0f;
                currentSpeed = SPEED_RESET;
            } else {
                targetRoll = (rng.nextFloat() * 2.0f - 1.0f) * MAX_TILT_IDLE;
                currentSpeed = SPEED_IDLE;
            }
        }
    }

    private void triggerFakeHurt() {
        client.player.hurtTime = 10;
        client.player.maxHurtTime = 10;
        client.player.playSound(SoundEvents.ENTITY_PLAYER_HURT, 1.0f, 1.0f);
        
        currentRoll = 0.0f;
        targetRoll = 0.0f;
        decisionTimer = 400; 
    }
}