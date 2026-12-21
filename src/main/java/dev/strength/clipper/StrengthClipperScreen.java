package dev.strength.clipper;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class StrengthClipperScreen extends Screen {
    private final Screen parent;
    private ButtonWidget recordBtn, fpsBtn;

    public StrengthClipperScreen(Screen parent) {
        super(Text.literal("StrengthClipper"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = width / 2 - 100, y = height / 4;

        recordBtn = addDrawableChild(ButtonWidget.builder(recordLabel(), b -> {
            StrengthClipperClient.toggleRecording();
            b.setMessage(recordLabel());
        }).dimensions(cx, y, 200, 20).build());

        fpsBtn = addDrawableChild(ButtonWidget.builder(fpsLabel(), b -> {
            if (Recorder.isRecording()) return; // FPS can only change between recordings
            Config.get().cycleFps();
            b.setMessage(fpsLabel());
        }).dimensions(cx, y + 24, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Open Videos folder (long recordings)"),
                b -> Recorder.openFolder(Recorder.VIDEOS)).dimensions(cx, y + 56, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Open Medal Clipper folder (clips)"),
                b -> Recorder.openFolder(Recorder.CLIPS)).dimensions(cx, y + 80, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Clip last 15s"),
                b -> Recorder.clip(15)).dimensions(cx, y + 112, 64, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("30s"),
                b -> Recorder.clip(30)).dimensions(cx + 68, y + 112, 64, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("60s"),
                b -> Recorder.clip(60)).dimensions(cx + 136, y + 112, 64, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"),
                b -> close()).dimensions(cx, y + 148, 200, 20).build());
    }

    private Text recordLabel() {
        return Text.literal(Recorder.isRecording() ? "Stop recording" : "Start recording");
    }

    private Text fpsLabel() {
        return Text.literal("Video FPS: " + Config.get().fps + (Recorder.isRecording() ? " (locked while recording)" : ""));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "StrengthClipper", width / 2, height / 4 - 20, 0xFFFFFF);
        String status = Recorder.isRecording() ? "\u00a7c\u25cf REC" : "\u00a77Not recording";
        ctx.drawCenteredTextWithShadow(textRenderer, status, width / 2, height / 4 + 176, 0xFFFFFF);
    }

    @Override
    public void close() { client.setScreen(parent); }
}
