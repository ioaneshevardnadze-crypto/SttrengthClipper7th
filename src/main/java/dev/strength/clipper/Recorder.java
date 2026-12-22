package dev.strength.clipper;

import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Runs ONE external ffmpeg process (separate from Minecraft's render thread),
 * so recording costs little in-game FPS. It writes:
 *   - the long recording  -> StrengthClipper/Videos/*.mkv
 *   - a rolling 2-second segment buffer -> StrengthClipper/.buffer  (used by the Medal Clipper)
 */
public class Recorder {
    public static final Path ROOT = FabricLoader.getInstance().getGameDir().resolve("StrengthClipper");
    public static final Path VIDEOS = ROOT.resolve("Videos");
    public static final Path CLIPS = ROOT.resolve("Medal Clipper");
    public static final Path BUFFER = ROOT.resolve(".buffer");
    private static final int SEGMENT_SECONDS = 2;

    private static Process proc;
    private static Thread cleaner;

    public static synchronized boolean isRecording() { return proc != null && proc.isAlive(); }

    private static String ffmpeg() {
        Path local = ROOT.resolve("ffmpeg.exe");
        return Files.exists(local) ? local.toString() : "ffmpeg";
    }

    public static synchronized void start(String windowTitle) throws IOException {
        if (isRecording()) return;
        Files.createDirectories(VIDEOS);
        Files.createDirectories(CLIPS);
        Files.createDirectories(BUFFER);
        try (Stream<Path> s = Files.list(BUFFER)) { s.forEach(p -> p.toFile().delete()); }

        Config c = Config.get();
        String name = "Recording_" + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());

        List<String> cmd = new ArrayList<>(List.of(ffmpeg(), "-y", "-hide_banner", "-loglevel", "warning",
                "-f", "gdigrab", "-framerate", String.valueOf(c.fps), "-draw_mouse", "1", "-i", windowTitle == null ? "desktop" : "title=" + windowTitle));

        int audio = 0;
        if (!c.mic.isBlank()) {
            cmd.addAll(List.of("-thread_queue_size", "1024", "-f", "dshow", "-i", "audio=" + c.mic));
            audio++;
        }
        if (!c.loopback.isBlank()) {
            cmd.addAll(List.of("-thread_queue_size", "1024", "-f", "dshow", "-i", "audio=" + c.loopback));
            audio++;
        }
        if (audio == 2) {
            cmd.addAll(List.of("-filter_complex", "[1:a][2:a]amix=inputs=2:duration=longest:normalize=0[a]",
                    "-map", "0:v", "-map", "[a]"));
        } else if (audio == 1) {
            cmd.addAll(List.of("-map", "0:v", "-map", "1:a"));
        } else {
            cmd.addAll(List.of("-map", "0:v"));
        }

        cmd.addAll(List.of("-c:v", c.encoder));
        String pixFmt = "yuv420p";
        if (c.encoder.contains("nvenc")) cmd.addAll(List.of("-preset", "p1"));
        else if (c.encoder.contains("qsv")) { cmd.addAll(List.of("-preset", "veryfast")); pixFmt = "nv12"; }
        else cmd.addAll(List.of("-preset", "ultrafast"));
        cmd.addAll(List.of("-b:v", c.bitrate, "-pix_fmt", pixFmt,
                "-force_key_frames", "expr:gte(t,n_forced*" + SEGMENT_SECONDS + ")"));
        if (audio > 0) cmd.addAll(List.of("-c:a", "aac", "-b:a", "160k"));

        cmd.addAll(List.of("-f", "tee",
                "[f=matroska]Videos/" + name + ".mkv|[f=segment:segment_time=" + SEGMENT_SECONDS
                        + ":segment_format=mpegts:reset_timestamps=1].buffer/seg_%05d.ts"));

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(ROOT.toFile());
        pb.redirectErrorStream(true);
        pb.redirectOutput(ROOT.resolve("ffmpeg_log.txt").toFile());
        proc = pb.start();

        cleaner = new Thread(() -> {
            while (isRecording()) {
                try {
                    Thread.sleep(5000);
                    long cutoff = System.currentTimeMillis() - 80_000; // keep a bit over 60s
                    try (Stream<Path> s = Files.list(BUFFER)) {
                        s.filter(p -> p.toFile().lastModified() < cutoff).forEach(p -> p.toFile().delete());
                    }
                } catch (Exception ignored) {}
            }
        }, "StrengthClipper-Cleaner");
        cleaner.setDaemon(true);
        cleaner.start();
    }

    public static synchronized void stop() {
        if (proc == null) return;
        try {
            proc.getOutputStream().write("q\n".getBytes(StandardCharsets.UTF_8)); // lets ffmpeg finalize the file
            proc.getOutputStream().flush();
            if (!proc.waitFor(6, java.util.concurrent.TimeUnit.SECONDS)) proc.destroyForcibly();
        } catch (Exception e) {
            proc.destroyForcibly();
        }
        proc = null;
    }

    /** Medal-style clip: saves the last `seconds` seconds into the "Medal Clipper" folder. Returns false if not recording. */
    public static boolean clip(int seconds) {
        if (!isRecording()) return false;
        new Thread(() -> {
            try {
                List<Path> segs;
                try (Stream<Path> s = Files.list(BUFFER)) {
                    segs = s.filter(p -> p.getFileName().toString().startsWith("seg_"))
                            .sorted().collect(Collectors.toList());
                }
                if (segs.size() < 2) return;
                segs.remove(segs.size() - 1); // newest one is still being written
                int need = Math.max(1, seconds / SEGMENT_SECONDS);
                segs = segs.subList(Math.max(0, segs.size() - need), segs.size());

                Path list = BUFFER.resolve("concat_" + System.nanoTime() + ".txt");
                List<String> lines = new ArrayList<>();
                for (Path p : segs) lines.add("file '" + p.getFileName() + "'");
                Files.write(list, lines, StandardCharsets.UTF_8);

                Files.createDirectories(CLIPS);
                String out = CLIPS.resolve("Clip_" + seconds + "s_"
                        + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date()) + ".mp4").toString();
                new ProcessBuilder(ffmpeg(), "-y", "-hide_banner", "-loglevel", "error", "-f", "concat", "-safe", "0",
                        "-i", list.getFileName().toString(), "-c", "copy", out)
                        .directory(BUFFER.toFile()).start().waitFor();
                Files.deleteIfExists(list);
            } catch (Exception ignored) {}
        }, "StrengthClipper-Clip").start();
        return true;
    }

    public static void openFolder(Path p) {
        try {
            Files.createDirectories(p);
            new ProcessBuilder("explorer", p.toAbsolutePath().toString()).start();
        } catch (IOException ignored) {}
    }
}
