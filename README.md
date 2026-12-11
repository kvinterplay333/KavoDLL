# KavoDLL

Java 21 desktop editor and local Java source runner. Prototype v0.1.0.
Target game for future explicit mod adapters: Minecraft Java 1.21.11 (Vanilla, Fabric, Forge, NeoForge).

## Build and launch

Install JDK 21 and Maven 3.9+, then run:

```sh
mvn clean package
java -jar target/KavoDLL.jar
```

The editor has Execute, Stop, Open, Save, Clear and a console. Execute runs trusted single-file Java source in a separate JVM. Example:

```java
public class Script {
    public static void main(String[] args) {
        System.out.println("Hello from KavoDLL!");
    }
}
```

Use a full JDK, not a stripped Java runtime. Java scripts have the OS permissions of your account; this is NOT a security sandbox. Stop terminates the direct Java child process, not necessarily every process a script might launch.

## Explicit startup diagnostics

The JAR also includes an optional Java startup agent. It prints basic diagnostics only. You can verify it without Minecraft:

```sh
java -javaagent:target/KavoDLL.jar -version
```

It does not inject scripts into Minecraft, attach to running processes, transform classes, or bypass anti-cheat. The desktop editor does not interact with game state. The separate Fabric adapter below provides a limited local-world action menu. Vanilla, Forge, and NeoForge adapters are not implemented.

## Build artifact

GitHub Actions builds two artifacts on each push:

- `KavoDLL`: executable Java JAR for use with JDK 21.
- `KavoDLL-Windows-x64`: portable Windows application with `KavoDLL.exe`, the application JAR and a bundled Java runtime containing standard DLLs and the Java source compiler.

For Windows, download the `KavoDLL-Windows-x64` artifact from the Actions run, extract the entire archive and launch `KavoDLL.exe`. Keep the `app` and `runtime` folders alongside the executable. No separate Java installation is required for that package. The launcher is unsigned, and its DLLs are standard Java runtime components, not Minecraft injection libraries.

The Windows workflow verifies that the launcher and JVM DLL exist and that the bundled Java runtime can execute a sample Java source file. This is not a GUI or Minecraft integration test.


## Minecraft 1.21.11 — Fabric adapter (0.2.0)

1. Install a Fabric profile for Minecraft 1.21.11 and Fabric API 0.141.3+1.21.11.
2. Download the KavoDLL-Fabric-1.21.11 artifact from the Fabric workflow, extract the JAR, and put it and Fabric API in the profile's mods folder.
3. Launch Minecraft, enter a private singleplayer world (not open to LAN), and press G.
4. Try Show coordinates. To test the desktop editor connection, open examples/Script.java in KavoDLL.exe, click Execute, then press G in the game and click Read local action file.

The example writes one action to ~/.kavodll/action.txt. The mod reads it only when requested. Supported actions: COORDS, DAY and CLEAR_WEATHER. Day and weather use ordinary Minecraft commands, with normal game permissions. The desktop editor does not execute arbitrary Java inside the game JVM. No remote attachment, hidden DLL injection, or anti-cheat bypass is included. This adapter requires Fabric and is not a universal injector. Test in a backup world.

Build locally from fabric/ using Gradle 9.2.1 and JDK 21: gradle clean build. GitHub Actions also builds the adapter separately.
