package com.udpsendtofailed.glitch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class GlitchManager {
    private static final Map<Item, Item> GLITCHED_ITEMS = new HashMap<>();
    private static final Map<Identifier, Identifier> GLITCHED_SOUNDS = new HashMap<>();
    
    private static boolean initialized = false;

    // The Sonic Profiles
    private enum SoundCategory {
        IGNORE,         // Do not touch (UI, Critical mechanics)
        EXPLOSION,      // Loud, bass-heavy, dangerous (TNT, Creeper, Wither Spawn)
        VIOLENCE_MAJOR, // Loud creature noises (Roars, Screams, Raid Horns)
        VIOLENCE_MINOR, // Combat sounds (Hurt, Death, Hits)
        AGGRESSION,     // Warning sounds (Hiss, Growl, Angry, Charge)
        PROJECTILE,     // Whooshes (Shoot, Throw, Bow, Trident, Spit)
        CONSTRUCTION,   // Percussive blocks (Break, Place, Hit, Scrape, Till)
        FOOTSTEPS,      // Short, repetitive low-volume (Step, Land, Gallop, Fall)
        MECHANISM,      // Medium length mechanical (Doors, Chests, Pistons, Gates)
        CLICKS,         // Short mechanical (Buttons, Levers, Sensors, Tripwires)
        LIQUID,         // Wet sounds (Splash, Swim, Bucket, Drip, Flop)
        CONSUME,        // Biological interaction (Eat, Drink, Burp)
        ITEM_USE,       // Inventory noises (Equip, Shear, Brush, Dye, Bundle)
        LOOPS_AMBIENT,  // Continuous background (Rain, Fire, Cave, Water Loop, Beacon)
        LOOPS_MUSIC,    // Music discs and BGM
        VOCAL_IDLE,     // Passive mob noises (Say, Yes, No, Ambient, Pant)
        NOTES           // Musical notes (Note blocks, Chimes, Bells)
    }

    public static void reglitch(long seed) {
        GLITCHED_ITEMS.clear();
        GLITCHED_SOUNDS.clear();
        initialized = false;
        init(seed);
    }

    public static void init(long seed) {
        if (initialized) return;

        Random rng = new Random(seed);

        // --- 1. VISUALS ---
        List<Item> allItems = new ArrayList<>();
        for (Item item : Registries.ITEM) {
            if (item != Items.AIR) allItems.add(item);
        }
        List<Item> shuffledItems = new ArrayList<>(allItems);
        Collections.shuffle(shuffledItems, rng);
        for (int i = 0; i < allItems.size(); i++) {
            GLITCHED_ITEMS.put(allItems.get(i), shuffledItems.get(i));
        }

        // --- 2. AUDIO CLASSIFICATION ---
        // We create a map of lists to hold the buckets
        Map<SoundCategory, List<Identifier>> buckets = new HashMap<>();
        for (SoundCategory cat : SoundCategory.values()) {
            buckets.put(cat, new ArrayList<>());
        }

        for (SoundEvent sound : Registries.SOUND_EVENT) {
            Identifier id = Registries.SOUND_EVENT.getId(sound);
            if (id == null) continue;

            SoundCategory cat = classifySound(id);
            if (cat != SoundCategory.IGNORE) {
                buckets.get(cat).add(id);
            }
        }

        // --- 3. SCRAMBLE ---
        for (Map.Entry<SoundCategory, List<Identifier>> entry : buckets.entrySet()) {
            scrambleBucket(entry.getValue(), rng);
        }
        
        initialized = true;
    }

    /**
     * The Heart of the Beast. 
     * Parses 1790+ sounds into strict sonic profiles to prevent "Burp-Rain" issues.
     */
    private static SoundCategory classifySound(Identifier id) {
        String p = id.getPath();

        // 1. SAFETY EXCLUSIONS
        // "entity.item.break" must remain real for FalseDecayManager to trick the player.
        // "experience_orb" is too distinct to mess with comfortably (dopamine).
        if (p.startsWith("ui.") || p.equals("entity.item.break") || p.equals("intentionally_empty") || p.contains("experience")) {
            return SoundCategory.IGNORE;
        }

        // 2. LOOPS & AMBIENCE (Must detect these first to capture "weather.rain" etc)
        // Checks: music, record, ambient.* (but careful with mob ambient), weather, loops
        if (p.startsWith("music")) return SoundCategory.LOOPS_MUSIC;
        if (p.startsWith("ambient.cave") || p.startsWith("ambient.basalt") || p.startsWith("ambient.crimson") 
            || p.startsWith("ambient.nether") || p.startsWith("ambient.soul") || p.startsWith("ambient.warped") 
            || p.startsWith("ambient.underwater")) {
            return SoundCategory.LOOPS_AMBIENT;
        }
        if (p.startsWith("weather.") || p.endsWith(".loop") || p.endsWith(".mood") || p.endsWith(".additions")) {
            return SoundCategory.LOOPS_AMBIENT;
        }
        if (p.contains("beacon.ambient") || p.contains("conduit.ambient")) {
            return SoundCategory.LOOPS_AMBIENT;
        }

        // 3. EXPLOSIONS & LOUD EVENTS (Ear Safety / Terror)
        if (p.contains("explode") || p.contains("blast") || p.contains("thunder") || p.contains("lightning") 
            || p.contains("wither.spawn") || p.contains("dragon.death") || p.contains("sonic_boom")) {
            return SoundCategory.EXPLOSION;
        }

        // 4. MAJOR VIOLENCE (Screams, Roars)
        if (p.contains("roar") || p.contains("scream") || p.contains("shriek") || p.contains("raid.horn") 
            || p.contains("death") && (p.contains("dragon") || p.contains("wither"))) {
            return SoundCategory.VIOLENCE_MAJOR;
        }

        // 5. MECHANISMS (Doors, Chests - Distinct "Clunk" sounds)
        // Grouping open/close ensures a chest might sound like a door, which is good gaslighting.
        if (p.contains("door") || p.contains("chest") || p.contains("barrel") || p.contains("gate") 
            || p.contains("piston") || p.contains("shutter") || p.contains("vault")) {
            return SoundCategory.MECHANISM;
        }

        // 6. CLICKS (Redstone components)
        if (p.contains("button") || p.contains("lever") || p.contains("pressure_plate") || p.contains("tripwire") 
            || p.contains("comparator") || p.contains("sensor.clicking") || p.contains("dispenser")) {
            return SoundCategory.CLICKS;
        }

        // 7. CONSUMABLES (Biological Intake)
        if (p.contains("eat") || p.contains("drink") || p.contains("burp") || p.contains("swallow") || p.contains("belch")) {
            return SoundCategory.CONSUME;
        }

        // 8. LIQUIDS
        if (p.contains("swim") || p.contains("splash") || p.contains("water") || p.contains("lava") 
            || p.contains("bucket") || p.contains("drip") || p.contains("flop") || p.contains("squid")) {
            return SoundCategory.LIQUID;
        }

        // 9. ITEM USAGE / UTILITY
        if (p.contains("equip") || p.contains("shear") || p.contains("brush") || p.contains("strip") 
            || p.contains("till") || p.contains("carve") || p.contains("flatten") || p.contains("dye") 
            || p.contains("ink_sac") || p.contains("bonemeal") || p.contains("bundle") || p.contains("saddle")
            || p.contains("spyglass") || p.contains("flintandsteel")) {
            return SoundCategory.ITEM_USE;
        }

        // 10. PROJECTILES
        if (p.contains("shoot") || p.contains("throw") || p.contains("bow") || p.contains("trident") 
            || p.contains("launch") || p.contains("spit") || p.contains("firework")) {
            return SoundCategory.PROJECTILE;
        }

        // 11. AGGRESSION (The Warning Signs)
        if (p.contains("angry") || p.contains("growl") || p.contains("hiss") || p.contains("warn") 
            || p.contains("charge") || p.contains("primed") || p.contains("agitated") || p.contains("listening")) {
            return SoundCategory.AGGRESSION;
        }

        // 12. MINOR VIOLENCE (Hurt/Death/Damage)
        // Note: Dragon/Wither death caught in Major Violence above.
        if (p.contains("hurt") || p.contains("death") || p.contains("damage") || p.contains("burn") 
            || p.contains("crack") || p.contains("break_block") || p.contains("thorns")) {
            return SoundCategory.VIOLENCE_MINOR;
        }

        // 13. NOTES / CHIMES
        if (p.contains("note_block") || p.contains("chime") || p.contains("bell") || p.contains("amethyst")) {
            return SoundCategory.NOTES;
        }

        // 14. FOOTSTEPS / MOVEMENT (The Catch-All for physics)
        // Scuttle, Step, Land, Fall, Jump, Fly, Flap, Swoop
        if (p.contains("step") || p.contains("land") || p.contains("fall") || p.contains("jump") 
            || p.contains("fly") || p.contains("flap") || p.contains("swoop") || p.contains("gallop") 
            || p.contains("crawl") || p.contains("scuttle")) {
            return SoundCategory.FOOTSTEPS;
        }

        // 15. CONSTRUCTION (Block breaking/placing)
        if (p.startsWith("block.") && (p.contains("break") || p.contains("place") || p.contains("hit"))) {
            return SoundCategory.CONSTRUCTION;
        }

        // 16. VOCAL IDLE (Default for remaining entity sounds)
        // Ambient, Idle, Say, Trade, Celebrate, Yes, No
        return SoundCategory.VOCAL_IDLE;
    }

    private static void scrambleBucket(List<Identifier> bucket, Random rng) {
        if (bucket.size() < 2) return;
        List<Identifier> shuffled = new ArrayList<>(bucket);
        Collections.shuffle(shuffled, rng);
        for (int i = 0; i < bucket.size(); i++) {
            GLITCHED_SOUNDS.put(bucket.get(i), shuffled.get(i));
        }
    }

    public static ItemStack getGlitchedStack(ItemStack original) {
        if (!GlitchConfig.getInstance().visualGlitching) return original;
        if (original == null || original.isEmpty()) return original;
        if (!initialized) init(GlitchConfig.getInstance().currentSeed);

        Item originalItem = original.getItem();
        Item glitchedItem = GLITCHED_ITEMS.getOrDefault(originalItem, originalItem);
        if (glitchedItem == originalItem) return original;
        return new ItemStack(glitchedItem, original.getCount());
    }

    public static Identifier getGlitchedSound(Identifier originalId) {
        if (!GlitchConfig.getInstance().audioGlitching) return originalId;
        if (!initialized) init(GlitchConfig.getInstance().currentSeed);
        return GLITCHED_SOUNDS.getOrDefault(originalId, originalId);
    }
}