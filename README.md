# OptimizerGOVNO (in-game local tools)

Standalone Minecraft Java 1.21.11 Fabric mod, version 0.4.0. No desktop application needed.

## Install

1. Install Fabric Loader for Minecraft 1.21.11 and Fabric API 0.141.3+1.21.11.
2. Download the OptimizerGOVNO-1.21.11 artifact from GitHub Actions and extract its JAR.
3. Put that JAR and Fabric API in the profile's mods folder. Remove the older KavoDLL Fabric adapter if present.
4. Enter a private singleplayer world (not open to LAN).
5. Type `&Inject` in chat and press Enter. The mod opens its GUI on the next client tick.
6. Type or paste several supported actions in the multiline editor (Ctrl+V), then click Execute. Separate actions with newlines or semicolons.
7. To import a local UTF-8 text file, place `demo.txt` in the profile's `config/OptimizerGOVNO/scripts/` directory, then type `&Inject demo.txt` in chat. The file opens for review, not automatic execution.

Example `demo.txt`:

```text
# Local actions
COORDS
TARGET
DAY
```

Only simple .txt filenames are supported, no remote URLs or path traversal. Max file size: 8 KiB; max 16 actions per execution.

Actions: COORDS (show coordinates), TARGET (inspect the targeted block), DAY, NIGHT, CLEAR_WEATHER. The last three use normal Minecraft commands and require game permissions. The interface has Execute, Clear and Close buttons. It does not evaluate arbitrary Java, inject DLLs or attach to other processes. It is not a performance optimizer.

## Build

GitHub Actions builds the Fabric JAR. Locally: JDK 21, Gradle 9.2.1, then `gradle -p fabric clean build`.

The old standalone KavoDLL desktop editor remains in the repository as a separate optional project.

---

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


