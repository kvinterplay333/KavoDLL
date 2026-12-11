import java.nio.file.Files;
import java.nio.file.Path;

public class Script {
    public static void main(String[] args) throws Exception {
        Path dir = Path.of(System.getProperty("user.home"), ".kavodll");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("action.txt"), "COORDS");
        System.out.println("Action saved. In your local Minecraft world, press G, then Read local action file.");
    }
}
