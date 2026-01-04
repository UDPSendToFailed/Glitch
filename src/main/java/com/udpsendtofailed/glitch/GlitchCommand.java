package com.udpsendtofailed.glitch;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.context.CommandContext;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class GlitchCommand {

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(literal("glitch")
            .then(literal("scramble")
                .executes(context -> scramble(context)))
            
            .then(literal("seed")
                .executes(context -> getSeed(context))
                .then(argument("value", LongArgumentType.longArg())
                    .executes(context -> setSeed(context, LongArgumentType.getLong(context, "value")))))
        );
    }

    private static int scramble(CommandContext<FabricClientCommandSource> context) {
        Glitch.performReglitch(context.getSource().getClient());
        return 1;
    }

    private static int getSeed(CommandContext<FabricClientCommandSource> context) {
        long currentSeed = GlitchConfig.getInstance().currentSeed;
        
        ClickEvent copyAction = new ClickEvent.CopyToClipboard(String.valueOf(currentSeed));
        HoverEvent hoverAction = new HoverEvent.ShowText(Text.literal("Click to Copy"));

        // FIX: Set the color to DARK_GREEN right here in the style
        Text seedText = Text.literal(String.valueOf(currentSeed))
            .setStyle(Style.EMPTY
                .withColor(Formatting.DARK_GREEN) 
                .withClickEvent(copyAction)
                .withHoverEvent(hoverAction)
            );

        context.getSource().sendFeedback(
            Text.literal("[Glitch] ").formatted(Formatting.GRAY)
            .append(Text.literal("Current seed is ").formatted(Formatting.GREEN))
            .append(seedText)
        );
        return 1;
    }

    private static int setSeed(CommandContext<FabricClientCommandSource> context, long newSeed) {
        GlitchConfig.getInstance().currentSeed = newSeed;
        GlitchConfig.save();
        
        GlitchManager.reglitch(newSeed);
        
        if (context.getSource().getClient().worldRenderer != null) {
            context.getSource().getClient().execute(() -> {
                context.getSource().getClient().worldRenderer.reload();
            });
        }

        context.getSource().sendFeedback(
            Text.literal("[Glitch] ").formatted(Formatting.GRAY)
            .append(Text.literal("Reality has been rewritten with seed ").formatted(Formatting.GREEN))
            .append(Text.literal(String.valueOf(newSeed)).formatted(Formatting.DARK_GREEN))
        );
        return 1;
    }
}