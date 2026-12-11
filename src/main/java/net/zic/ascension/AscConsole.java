package net.zic.ascension;

import net.neoforged.fml.loading.FMLPaths;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.zip.GZIPOutputStream;

/**
 * Ascension-only log file: logs/ascension.log
 *
 * Works like latest.log: one file per game launch, appended to live while the game runs.
 * On the next launch the old file is gzipped to logs/ascension-YYYY-MM-DD-N.log.gz
 * and a fresh ascension.log is started.
 *
 * Only lines you make pass in end up here:
 *   AscConsole.log("something happened");
 *   AscConsole.log("player {} cast {}", player.getName().getString(), skillId);
 *   AscConsole.warn("odd state");
 *   AscConsole.error("failed to load", exception);
 */
public final class AscConsole {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final Object LOCK = new Object();
    private static BufferedWriter writer;
    private static boolean initialized;

    private AscConsole() {}

    public static void log(String message) {
        write("INFO", message, null);
    }

    public static void log(String format, Object... args) {
        write("INFO", format(format, args), extractThrowable(args));
    }

    public static void info(String format, Object... args) {
        log(format, args);
    }

    public static void warn(String format, Object... args) {
        write("WARN", format(format, args), extractThrowable(args));
    }

    public static void error(String format, Object... args) {
        write("ERROR", format(format, args), extractThrowable(args));
    }

    public static void error(String message, Throwable t) {
        write("ERROR", message, t);
    }

    private static void write(String level, String message, Throwable t) {
        synchronized (LOCK) {
            if (!initialized) init();
            if (writer == null) return;
            try {
                writer.write("[" + LocalDateTime.now().format(TIME) + "] ["
                        + Thread.currentThread().getName() + "/" + level + "]: " + message);
                writer.newLine();
                if (t != null) {
                    StringWriter sw = new StringWriter();
                    t.printStackTrace(new PrintWriter(sw));
                    writer.write(sw.toString());
                }
                writer.flush();
            } catch (IOException e) {
                AscensionCraft.LOGGER.error("Failed writing to ascension.log", e);
            }
        }
    }

    private static void init() {
        initialized = true;
        try {
            Path logsDir = FMLPaths.GAMEDIR.get().resolve("logs");
            Files.createDirectories(logsDir);
            Path current = logsDir.resolve("ascension.log");

            archiveOld(logsDir, current);

            writer = Files.newBufferedWriter(current, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            writer.write("=== Ascension log started " + LocalDateTime.now().format(STAMP) + " ===");
            writer.newLine();
            writer.flush();

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                synchronized (LOCK) {
                    if (writer != null) {
                        try {
                            writer.write("=== Ascension log closed " + LocalDateTime.now().format(STAMP) + " ===");
                            writer.newLine();
                            writer.close();
                        } catch (IOException ignored) {}
                        writer = null;
                    }
                }
            }, "AscConsole-Shutdown"));
        } catch (Exception e) {
            AscensionCraft.LOGGER.error("Could not create ascension.log", e);
            writer = null;
        }
    }

    private static void archiveOld(Path logsDir, Path current) {
        if (!Files.exists(current)) return;
        try {
            if (Files.size(current) == 0) return;
            String date = LocalDate.now().toString();
            int n = 1;
            Path target;
            do {
                target = logsDir.resolve("ascension-" + date + "-" + n++ + ".log.gz");
            } while (Files.exists(target));

            try (InputStream in = Files.newInputStream(current);
                 OutputStream out = new GZIPOutputStream(Files.newOutputStream(target))) {
                in.transferTo(out);
            }
        } catch (IOException e) {
            AscensionCraft.LOGGER.warn("Could not archive old ascension.log", e);
        }
    }

    private static String format(String format, Object... args) {
        if (format == null) return "null";
        if (args == null || args.length == 0) return format;
        StringBuilder sb = new StringBuilder();
        int argIndex = 0, from = 0, idx;
        while ((idx = format.indexOf("{}", from)) != -1 && argIndex < args.length) {
            sb.append(format, from, idx).append(args[argIndex++]);
            from = idx + 2;
        }
        return sb.append(format.substring(from)).toString();
    }

    private static Throwable extractThrowable(Object... args) {
        if (args != null && args.length > 0 && args[args.length - 1] instanceof Throwable t) return t;
        return null;
    }
}