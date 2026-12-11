# OptimizerGOVNO (in-game local tools)

Standalone Minecraft Java 1.21.11 Fabric mod, version 0.5.0. No desktop application needed.

## Install

1. Install Fabric Loader for Minecraft 1.21.11 and Fabric API 0.141.3+1.21.11.
2. Install a full JDK 21 (not just JRE). Set JAVA_HOME or select the JDK Java executable in your Minecraft launcher.
3. Download the OptimizerGOVNO-1.21.11 artifact from GitHub Actions, extract the JAR, and put it and Fabric API in the profile's mods folder. Remove older versions.
4. Enter your own singleplayer world (including when you host it via LAN). Joining another host or dedicated server is not supported. Type `&Inject` in chat.
5. Paste trusted Java source and click Run Java. It runs in a separate JVM and replaces the editor text with the generated action plan. Review the plan, then click Execute.
6. Alternatively put a UTF-8 .txt file into the profile's `config/OptimizerGOVNO/scripts/` folder and type `&Inject example.txt`. Nothing runs automatically.

## Java example

```java
public class Script {
    public static void main(String[] args) {
        World.coords();
        World.command("give @s minecraft:diamond 1");
        if (World.y() < 64) {
            World.command("time set day");
        }
    }
}
```

Java 21 variables, loops and methods work in the child process. The World API includes x(), y(), z(), targetBlock() (snapshot at Run Java), coords(), target(), day(), night(), clearWeather(), and command(String). Commands are applied only after manual review, using normal Minecraft permissions; enable commands in the local world if necessary. You can also paste ordinary /commands or COORDS, TARGET, DAY, NIGHT, CLEAR_WEATHER directly and click Execute. Use one /command per line.

**Security:** only run Java you wrote or trust completely. This is not a security sandbox: scripts run with your OS account permissions. The separate Java process has a 15-second execution limit, 32 KiB output limit and a 16-action plan limit; these do not restrict OS access. The code does not execute in the game JVM, attach to another process or bypass permissions. It is not a performance optimizer. Test on a backup world.

## Build

GitHub Actions builds the Fabric JAR. Locally: JDK 21, Gradle 9.2.1, then `gradle -p fabric clean build`.

The old standalone KavoDLL desktop editor is archived in the repository as an optional project. Its workflow is manual only; automatic builds now produce only the Fabric mod. You do not need an EXE or DLL package.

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

The legacy desktop workflow builds two artifacts only when manually dispatched:

- `KavoDLL`: executable Java JAR for use with JDK 21.
- `KavoDLL-Windows-x64`: portable Windows application with `KavoDLL.exe`, the application JAR and a bundled Java runtime containing standard DLLs and the Java source compiler.

For Windows, download the `KavoDLL-Windows-x64` artifact from the Actions run, extract the entire archive and launch `KavoDLL.exe`. Keep the `app` and `runtime` folders alongside the executable. No separate Java installation is required for that package. The launcher is unsigned, and its DLLs are standard Java runtime components, not Minecraft injection libraries.

The Windows workflow verifies that the launcher and JVM DLL exist and that the bundled Java runtime can execute a sample Java source file. This is not a GUI or Minecraft integration test.


