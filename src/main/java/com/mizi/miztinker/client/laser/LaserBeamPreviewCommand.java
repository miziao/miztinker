package com.mizi.miztinker.client.laser;

import com.mizi.miztinker.network.packets.LaserBeamPacket;
import com.mizi.miztinker.util.LaserBeamStyle;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** Local, harmless preview without adding a dependency to any existing modifier. */
@Mod.EventBusSubscriber(modid = "miztinker", value = Dist.CLIENT)
public final class LaserBeamPreviewCommand {
    private static final UUID PREVIEW_ID = UUID.fromString("1a69bbbe-9b95-4c12-9c39-7b6979cff482");

    private LaserBeamPreviewCommand() {}

    @SubscribeEvent
    public static void register(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("miztinker_laser_preview")
                .executes(context -> preview(context, 0x40FF40, 0.35F, 4, 0.25F))
                .then(Commands.literal("clear").executes(context -> {
                    ClientLaserBeams.clear();
                    context.getSource().sendSuccess(() -> Component.translatable("commands.miztinker.laser.cleared"), false);
                    return 1;
                }))
                .then(Commands.argument("rgb", StringArgumentType.word())
                        .then(Commands.argument("opacity", FloatArgumentType.floatArg(0, 1))
                                .then(Commands.argument("density", IntegerArgumentType.integer(1, LaserBeamStyle.MAX_DENSITY))
                                        .then(Commands.argument("radius", FloatArgumentType.floatArg(0.01F, LaserBeamStyle.MAX_RADIUS))
                                                .executes(LaserBeamPreviewCommand::preview))))));
    }

    private static int preview(CommandContext<CommandSourceStack> context) {
        String rgb = StringArgumentType.getString(context, "rgb");
        if (!rgb.matches("[0-9a-fA-F]{6}")) {
            context.getSource().sendFailure(Component.translatable("commands.miztinker.laser.invalid_color"));
            return 0;
        }
        return preview(context, Integer.parseInt(rgb, 16), FloatArgumentType.getFloat(context, "opacity"),
                IntegerArgumentType.getInteger(context, "density"), FloatArgumentType.getFloat(context, "radius"));
    }

    private static int preview(CommandContext<CommandSourceStack> context, int rgb, float opacity, int density, float radius) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return 0;
        Vec3 start = minecraft.player.getEyePosition().add(minecraft.player.getLookAngle().scale(2));
        Vec3 end = start.add(minecraft.player.getLookAngle().scale(32));
        ClientLaserBeams.receive(new LaserBeamPacket(minecraft.level.dimension().location(), PREVIEW_ID,
                start, end, new LaserBeamStyle(rgb, opacity, radius, density), 200));
        context.getSource().sendSuccess(() -> Component.translatable("commands.miztinker.laser.preview"), false);
        return 1;
    }
}
