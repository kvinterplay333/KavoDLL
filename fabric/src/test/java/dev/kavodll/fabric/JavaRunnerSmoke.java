package dev.kavodll.fabric;

public class JavaRunnerSmoke {
    public static void main(String[] args) throws Exception {
        var result = JavaRunner.run("""
            public class Script {
                public static void main(String[] args) {
                    if (World.y() == 60) World.coords();
                    for (int i = 0; i < 2; i++) World.command("give @s minecraft:diamond 1");
                    System.out.println("OK");
                }
            }
            """, 10, 60, 20, "minecraft:stone");
        if (!result.plan().equals("COORDS\n/give @s minecraft:diamond 1\n/give @s minecraft:diamond 1"))
            throw new AssertionError(result.plan());
        if (!result.log().equals("OK")) throw new AssertionError(result.log());
        System.out.println("JAVA_RUNNER_OK");
    }
}
