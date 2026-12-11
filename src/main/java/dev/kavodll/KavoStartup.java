package dev.kavodll;

import java.lang.instrument.Instrumentation;

/** Explicit startup diagnostics only; no class transformation or dynamic attachment. */
public final class KavoStartup {
    private KavoStartup() {}

    public static void premain(String args, Instrumentation instrumentation) {
        System.out.println("[KavoDLL] Explicit startup diagnostics enabled.");
        System.out.println("[KavoDLL] Java: " + Runtime.version());
        System.out.println("[KavoDLL] OS: " + System.getProperty("os.name"));
        System.out.println("[KavoDLL] Game integration is not implemented.");
    }
}
