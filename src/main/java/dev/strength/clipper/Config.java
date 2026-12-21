package dev.strength.clipper;

import java.io.*;
import java.util.Properties;

public class Config {
    public static final int[] FPS_OPTIONS = {30, 60, 80, 100};
    private static Config INSTANCE;

    public int fps = 60;
    public String encoder = "h264_nvenc"; // use libx264 if you have no NVIDIA GPU (heavier on CPU)
    public String bitrate = "10M";
    public String mic = "";       // dshow microphone name, e.g. Microphone (Realtek Audio)
    public String loopback = "";  // dshow loopback name for game sound + voice chat, e.g. virtual-audio-capturer or Stereo Mix

    public static Config get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    private static File file() { return Recorder.ROOT.resolve("config.properties").toFile(); }

    private static Config load() {
        Config c = new Config();
        File f = file();
        if (f.exists()) {
            try (FileInputStream in = new FileInputStream(f)) {
                Properties p = new Properties();
                p.load(in);
                c.fps = Integer.parseInt(p.getProperty("fps", "60"));
                c.encoder = p.getProperty("encoder", c.encoder);
                c.bitrate = p.getProperty("bitrate", c.bitrate);
                c.mic = p.getProperty("mic", "");
                c.loopback = p.getProperty("loopback", "");
            } catch (Exception ignored) {}
        } else {
            c.save();
        }
        return c;
    }

    public void save() {
        try {
            Recorder.ROOT.toFile().mkdirs();
            Properties p = new Properties();
            p.setProperty("fps", String.valueOf(fps));
            p.setProperty("encoder", encoder);
            p.setProperty("bitrate", bitrate);
            p.setProperty("mic", mic);
            p.setProperty("loopback", loopback);
            try (FileOutputStream out = new FileOutputStream(file())) {
                p.store(out, "StrengthClipper config");
            }
        } catch (IOException ignored) {}
    }

    public void cycleFps() {
        for (int i = 0; i < FPS_OPTIONS.length; i++) {
            if (FPS_OPTIONS[i] == fps) { fps = FPS_OPTIONS[(i + 1) % FPS_OPTIONS.length]; save(); return; }
        }
        fps = 60; save();
    }
}
