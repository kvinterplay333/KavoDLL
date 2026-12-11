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

It does not inject scripts into Minecraft, attach to running processes, transform classes, or bypass anti-cheat. The desktop editor does not interact with game state. Game adapters, an in-game API and compatibility tests for each loader are not implemented yet.

## Build artifact

GitHub Actions builds two artifacts on each push:

- `KavoDLL`: executable Java JAR for use with JDK 21.
- `KavoDLL-Windows-x64`: portable Windows application with `KavoDLL.exe`, the application JAR and a bundled Java runtime containing standard DLLs and the Java source compiler.

For Windows, download the `KavoDLL-Windows-x64` artifact from the Actions run, extract the entire archive and launch `KavoDLL.exe`. Keep the `app` and `runtime` folders alongside the executable. No separate Java installation is required for that package. The launcher is unsigned, and its DLLs are standard Java runtime components, not Minecraft injection libraries.

The Windows workflow verifies that the launcher and JVM DLL exist and that the bundled Java runtime can execute a sample Java source file. This is not a GUI or Minecraft integration test.

