package dev.strength.clipper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class StrengthClipperClient implements ClientModInitializer {
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("strengthclipper", "main"));
    private static KeyBinding record, clip15, clip30, clip60;

    @Override
    public void onInitializeClient() {
        record = reg("record", GLFW.GLFW_KEY_F8);
        clip15 = reg("clip15", GLFW.GLFW_KEY_KP_1);
        clip30 = reg("clip30", GLFW.GLFW_KEY_KP_2);
        clip60 = reg("clip60", GLFW.GLFW_KEY_KP_3);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (record.wasPressed()) toggleRecording();
            while (clip15.wasPressed()) doClip(mc, 15);
            while (clip30.wasPressed()) doClip(mc, 30);
            while (clip60.wasPressed()) doClip(mc, 60);
        });

        // "S" button on the title screen and pause menu
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen instanceof TitleScreen || screen instanceof GameMenuScreen) {
                int x = (screen instanceof TitleScreen) ? w / 2 + 128 : w - 24;
                int y = (screen instanceof TitleScreen) ? h / 4 + 48 + 72 : 4;
                Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("S"),
                        b -> mc.setScreen(new StrengthClipperScreen(screen))).dimensions(x, y, 20, 20).build());
            }
        });

        // never leave ffmpeg running when the game closes
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Recorder.stop());
    }

    private static KeyBinding reg(String id, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.strengthclipper." + id,
                key, CATEGORY));
    }

    public static void toggleRecording() {
        MinecraftClient mc = MinecraftClient.getInstance();
        try {
            if (Recorder.isRecording()) {
                Recorder.stop();
                msg(mc, "\u00a7eStrengthClipper: recording saved");
            } else {
                Recorder.start(findWindowTitle(mc));
                msg(mc, "\u00a7cStrengthClipper: \u25cf recording");
            }
        } catch (Exception e) {
            msg(mc, "\u00a7cStrengthClipper: could not start (is ffmpeg installed?)");
        }
    }

    // getWindowTitle() is private in MinecraftClient, so find it by signature (works with any mapping names)
    private static String findWindowTitle(MinecraftClient mc) {
        for (java.lang.reflect.Method m : MinecraftClient.class.getDeclaredMethods()) {
            if (m.getParameterCount() == 0 && m.getReturnType() == String.class
                    && !java.lang.reflect.Modifier.isStatic(m.getModifiers())) {
                try {
                    m.setAccessible(true);
                    Object r = m.invoke(mc);
                    if (r instanceof String str && str.startsWith("Minecraft")) return str;
                } catch (Throwable ignored) {}
            }
        }
        return null; // fallback: record the whole desktop
    }

    private static void doClip(MinecraftClient mc, int s) {
        msg(mc, Recorder.clip(s) ? "\u00a7aStrengthClipper: saving last " + s + "s clip"
                                 : "\u00a7cStrengthClipper: start recording first (clipper needs the buffer)");
    }

    private static void msg(MinecraftClient mc, String s) {
        if (mc.player != null) mc.player.sendMessage(Text.literal(s), true);
    }
}
