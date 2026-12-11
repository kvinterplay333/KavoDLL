package dev.kavodll.fabric;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Runs explicitly trusted source in a child JVM and returns a bounded action plan.
 * This is process separation, NOT a sandbox for untrusted Java. */
final class JavaRunner {
    private static final String PREFIX = "OG_ACTION:";
    private static final int OUTPUT_LIMIT = 32768;
    private static final String API = """
        
        final class World {
            private World() {}
            public static int x() { return Integer.getInteger("og.x", 0); }
            public static int y() { return Integer.getInteger("og.y", 0); }
            public static int z() { return Integer.getInteger("og.z", 0); }
            public static String targetBlock() { return System.getProperty("og.target", ""); }
            public static void coords() { action("COORDS"); }
            public static void target() { action("TARGET"); }
            public static void day() { action("DAY"); }
            public static void night() { action("NIGHT"); }
            public static void clearWeather() { action("CLEAR_WEATHER"); }
            public static void command(String command) {
                if (command == null || command.isBlank() || command.length() > 2048
                        || command.chars().anyMatch(Character::isISOControl))
                    throw new IllegalArgumentException("Invalid command");
                action(command.startsWith("/") ? command : "/" + command);
            }
            private static void action(String value) {
                System.out.println("OG_ACTION:" + java.util.Base64.getEncoder()
                    .encodeToString(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            }
        }
        """;

    record Result(String plan, String log) {}

    static Result run(String source, int x, int y, int z, String target) throws Exception {
        Path java = findJava();
        Path dir = Files.createTempDirectory("optimizer-java-");
        Process process = null;
        try {
            Path file = dir.resolve("Script.java");
            Path output = dir.resolve("output.txt");
            Files.writeString(file, source + "\n" + API, StandardCharsets.UTF_8);
            process = new ProcessBuilder(java.toString(), "-Xmx128m", "-Dfile.encoding=UTF-8",
                    "-Dog.x=" + x, "-Dog.y=" + y, "-Dog.z=" + z, "-Dog.target=" + target,
                    file.toString()).directory(dir.toFile()).redirectErrorStream(true)
                    .redirectOutput(output.toFile()).start();
            process.getOutputStream().close();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
            while (!process.waitFor(100, TimeUnit.MILLISECONDS)) {
                if (Files.size(output) > OUTPUT_LIMIT) throw new IOException("Java output limit exceeded");
                if (System.nanoTime() >= deadline) throw new IOException("Java execution timed out (15s)");
            }
            byte[] data;
            try (var stream = Files.newInputStream(output)) {
                data = stream.readNBytes(OUTPUT_LIMIT + 1);
            }
            if (data.length > OUTPUT_LIMIT) throw new IOException("Java output limit exceeded");
            String text = new String(data, StandardCharsets.UTF_8);
            if (process.exitValue() != 0) throw new IOException("Java failed: " + firstLine(text));
            List<String> plan = new ArrayList<>();
            StringBuilder log = new StringBuilder();
            for (String line : text.split("\\R")) {
                if (!line.startsWith(PREFIX)) {
                    if (log.length() < 1024) log.append(line).append('\n');
                    continue;
                }
                String action = new String(Base64.getDecoder().decode(line.substring(PREFIX.length())), StandardCharsets.UTF_8);
                if (action.isBlank() || action.length() > 2049 || action.chars().anyMatch(Character::isISOControl))
                    throw new IOException("Invalid action output");
                plan.add(action);
                if (plan.size() > 16) throw new IOException("Maximum 16 actions per run");
            }
            String joined = String.join("\n", plan);
            if (joined.length() > 8192) throw new IOException("Action plan exceeds editor limit");
            return new Result(joined, log.toString().strip());
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
                process.waitFor(2, TimeUnit.SECONDS);
            }
            // Only remove files we created, not arbitrary paths made by the script.
            for (String name : List.of("Script.java", "output.txt")) {
                try { Files.deleteIfExists(dir.resolve(name)); } catch (IOException ignored) {}
            }
            try { Files.deleteIfExists(dir); } catch (IOException ignored) {}
        }
    }

    private static String firstLine(String text) {
        return text.lines().filter(line -> !line.isBlank()).findFirst().orElse("no compiler output");
    }

    private static Path findJava() throws IOException {
        boolean windows = System.getProperty("os.name").startsWith("Windows");
        String java = windows ? "java.exe" : "java";
        String javac = windows ? "javac.exe" : "javac";
        List<String> homes = new ArrayList<>();
        homes.add(System.getProperty("java.home"));
        String env = System.getenv("JAVA_HOME");
        if (env != null && !env.isBlank()) homes.add(env);
        for (String home : homes) {
            Path bin = Path.of(home, "bin");
            if (Files.isRegularFile(bin.resolve(java)) && Files.isRegularFile(bin.resolve(javac)))
                return bin.resolve(java).toAbsolutePath();
        }
        throw new IOException("Install JDK 21 and set JAVA_HOME or select JDK in launcher.");
    }
}
